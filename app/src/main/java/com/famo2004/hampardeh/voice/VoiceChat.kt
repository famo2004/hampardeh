package com.famo2004.hampardeh.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Handler
import android.os.HandlerThread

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
        var initialized = false
        try {
            val rate = Adpcm.SAMPLE_RATE
            val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (minBuf <= 0) { onError("audio init failed"); return }
            fun openRecord(source: Int): AudioRecord = AudioRecord(
                source, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf * 2, 4096)
            )
            var rec = openRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { rec.release() }
                rec = openRecord(MediaRecorder.AudioSource.MIC)
            }
            if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); onError("microphone unavailable"); return }
            record = rec
            aec = if (AcousticEchoCanceler.isAvailable()) runCatching { AcousticEchoCanceler.create(rec.audioSessionId) }.getOrNull() else null
            runCatching { aec?.enabled = true }
            ns = if (NoiseSuppressor.isAvailable()) runCatching { NoiseSuppressor.create(rec.audioSessionId) }.getOrNull() else null
            runCatching { ns?.enabled = true }
            rec.startRecording()
            initialized = true
            onConfig(ByteArray(0))
            val shortBuf = ShortArray(Adpcm.CHUNK_SAMPLES)
            while (micActive && !released) {
                var filled = 0
                while (filled < shortBuf.size && micActive && !released) {
                    val n = rec.read(shortBuf, filled, shortBuf.size - filled)
                    if (n <= 0) break
                    filled += n
                }
                if (filled > 0) {
                    val frame = if (filled == shortBuf.size) shortBuf else shortBuf.copyOf(filled)
                    onFrame(Adpcm.encode(frame))
                }
            }
        } catch (e: Exception) {
            if (!released && micActive) onError(e.message ?: "voice capture error")
        } finally {
            micActive = false
            runCatching { aec?.release() }
            runCatching { ns?.release() }
            runCatching { record?.stop() }
            runCatching { record?.release() }
            if (initialized && !released) onCaptureStopped()
        }
    }

    private inner class RemoteVoice(private val errorSink: (String) -> Unit) {
        private var track: AudioTrack? = null
        private var released = false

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
                    .setBufferSizeInBytes(maxOf(minBuf, 2048))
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
            val tr = ensureTrack() ?: return
            try {
                val pcm = Adpcm.decode(data)
                // Non-blocking write; drop audio rather than build delay when the buffer is full.
                runCatching { tr.write(pcm, 0, pcm.size, AudioTrack.WRITE_NON_BLOCKING) }
            } catch (_: Exception) {
            }
        }

        fun release() {
            if (released) return
            released = true
            runCatching { track?.pause() }
            runCatching { track?.flush() }
            runCatching { track?.release() }
            track = null
        }
    }
}
