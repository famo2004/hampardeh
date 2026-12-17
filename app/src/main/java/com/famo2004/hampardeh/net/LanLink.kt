package com.famo2004.hampardeh.net

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException

data class LanEndpoint(val ip: String, val port: Int)

fun localIpv4Addresses(): List<String> {
    val result = mutableListOf<String>()
    try {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
        while (interfaces.hasMoreElements()) {
            val nif = interfaces.nextElement()
            if (!nif.isUp || nif.isLoopback) continue
            for (addr in nif.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    val host = addr.hostAddress ?: continue
                    if (host !in result) result.add(host)
                }
            }
        }
    } catch (_: Exception) {
    }
    return result.sortedBy { ip ->
        when {
            ip.startsWith("192.168.") -> 0
            ip.startsWith("10.") -> 1
            else -> 2
        }
    }
}

fun queryLocalVideo(context: Context, uri: Uri): LocalVideo? {
    return try {
        val resolver = context.contentResolver
        var name = "video.mp4"
        var size = -1L
        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null, null, null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni) ?: name
                    if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                }
            }
        }
        val mime = resolver.getType(uri) ?: "video/mp4"
        // Make sure the file is readable right now (the permission can be revoked if it is not persisted).
        resolver.openInputStream(uri)?.use { } ?: return null
        LocalVideo(uri.toString(), name, size, mime)
    } catch (_: Exception) {
        null
    }
}

/** Serves the host phone's selected video file over local HTTP with Range support. */
class LanVideoServer(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    @Volatile private var source: LocalVideo? = null
    var port: Int = 0
        private set

    fun start(): Int {
        var p = 8766
        while (p < 8790) {
            try {
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress("0.0.0.0", p))
                serverSocket = ss
                port = p
                break
            } catch (_: Exception) {
                p++
            }
        }
        check(port != 0) { "no free port for video server" }
        scope.launch {
            while (isActive) {
                val ss = serverSocket ?: break
                val socket = try {
                    ss.accept()
                } catch (_: Exception) {
                    if (serverSocket == null || ss.isClosed) break
                    delay(30)
                    continue
                }
                launch { handleClient(socket) }
            }
        }
        return port
    }

    fun setSource(video: LocalVideo?) {
        source = video
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        scope.cancel()
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.use { s ->
                s.soTimeout = 15000
                val input = s.getInputStream()
                val output = s.getOutputStream()
                val header = readHeader(input) ?: return
                val lines = header.split("\r\n")
                val parts = (lines.firstOrNull() ?: return).split(" ")
                if (parts.size < 2) return
                val method = parts[0]
                val path = parts[1].substringBefore('?')
                if (path != "/video") {
                    writeTextResponse(output, "404 Not Found", "Not found")
                    return
                }
                if (method != "GET" && method != "HEAD") {
                    writeTextResponse(output, "405 Method Not Allowed", "Method not allowed")
                    return
                }
                val video = source
                if (video == null) {
                    writeTextResponse(output, "503 Service Unavailable", "No video selected")
                    return
                }
                if (video.size <= 0) {
                    streamWhole(output, video, headOnly = method == "HEAD")
                    return
                }
                var rangeHeader: String? = null
                for (line in lines.drop(1)) {
                    val idx = line.indexOf(':')
                    if (idx > 0 && line.substring(0, idx).trim().equals("Range", ignoreCase = true)) {
                        rangeHeader = line.substring(idx + 1).trim()
                    }
                }
                val total = video.size
                var start = 0L
                var end = total - 1
                var partial = false
                if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                    val spec = rangeHeader.removePrefix("bytes=").substringBefore(',')
                    val dash = spec.indexOf('-')
                    if (dash >= 0) {
                        val a = spec.substring(0, dash).trim()
                        val b = spec.substring(dash + 1).trim()
                        if (a.isEmpty()) {
                            val suffix = b.toLongOrNull() ?: 0L
                            start = (total - suffix).coerceAtLeast(0L)
                        } else {
                            start = a.toLongOrNull() ?: 0L
                            end = if (b.isEmpty()) total - 1 else (b.toLongOrNull() ?: (total - 1))
                        }
                        end = end.coerceAtMost(total - 1)
                        start = start.coerceAtLeast(0L)
                        partial = true
                        if (start > end || start >= total) {
                            val msg = "Range not satisfiable"
                            output.write(
                                ("HTTP/1.1 416 Range Not Satisfiable\r\n" +
                                    "Content-Range: bytes */$total\r\n" +
                                    "Content-Length: ${msg.length}\r\n" +
                                    "Connection: close\r\n\r\n").toByteArray(Charsets.US_ASCII)
                            )
                            output.write(msg.toByteArray(Charsets.UTF_8))
                            output.flush()
                            return
                        }
                    }
                }
                val length = end - start + 1
                val headers = buildString {
                    append(if (partial) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n")
                    append("Content-Type: ${video.mime}\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    append("Content-Length: $length\r\n")
                    if (partial) append("Content-Range: bytes $start-$end/$total\r\n")
                    append("Connection: close\r\n\r\n")
                }
                output.write(headers.toByteArray(Charsets.US_ASCII))
                if (method == "HEAD") {
                    output.flush()
                    return
                }
                val stream = context.contentResolver.openInputStream(Uri.parse(video.uri)) ?: return
                stream.use { inp ->
                    skipFully(inp, start)
                    copyBytes(inp, output, length)
                }
                output.flush()
            }
        } catch (_: Exception) {
            // Client disconnected or switched source - normal.
        }
    }

    private fun streamWhole(output: OutputStream, video: LocalVideo, headOnly: Boolean) {
        val headers = "HTTP/1.1 200 OK\r\nContent-Type: ${video.mime}\r\nAccept-Ranges: none\r\nConnection: close\r\n\r\n"
        output.write(headers.toByteArray(Charsets.US_ASCII))
        if (headOnly) {
            output.flush()
            return
        }
        val stream = context.contentResolver.openInputStream(Uri.parse(video.uri)) ?: return
        stream.use { inp -> copyBytes(inp, output, -1L) }
        output.flush()
    }

    private fun writeTextResponse(output: OutputStream, status: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val head = "HTTP/1.1 $status\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        output.write(head.toByteArray(Charsets.US_ASCII))
        output.write(bytes)
        output.flush()
    }

    private fun readHeader(input: InputStream): String? {
        val buf = ArrayList<Byte>(512)
        var state = 0
        while (buf.size < 16384) {
            val b = input.read()
            if (b < 0) return if (buf.isEmpty()) null else String(buf.toByteArray(), Charsets.US_ASCII)
            buf.add(b.toByte())
            when (state) {
                0 -> state = if (b == '\r'.code) 1 else 0
                1 -> state = if (b == '\n'.code) 2 else if (b == '\r'.code) 1 else 0
                2 -> state = if (b == '\r'.code) 3 else 0
                3 -> {
                    if (b == '\n'.code) return String(buf.toByteArray(), Charsets.US_ASCII)
                    state = if (b == '\r'.code) 1 else 0
                }
            }
        }
        return null
    }

    private fun skipFully(input: InputStream, toSkip: Long) {
        var remaining = toSkip
        val scratch = ByteArray(16 * 1024)
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                val n = input.read(scratch, 0, minOf(scratch.size.toLong(), remaining).toInt())
                if (n <= 0) break
                remaining -= n
            }
        }
    }

    private fun copyBytes(input: InputStream, output: OutputStream, maxBytes: Long) {
        val buf = ByteArray(64 * 1024)
        var remaining = maxBytes
        while (remaining != 0L) {
            val want = if (remaining < 0) buf.size else minOf(buf.size.toLong(), remaining).toInt()
            val n = input.read(buf, 0, want)
            if (n <= 0) break
            output.write(buf, 0, n)
            if (remaining > 0) remaining -= n
        }
    }
}

class LanHostLink(
    private val videoServer: LanVideoServer,
    private val scope: CoroutineScope,
    private val emit: (LinkEvent) -> Unit
) : RoomLink {
    private val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var discoverySocket: DatagramSocket? = null
    private val clients = java.util.concurrent.ConcurrentHashMap<Socket, BufferedWriter>()
    private val writeLock = Any()
    private data class Outgoing(val line: String, val except: Socket?)
    private val outgoing = kotlinx.coroutines.channels.Channel<Outgoing>(capacity = kotlinx.coroutines.channels.Channel.UNLIMITED)
    var syncPort: Int = 0
        private set
    @Volatile private var stopped = false

    override fun start() {
        try {
            val httpPort = videoServer.start()
            var p = FIRST_SYNC_PORT
            while (true) {
                try {
                    val ss = ServerSocket()
                    ss.reuseAddress = true
                    ss.bind(InetSocketAddress("0.0.0.0", p))
                    serverSocket = ss
                    syncPort = p
                    break
                } catch (_: Exception) {
                    p++
                    if (p > FIRST_SYNC_PORT + 20) throw IllegalStateException("no free port")
                }
            }
            emit(LinkEvent.HostReady(localIpv4Addresses(), syncPort, httpPort))
            emit(LinkEvent.Phase(LinkPhase.READY))
            serverScope.launch { writerLoop() }
            serverScope.launch { acceptLoop() }
            serverScope.launch { discoveryLoop() }
        } catch (e: Exception) {
            emit(LinkEvent.Phase(LinkPhase.ERROR, e.message ?: "could not start server"))
        }
    }

    private suspend fun acceptLoop() {
        while (!stopped) {
            val ss = serverSocket ?: break
            val socket = try {
                ss.accept()
            } catch (_: Exception) {
                if (stopped || serverSocket == null || ss.isClosed) break
                delay(50)
                continue
            }
            if (stopped) {
                runCatching { socket.close() }
                break
            }
            if (clients.size >= MAX_CLIENTS) {
                runCatching {
                    val w = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
                    w.write(JSONObject().put("t", "room_full").toString())
                    w.newLine()
                    w.flush()
                }
                runCatching { socket.close() }
                continue
            }
            val writer = runCatching {
                BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
            }.getOrNull()
            if (writer == null) {
                runCatching { socket.close() }
                continue
            }
            val wasEmpty = clients.isEmpty()
            clients[socket] = writer
            val localIp = socket.localAddress?.hostAddress
            if (localIp != null) emit(LinkEvent.GuestAddress(localIp, videoServer.port))
            if (wasEmpty) emit(LinkEvent.Phase(LinkPhase.PEER_ONLINE))
            serverScope.launch { readLoop(socket) }
        }
    }

    private suspend fun readLoop(socket: Socket) {
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            while (!stopped) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) continue
                val json = runCatching { JSONObject(line) }.getOrNull() ?: continue
                emit(LinkEvent.Message(json))
                // Relay guest messages to the other guests; the host app handles its own copy.
                relay(line, except = socket)
            }
        } catch (_: Exception) {
        } finally {
            runCatching { socket.close() }
            clients.remove(socket)
            if (!stopped && clients.isEmpty()) emit(LinkEvent.Phase(LinkPhase.PEER_OFFLINE))
        }
    }

    private fun relay(line: String, except: Socket) {
        outgoing.trySend(Outgoing(line, except))
    }

    private suspend fun writerLoop() {
        for (msg in outgoing) {
            synchronized(writeLock) {
                for ((s, w) in clients) {
                    if (s === msg.except) continue
                    try {
                        w.write(msg.line)
                        w.newLine()
                        w.flush()
                    } catch (_: Exception) {
                        // Its read loop will notice the disconnect.
                    }
                }
            }
        }
    }

    private suspend fun discoveryLoop() {
        var ds: DatagramSocket? = null
        try {
            val s = DatagramSocket(null)
            s.reuseAddress = true
            s.broadcast = true
            s.bind(InetSocketAddress(DISCOVERY_PORT))
            ds = s
            discoverySocket = s
            val buf = ByteArray(256)
            while (!stopped) {
                val packet = DatagramPacket(buf, buf.size)
                try {
                    s.receive(packet)
                } catch (_: Exception) {
                    break
                }
                val msg = String(packet.data, packet.offset, packet.length, Charsets.UTF_8).trim()
                if (msg == DISCOVER) {
                    val reply = "$REPLY_PREFIX$syncPort:${videoServer.port}".toByteArray(Charsets.UTF_8)
                    runCatching {
                        s.send(DatagramPacket(reply, reply.size, packet.address, packet.port))
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { ds?.close() }
            discoverySocket = null
        }
    }

    override fun send(json: JSONObject) {
        outgoing.trySend(Outgoing(json.toString(), null))
    }

    override fun stop() {
        stopped = true
        outgoing.close()
        synchronized(writeLock) {
            for ((s, _) in clients) runCatching { s.close() }
            clients.clear()
        }
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { discoverySocket?.close() }
        discoverySocket = null
        serverScope.cancel()
    }

    companion object {
        const val FIRST_SYNC_PORT = 8765
        const val DISCOVERY_PORT = 8767
        const val DISCOVER = "HAMPARDEH_DISCOVER_V1"
        const val REPLY_PREFIX = "HAMPARDEH_HOST:"
        const val MAX_CLIENTS = 7 // host + 7 guests = 8 people
    }
}


class LanGuestLink(
    private val hostIp: String,
    private val port: Int,
    private val scope: CoroutineScope,
    private val emit: (LinkEvent) -> Unit
) : RoomLink {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: Socket? = null
    @Volatile private var writer: BufferedWriter? = null
    private val writeLock = Any()
    @Volatile private var stopped = false
    private var connectJob: Job? = null

    override fun start() {
        emit(LinkEvent.Phase(LinkPhase.CONNECTING))
        connectJob = ioScope.launch {
            try {
                val s = Socket()
                s.connect(InetSocketAddress(hostIp, port), 6000)
                s.tcpNoDelay = true
                if (stopped) {
                    runCatching { s.close() }
                    return@launch
                }
                socket = s
                writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
                emit(LinkEvent.Phase(LinkPhase.READY))
                emit(LinkEvent.Phase(LinkPhase.PEER_ONLINE))
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
                while (!stopped) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    val json = runCatching { JSONObject(line) }.getOrNull() ?: continue
                    emit(LinkEvent.Message(json))
                }
                if (!stopped) emit(LinkEvent.Phase(LinkPhase.PEER_OFFLINE, "closed"))
            } catch (e: Exception) {
                if (!stopped) emit(LinkEvent.Phase(LinkPhase.ERROR, e.message ?: "connect failed"))
            }
        }
    }

    override fun send(json: JSONObject) {
        val w = writer ?: return
        synchronized(writeLock) {
            try {
                w.write(json.toString())
                w.newLine()
                w.flush()
            } catch (_: Exception) {
            }
        }
    }

    override fun stop() {
        stopped = true
        connectJob?.cancel()
        runCatching { socket?.close() }
        socket = null
        writer = null
        ioScope.cancel()
    }
}

object LanDiscovery {
    fun find(timeoutMs: Long = 3000): LanEndpoint? {
        var ds: DatagramSocket? = null
        try {
            val s = DatagramSocket()
            s.broadcast = true
            s.soTimeout = 400
            ds = s
            val msg = LanHostLink.DISCOVER.toByteArray(Charsets.UTF_8)
            val deadline = System.currentTimeMillis() + timeoutMs
            var lastSend = 0L
            val buf = ByteArray(256)
            while (System.currentTimeMillis() < deadline) {
                val now = System.currentTimeMillis()
                if (now - lastSend > 700) {
                    lastSend = now
                    val packet = DatagramPacket(msg, msg.size, InetAddress.getByName("255.255.255.255"), LanHostLink.DISCOVERY_PORT)
                    runCatching { s.send(packet) }
                }
                val incoming = DatagramPacket(buf, buf.size)
                try {
                    s.receive(incoming)
                    val text = String(incoming.data, incoming.offset, incoming.length, Charsets.UTF_8).trim()
                    if (text.startsWith(LanHostLink.REPLY_PREFIX)) {
                        val ip = incoming.address?.hostAddress
                        val rest = text.removePrefix(LanHostLink.REPLY_PREFIX).split(":")
                        val p = rest.getOrNull(0)?.toIntOrNull() ?: LanHostLink.FIRST_SYNC_PORT
                        if (ip != null) return LanEndpoint(ip, p)
                    }
                } catch (_: SocketTimeoutException) {
                    // keep trying until the deadline
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { ds?.close() }
        }
        return null
    }
}
