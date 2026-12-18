package com.famo2004.hampardeh.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Handler
import android.os.HandlerThread
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Cross-platform live voice over the room transport (Android, Windows, Web).
 * 16 kHz mono PCM -> IMA ADPCM (4-bit, ~64 kbps, 40 ms frames) -> base64 in `voice_frame` messages.
 * No MediaCodec is involved, so there is no codec delay and every platform can encode/decode it.
 */
class VoiceChat(
    private val onConfig: (ByteArray) -> Unit,
    private val onFrame: (ByteArray) -> Unit,
    private val onCaptureStopped: () -> Unit,
    private val onError: (String) -> Unit
) {
    private val rxThread = HandlerThread("wmt-voice-rx").apply { start() }
    private val rxHandler = Handler(rxThread.looper)
    private val remotes = HashMap<String, RemoteVoice>()

    @Volatile private var muted = false
    @Volatile private var micActive = false
    @Volatile private var released = false
    private var captureThread: Thread? = null

    fun startCapture(): Boolean {
        if (released) return false
        if (captureThread?.isAlive == true) { micActive = true; return true }
        micActive = true
        captureThread = Thread({ captureLoop() }, "wmt-voice-tx").apply { start() }
        return true
    }

    fun stopCapture() { micActive = false }

    fun setMuted(m: Boolean) {
        muted = m
        rxHandler.post { for (v in remotes.values) runCatching { v.setMuted(m) } }
    }

    fun onRemoteConfig(from: String, data: ByteArray) {
        // ADPCM needs no codec config; kept for wire compatibility.
    }

    fun onRemoteFrame(from: String, seq: Long, data: ByteArray) {
        rxHandler.post {
            if (released) return@post
            val v = remotes[from] ?: RemoteVoice { msg -> onError(msg) }.also { remotes[from] = it }
            v.onFrame(data)
        }
    }

    fun onRemoteStop(from: String) {
        rxHandler.post { remotes.remove(from)?.release() }
    }

    fun release() {
        if (released) return
        released = true
        micActive = false
        runCatching { captureThread?.interrupt() }
        rxHandler.post {
            for (v in remotes.values) runCatching { v.release() }
            remotes.clear()
            rxThread.quitSafely()
        }
    }

    @SuppressLint("MissingPermission")
    private fun captureLoop() {
        var record: AudioRecord? = null
        var aec: AcousticEchoCanceler? = null
        var ns: NoiseSuppressor? = null
        var agc: AutomaticGainControl? = null
        var initialized = false
        try {
            val targetRate = Adpcm.SAMPLE_RATE
            fun makeRecord(capRate: Int, source: Int): AudioRecord? {
                val minBuf = AudioRecord.getMinBufferSize(capRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                if (minBuf <= 0) return null
                val r = AudioRecord(source, capRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf * 2, 8192))
                if (r.state != AudioRecord.STATE_INITIALIZED) { runCatching { r.release() }; return null }
                return r
            }
            // Most phones apply echo cancellation/noise suppression/AGC properly at 48 kHz.
            var capRate = 48000
            var rec = makeRecord(48000, MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                ?: makeRecord(48000, MediaRecorder.AudioSource.MIC)
            if (rec == null) {
                capRate = targetRate
                rec = makeRecord(targetRate, MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                    ?: makeRecord(targetRate, MediaRecorder.AudioSource.MIC)
            }
            if (rec == null) { onError("microphone unavailable"); return }
            record = rec
            aec = if (AcousticEchoCanceler.isAvailable()) runCatching { AcousticEchoCanceler.create(rec.audioSessionId) }.getOrNull() else null
            runCatching { aec?.enabled = true }
            ns = if (NoiseSuppressor.isAvailable()) runCatching { NoiseSuppressor.create(rec.audioSessionId) }.getOrNull() else null
            runCatching { ns?.enabled = true }
            agc = if (AutomaticGainControl.isAvailable()) runCatching { AutomaticGainControl.create(rec.audioSessionId) }.getOrNull() else null
            runCatching { agc?.enabled = true }
            rec.startRecording()
            initialized = true
            onConfig(ByteArray(0))
            val ratio = capRate / targetRate
            val rawBuf = ShortArray(Adpcm.CHUNK_SAMPLES * ratio)
            val outBuf = ShortArray(Adpcm.CHUNK_SAMPLES)
            while (micActive && !released) {
                var filled = 0
                while (filled < rawBuf.size && micActive && !released) {
                    val n = rec.read(rawBuf, filled, rawBuf.size - filled)
                    if (n <= 0) break
                    filled += n
                }
                if (filled > 0) {
                    if (ratio == 1) {
                        val frame = if (filled == outBuf.size) rawBuf else rawBuf.copyOf(filled)
                        onFrame(Adpcm.encode(frame))
                    } else {
                        for (i in 0 until Adpcm.CHUNK_SAMPLES) {
                            var sum = 0
                            for (j in 0 until ratio) {
                                val idx = i * ratio + j
                                if (idx < filled) sum += rawBuf[idx].toInt()
                            }
                            outBuf[i] = (sum / ratio).toShort()
                        }
                        onFrame(Adpcm.encode(outBuf))
                    }
                }
            }
        } catch (e: Exception) {
            if (!released && micActive) onError(e.message ?: "voice capture error")
        } finally {
            micActive = false
            runCatching { aec?.release() }
            runCatching { ns?.release() }
            runCatching { agc?.release() }
            runCatching { record?.stop() }
            runCatching { record?.release() }
            if (initialized && !released) onCaptureStopped()
        }
    }

    private inner class RemoteVoice(private val errorSink: (String) -> Unit) {
        private var track: AudioTrack? = null
        @Volatile private var released = false
        private val queue = LinkedBlockingQueue<ShortArray>(12)
        private val thread = Thread({ playbackLoop() }, "wmt-voice-play").apply { isDaemon = true; start() }

        private fun ensureTrack(): AudioTrack? {
            if (released) return null
            track?.let { return it }
            return try {
                val minBuf = AudioTrack.getMinBufferSize(
                    Adpcm.SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                )
                val tr = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(Adpcm.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf * 2, 4800))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build()
                tr.play()
                if (muted) tr.setVolume(0f)
                track = tr
                tr
            } catch (e: Exception) {
                errorSink(e.message ?: "voice playback error")
                null
            }
        }

        fun setMuted(m: Boolean) {
            runCatching { track?.setVolume(if (m) 0f else 1f) }
        }

        fun onFrame(data: ByteArray) {
            if (released) return
            val pcm = runCatching { Adpcm.decode(data) }.getOrNull() ?: return
            // Keep a small jitter buffer; drop oldest if the network burst is too large.
            while (queue.remainingCapacity() == 0) queue.poll()
            queue.offer(pcm)
        }

        private fun playbackLoop() {
            while (!released) {
                val pcm = try { queue.poll(200, TimeUnit.MILLISECONDS) } catch (_: InterruptedException) { null } ?: continue
                if (released) break
                val tr = ensureTrack() ?: continue
                try {
                    // Blocking write keeps the stream smooth (no half-written frames).
                    tr.write(pcm, 0, pcm.size)
                } catch (_: Exception) {}
            }
        }

        fun release() {
            if (released) return
            released = true
            runCatching { thread.interrupt() }
            queue.clear()
            runCatching { track?.pause() }
            runCatching { track?.flush() }
            runCatching { track?.release() }
            track = null
        }
    }
}
