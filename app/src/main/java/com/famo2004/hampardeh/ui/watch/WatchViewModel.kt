package com.famo2004.hampardeh.ui.watch

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.famo2004.hampardeh.net.LanGuestLink
import com.famo2004.hampardeh.net.LanHostLink
import com.famo2004.hampardeh.net.LanVideoServer
import com.famo2004.hampardeh.net.LinkEvent
import com.famo2004.hampardeh.net.LinkPhase
import com.famo2004.hampardeh.net.LocalVideo
import com.famo2004.hampardeh.net.OnlineLink
import com.famo2004.hampardeh.net.RoomLink
import com.famo2004.hampardeh.net.queryLocalVideo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs

enum class WatchMode { ONLINE_HOST, ONLINE_GUEST, LAN_HOST, LAN_GUEST }

data class WatchConfig(
    val mode: WatchMode,
    val roomCode: String = "",
    val hostIp: String = "",
    val hostPort: Int = 8765,
    val localCopyUri: String? = null,
    val localCopyName: String? = null
)

enum class ConnState { CONNECTING, WAITING_PEER, CONNECTED, RECONNECTING, ERROR }

data class SourceUi(val title: String, val isLocalFile: Boolean, val streamedFromHost: Boolean)

data class ChatMessage(val id: Long, val mine: Boolean, val text: String, val timeMs: Long)

data class WatchUiState(
    val conn: ConnState = ConnState.CONNECTING,
    val peerOnline: Boolean = false,
    val source: SourceUi? = null,
    val hasSource: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val messages: List<ChatMessage> = emptyList(),
    val playbackError: Boolean = false,
    val hostIps: List<String> = emptyList()
)

class WatchViewModel(private val app: Application, val config: WatchConfig) {
    val isHost: Boolean = config.mode == WatchMode.ONLINE_HOST || config.mode == WatchMode.LAN_HOST
    val player: ExoPlayer = ExoPlayer.Builder(app).build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs = app.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    val clientId: String = run {
        val saved = prefs.getString("client_id", null)
        if (saved != null) {
            saved
        } else {
            val fresh = "hp" + UUID.randomUUID().toString().replace("-", "").take(20)
            prefs.edit().putString("client_id", fresh).apply()
            fresh
        }
    }

    private val _ui = MutableStateFlow(WatchUiState())
    val ui: StateFlow<WatchUiState> = _ui.asStateFlow()

    private var link: RoomLink? = null
    private var videoServer: LanVideoServer? = null
    private var transportReady = false
    private var everReady = false
    private var peerOnline = false
    private var lastPeerSeen = 0L
    private var closed = false

    // What the host sends to the guest as the current source.
    private var currentKind: String? = null // "url" or "lan"
    private var currentUrl: String? = null
    private var currentTitle: String? = null
    private var lastHostSource: JSONObject? = null // guest side: last source received from the host

    // LAN state
    private var lanGuestHostIp: String? = null
    private var lanHttpPort: Int = 0
    private var guestLocalUri: String? = config.localCopyUri
    private var guestLocalName: String? = config.localCopyName

    // Playback bookkeeping
    private var loadedKey: String? = null
    private var hasLoaded = false
    private var lastLocalActionAt = 0L
    private var lastRemoteSeekAt = 0L
    private var nextMessageId = 1L

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            updateSnapshot()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateSnapshot()
        }

        override fun onPlayerError(error: PlaybackException) {
            _ui.update { it.copy(playbackError = true, isBuffering = false) }
        }
    }

    init {
        player.addListener(playerListener)
        runCatching { player.setAudioAttributes(AudioAttributes.DEFAULT, true) }
        player.setHandleAudioBecomingNoisy(true)
        if (config.mode == WatchMode.LAN_HOST) {
            videoServer = LanVideoServer(app)
        }
        startLink()
        scope.launch {
            while (isActive) {
                delay(250)
                updateSnapshot()
            }
        }
        scope.launch {
            while (isActive) {
                delay(2000)
                housekeeping()
            }
        }
    }

    // ------------------------------------------------------------------ transport

    private fun startLink() {
        link?.stop()
        val newLink: RoomLink = when (config.mode) {
            WatchMode.ONLINE_HOST, WatchMode.ONLINE_GUEST -> OnlineLink(
                roomCode = config.roomCode,
                clientId = clientId,
                scope = scope,
                emit = ::onLinkEvent,
                makeHello = { buildHello() }
            )
            WatchMode.LAN_HOST -> LanHostLink(videoServer!!, scope, ::onLinkEvent)
            WatchMode.LAN_GUEST -> LanGuestLink(config.hostIp, config.hostPort, scope, ::onLinkEvent)
        }
        link = newLink
        newLink.start()
    }

    private fun isOnline(): Boolean =
        config.mode == WatchMode.ONLINE_HOST || config.mode == WatchMode.ONLINE_GUEST

    private fun buildHello(): JSONObject = JSONObject()
        .put("t", "hello")
        .put("from", clientId)
        .put("role", if (isHost) "host" else "guest")

    private fun send(json: JSONObject) {
        if (closed) return
        link?.send(json)
    }

    private fun onLinkEvent(event: LinkEvent) {
        if (closed) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            handleLinkEvent(event)
        } else {
            mainHandler.post { if (!closed) handleLinkEvent(event) }
        }
    }

    private fun handleLinkEvent(event: LinkEvent) {
        when (event) {
            is LinkEvent.Phase -> onPhase(event)
            is LinkEvent.Message -> onMessage(event.json)
            is LinkEvent.HostReady -> {
                _ui.update { it.copy(hostIps = event.ips) }
            }
            is LinkEvent.GuestAddress -> {
                lanGuestHostIp = event.hostIp
                lanHttpPort = event.httpPort
            }
        }
    }

    private fun onPhase(event: LinkEvent.Phase) {
        when (event.phase) {
            LinkPhase.CONNECTING -> {
                transportReady = false
                peerOnline = false
                val wasReady = everReady
                _ui.update {
                    it.copy(
                        conn = if (wasReady) ConnState.RECONNECTING else ConnState.CONNECTING,
                        peerOnline = false
                    )
                }
            }
            LinkPhase.READY -> {
                transportReady = true
                everReady = true
                peerOnline = false
                _ui.update { it.copy(conn = ConnState.WAITING_PEER, peerOnline = false) }
            }
            LinkPhase.PEER_ONLINE -> {
                val wasOnline = peerOnline
                peerOnline = true
                lastPeerSeen = SystemClock.elapsedRealtime()
                _ui.update { it.copy(conn = ConnState.CONNECTED, peerOnline = true) }
                if (config.mode == WatchMode.LAN_HOST) {
                    if (!wasOnline) sendStateToPeer()
                } else if (config.mode == WatchMode.LAN_GUEST) {
                    if (!wasOnline) send(buildHello())
                }
            }
            LinkPhase.PEER_OFFLINE -> {
                peerOnline = false
                if (config.mode == WatchMode.LAN_GUEST) {
                    _ui.update { it.copy(conn = ConnState.ERROR, peerOnline = false) }
                } else {
                    _ui.update { it.copy(conn = ConnState.WAITING_PEER, peerOnline = false) }
                }
            }
            LinkPhase.ERROR -> {
                peerOnline = false
                transportReady = false
                _ui.update { it.copy(conn = ConnState.ERROR, peerOnline = false) }
            }
        }
    }

    private fun onMessage(json: JSONObject) {
        val from = json.optString("from")
        if (from == clientId) return
        lastPeerSeen = SystemClock.elapsedRealtime()
        if (!peerOnline && transportReady) {
            peerOnline = true
            _ui.update { it.copy(conn = ConnState.CONNECTED, peerOnline = true) }
            if (isHost) sendStateToPeer()
        }
        when (json.optString("t")) {
            "chat" -> {
                val text = json.optString("text").trim()
                if (text.isNotEmpty()) addChatMessage(text.take(2000), mine = false)
            }
            "sync" -> applyRemoteSync(json.optLong("pos", 0L), json.optBoolean("playing", false))
            "tick" -> if (!isHost) applyTick(json.optLong("pos", 0L), json.optBoolean("playing", false))
            "source" -> {
                val src = json.optJSONObject("source") ?: return
                if (isHost) {
                    if (src.optString("kind") == "url") {
                        rememberHostUrlSource(src)
                        applySourceInternal(src)
                    }
                } else if (src.optString("kind") == "lan" || src.optString("kind") == "url") {
                    lastHostSource = src
                    applySourceInternal(src)
                }
            }
            "state" -> if (!isHost) applyState(json)
            "hello" -> Unit
        }
    }

    private fun sendStateToPeer() {
        if (!isHost) return
        val msg = JSONObject()
        msg.put("t", "state")
        msg.put("from", clientId)
        val src = buildSourceJson()
        if (src != null) msg.put("source", src) else msg.put("source", JSONObject.NULL)
        msg.put("playing", wantsToPlay())
        msg.put("pos", if (hasLoaded) player.currentPosition.coerceAtLeast(0L) else 0L)
        send(msg)
    }

    private fun buildSourceJson(): JSONObject? {
        return when (currentKind) {
            "url" -> {
                val u = currentUrl ?: return null
                if (u.isBlank()) return null
                JSONObject().put("kind", "url").put("url", u).put("title", currentTitle ?: u)
            }
            "lan" -> {
                val ip = lanGuestHostIp ?: return null
                if (lanHttpPort <= 0) return null
                JSONObject().put("kind", "lan")
                    .put("url", "http://$ip:$lanHttpPort/video")
                    .put("title", currentTitle ?: "video")
            }
            else -> null
        }
    }

    private fun broadcastSource() {
        val src = buildSourceJson() ?: return
        send(JSONObject().put("t", "source").put("from", clientId).put("source", src))
    }

    private fun housekeeping() {
        if (closed) return
        val now = SystemClock.elapsedRealtime()
        if (isOnline() && peerOnline && now - lastPeerSeen > 12000) {
            peerOnline = false
            _ui.update { it.copy(conn = ConnState.WAITING_PEER, peerOnline = false) }
        }
        if (isHost && peerOnline && hasLoaded && transportReady) {
            val tick = JSONObject()
                .put("t", "tick")
                .put("from", clientId)
                .put("pos", player.currentPosition.coerceAtLeast(0L))
                .put("playing", wantsToPlay())
            send(tick)
        }
    }

    // ------------------------------------------------------------------ source selection

    fun setUrlSource(raw: String) {
        val url = raw.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val title = url.substringBefore('?').trimEnd('/').substringAfterLast('/').ifBlank { url }
        currentKind = "url"
        currentUrl = url
        currentTitle = title
        loadedKey = "url|$url|$title|$url"
        hasLoaded = true
        player.pause()
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        _ui.update {
            it.copy(
                source = SourceUi(title, false, false),
                hasSource = true,
                playbackError = false,
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
        broadcastSource()
    }

    fun onLocalFilePicked(uri: Uri) {
        if (config.mode != WatchMode.LAN_HOST && config.mode != WatchMode.LAN_GUEST) return
        scope.launch {
            val video = withContext(Dispatchers.IO) { queryLocalVideo(app, uri) }
            if (closed) return@launch
            if (video == null) {
                _ui.update { it.copy(playbackError = true) }
                return@launch
            }
            if (config.mode == WatchMode.LAN_HOST) {
                currentKind = "lan"
                currentTitle = video.name
                videoServer?.setSource(video)
                loadedKey = "local|${video.uri}"
                hasLoaded = true
                player.pause()
                player.setMediaItem(MediaItem.fromUri(uri))
                player.prepare()
                _ui.update {
                    it.copy(
                        source = SourceUi(video.name, true, false),
                        hasSource = true,
                        playbackError = false,
                        isEnded = false,
                        positionMs = 0L,
                        durationMs = 0L
                    )
                }
                broadcastSource()
            } else {
                useGuestLocalVideo(video)
            }
        }
    }

    private fun useGuestLocalVideo(video: LocalVideo) {
        guestLocalUri = video.uri
        guestLocalName = video.name
        val wasPlaying = player.playWhenReady
        val pos = player.currentPosition.coerceAtLeast(0L)
        val src = lastHostSource
        if (src != null && src.optString("kind") == "lan") {
            loadedKey = null
            applySourceInternal(src)
            if (hasLoaded) {
                player.seekTo(pos)
                if (wasPlaying) player.play() else player.pause()
                lastRemoteSeekAt = SystemClock.elapsedRealtime()
                updateSnapshot()
            }
        } else if (!hasLoaded) {
            loadedKey = "guestlocal|${video.uri}"
            hasLoaded = true
            player.pause()
            player.setMediaItem(MediaItem.fromUri(Uri.parse(video.uri)))
            player.prepare()
            _ui.update {
                it.copy(
                    source = SourceUi(video.name, true, false),
                    hasSource = true,
                    playbackError = false,
                    isEnded = false,
                    positionMs = 0L,
                    durationMs = 0L
                )
            }
        }
    }

    private fun rememberHostUrlSource(src: JSONObject) {
        val u = src.optString("url", "")
        if (u.isBlank()) return
        currentKind = "url"
        currentUrl = u
        currentTitle = src.optString("title", "").ifBlank { u }
    }

    private fun applySourceInternal(src: JSONObject) {
        val kind = src.optString("kind", "url")
        val url = src.optString("url", "")
        val titleRaw = src.optString("title", "").ifBlank { url.ifBlank { "video" } }
        var playUri = url
        var displayTitle = titleRaw
        var isLocalFile = false
        var streamed = false
        if (kind == "lan") {
            val localUri = guestLocalUri
            if (localUri != null) {
                playUri = localUri
                displayTitle = guestLocalName ?: titleRaw
                isLocalFile = true
            } else {
                streamed = true
            }
        }
        if (playUri.isBlank()) return
        val key = "$kind|$url|$titleRaw|$playUri"
        if (key == loadedKey && hasLoaded) {
            _ui.update { it.copy(source = SourceUi(displayTitle, isLocalFile, streamed)) }
            return
        }
        loadedKey = key
        hasLoaded = true
        player.pause()
        player.setMediaItem(MediaItem.fromUri(playUri))
        player.prepare()
        _ui.update {
            it.copy(
                source = SourceUi(displayTitle, isLocalFile, streamed),
                hasSource = true,
                playbackError = false,
                isEnded = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
    }

    private fun applyState(json: JSONObject) {
        val src = json.optJSONObject("source")
        if (src != null) {
            lastHostSource = src
            applySourceInternal(src)
        }
        if (!hasLoaded) return
        val playing = json.optBoolean("playing", false)
        val pos = json.optLong("pos", 0L).coerceAtLeast(0L)
        player.seekTo(pos)
        if (playing) player.play() else player.pause()
        lastRemoteSeekAt = SystemClock.elapsedRealtime()
        updateSnapshot()
    }

    // ------------------------------------------------------------------ playback sync

    private fun wantsToPlay(): Boolean =
        hasLoaded && player.playWhenReady &&
            player.playbackState != Player.STATE_ENDED && player.playbackState != Player.STATE_IDLE

    private fun broadcastSync(pos: Long, playing: Boolean) {
        send(
            JSONObject()
                .put("t", "sync")
                .put("from", clientId)
                .put("pos", pos.coerceAtLeast(0L))
                .put("playing", playing)
        )
    }

    fun togglePlay() {
        if (!hasLoaded) return
        val now = SystemClock.elapsedRealtime()
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            player.play()
            lastLocalActionAt = now
            broadcastSync(0L, true)
        } else if (player.playWhenReady) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            player.pause()
            lastLocalActionAt = now
            broadcastSync(pos, false)
        } else {
            val pos = player.currentPosition.coerceAtLeast(0L)
            player.play()
            lastLocalActionAt = now
            broadcastSync(pos, true)
        }
        updateSnapshot()
    }

    fun seekToPosition(ms: Long) {
        if (!hasLoaded) return
        val duration = player.duration.let { if (it == C.TIME_UNSET || it < 0) 0L else it }
        var target = ms.coerceAtLeast(0L)
        if (duration > 0) target = target.coerceAtMost(duration)
        player.seekTo(target)
        lastLocalActionAt = SystemClock.elapsedRealtime()
        broadcastSync(target, wantsToPlay())
        updateSnapshot()
    }

    fun skipBy(deltaMs: Long) {
        if (!hasLoaded) return
        seekToPosition(player.currentPosition + deltaMs)
    }

    private fun applyRemoteSync(pos: Long, playing: Boolean) {
        if (!hasLoaded) return
        player.seekTo(pos.coerceAtLeast(0L))
        if (playing) player.play() else player.pause()
        lastRemoteSeekAt = SystemClock.elapsedRealtime()
        updateSnapshot()
    }

    private fun applyTick(pos: Long, playing: Boolean) {
        if (!hasLoaded) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastLocalActionAt < 700) return
        val safePos = pos.coerceAtLeast(0L)
        val latency = if (config.mode == WatchMode.LAN_GUEST) 40L else 150L
        val target = if (playing) safePos + latency else safePos
        if (player.playWhenReady != playing) {
            player.seekTo(safePos)
            if (playing) player.play() else player.pause()
            lastRemoteSeekAt = now
            updateSnapshot()
            return
        }
        val state = player.playbackState
        if (state != Player.STATE_READY && state != Player.STATE_ENDED) return
        val diff = abs(player.currentPosition - target)
        val threshold = if (playing) {
            if (config.mode == WatchMode.LAN_GUEST) 300L else 700L
        } else {
            400L
        }
        if (diff > threshold && now - lastRemoteSeekAt > 1800) {
            player.seekTo(target)
            lastRemoteSeekAt = now
        }
    }

    private fun updateSnapshot() {
        if (closed) return
        val state = player.playbackState
        val duration = player.duration.let { if (it == C.TIME_UNSET || it < 0) 0L else it }
        val ended = hasLoaded && state == Player.STATE_ENDED
        val pos = if (hasLoaded) player.currentPosition.coerceAtLeast(0L) else 0L
        val buffering = hasLoaded && (state == Player.STATE_BUFFERING || (state == Player.STATE_IDLE && player.playWhenReady))
        val playing = hasLoaded && player.playWhenReady && !ended
        _ui.update {
            it.copy(
                isPlaying = playing,
                isBuffering = buffering,
                isEnded = ended,
                positionMs = if (ended && duration > 0) duration else pos,
                durationMs = duration
            )
        }
    }

    // ------------------------------------------------------------------ chat / misc actions

    private fun addChatMessage(text: String, mine: Boolean) {
        val msg = ChatMessage(nextMessageId++, mine, text, System.currentTimeMillis())
        _ui.update { it.copy(messages = (it.messages + msg).takeLast(300)) }
    }

    fun sendChat(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        val cut = text.take(2000)
        val msg = JSONObject()
            .put("t", "chat")
            .put("from", clientId)
            .put("text", cut)
            .put("ts", System.currentTimeMillis())
        send(msg)
        addChatMessage(cut, mine = true)
    }

    fun retryPlayback() {
        if (!hasLoaded) return
        _ui.update { it.copy(playbackError = false) }
        player.prepare()
    }

    fun retryConnection() {
        if (closed) return
        if (config.mode == WatchMode.LAN_GUEST) {
            peerOnline = false
            transportReady = false
            everReady = false
            _ui.update { it.copy(conn = ConnState.CONNECTING, peerOnline = false) }
            startLink()
        } else if (config.mode == WatchMode.LAN_HOST) {
            peerOnline = false
            transportReady = false
            everReady = false
            _ui.update { it.copy(conn = ConnState.CONNECTING, peerOnline = false) }
            startLink()
        }
    }

    fun close() {
        if (closed) return
        closed = true
        runCatching { link?.stop() }
        link = null
        runCatching { videoServer?.stop() }
        videoServer = null
        runCatching { player.removeListener(playerListener) }
        runCatching { player.release() }
        scope.cancel()
    }
}
