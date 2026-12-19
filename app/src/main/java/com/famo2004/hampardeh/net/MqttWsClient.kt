package com.famo2004.hampardeh.net

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Minimal MQTT 3.1.1 client over WebSocket (QoS 0 only), enough for small encrypted JSON messages.
 */
class MqttWsClient(
    private val url: String,
    private val clientId: String,
    private val topic: String,
    private val onConnected: () -> Unit,
    private val onMessage: (ByteArray) -> Unit,
    private val onClosed: (String?) -> Unit
) {
    private val http = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    @Volatile private var ws: WebSocket? = null
    @Volatile private var stopped = false
    @Volatile private var subscribed = false
    private val closedNotified = AtomicBoolean(false)

    fun connect() {
        val request = Request.Builder()
            .url(url)
            .header("Sec-WebSocket-Protocol", "mqtt")
            .build()
        ws = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(connectPacket().toByteString())
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                handlePacket(bytes.toByteArray(), webSocket)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                notifyClosed(reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                notifyClosed(reason)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                notifyClosed(t.message ?: "network error")
            }
        })
    }

    private fun notifyClosed(reason: String) {
        if (stopped) return
        if (closedNotified.compareAndSet(false, true)) {
            onClosed(reason.ifBlank { "closed" })
        }
    }

    fun publish(payload: ByteArray, retain: Boolean = false): Boolean {
        val socket = ws ?: return false
        if (!subscribed || stopped) return false
        return socket.send(publishPacket(payload, retain).toByteString())
    }

    fun ping() {
        val socket = ws ?: return
        if (subscribed && !stopped) {
            socket.send(byteArrayOf(0xC0.toByte(), 0).toByteString())
        }
    }

    fun close() {
        stopped = true
        runCatching { ws?.close(1000, "bye") }
        ws = null
        runCatching { http.dispatcher.executorService.shutdown() }
        runCatching { http.connectionPool.evictAll() }
    }

    private fun handlePacket(data: ByteArray, socket: WebSocket) {
        if (data.isEmpty()) return
        val type = (data[0].toInt() and 0xF0) shr 4
        when (type) {
            2 -> { // CONNACK
                val returnCode = if (data.size >= 4) data[3].toInt() else 1
                if (returnCode == 0) {
                    socket.send(subscribePacket().toByteString())
                } else {
                    notifyClosed("broker refused connection ($returnCode)")
                }
            }
            9 -> { // SUBACK
                if (!stopped) {
                    subscribed = true
                    onConnected()
                }
            }
            3 -> { // PUBLISH
                val qos = (data[0].toInt() shr 1) and 0x03
                val pos = skipRemainingLength(data, 1)
                if (pos + 2 <= data.size) {
                    val topicLen = ((data[pos].toInt() and 0xFF) shl 8) or (data[pos + 1].toInt() and 0xFF)
                    var p = pos + 2 + topicLen
                    if (qos > 0) p += 2
                    if (p <= data.size) onMessage(data.copyOfRange(p, data.size))
                }
            }
        }
    }

    private fun skipRemainingLength(data: ByteArray, start: Int): Int {
        var i = start
        var mult = 1
        while (i < data.size) {
            val b = data[i].toInt() and 0xFF
            i++
            if (b and 0x80 == 0) break
            mult *= 128
            if (mult > 128 * 128 * 128 * 128) break
        }
        return i
    }

    private fun remainingLength(n: Int): ByteArray {
        val out = ByteArrayOutputStream()
        var x = n
        do {
            var b = x % 128
            x /= 128
            if (x > 0) b = b or 0x80
            out.write(b)
        } while (x > 0)
        return out.toByteArray()
    }

    private fun mqttString(s: String): ByteArray {
        val b = s.toByteArray(Charsets.UTF_8)
        return byteArrayOf((b.size shr 8).toByte(), (b.size and 0xFF).toByte()) + b
    }

    private fun packet(firstByte: Int, body: ByteArray): ByteArray =
        byteArrayOf(firstByte.toByte()) + remainingLength(body.size) + body

    private fun connectPacket(): ByteArray {
        val body = mqttString("MQTT") + byteArrayOf(4, 2, 0, 120) + mqttString(clientId)
        return packet(0x10, body)
    }

    private fun subscribePacket(): ByteArray {
        val body = byteArrayOf(0, 1) + mqttString(topic) + byteArrayOf(0)
        return packet(0x82, body)
    }

    private fun publishPacket(payload: ByteArray, retain: Boolean = false): ByteArray {
        val body = mqttString(topic) + payload
        return packet(if (retain) 0x31 else 0x30, body)
    }
}
