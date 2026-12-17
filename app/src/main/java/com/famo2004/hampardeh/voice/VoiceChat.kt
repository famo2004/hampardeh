package com.famo2004.hampardeh.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Handler
import android.os.HandlerThread
import java.nio.ByteBuffer

/**
 * Live voice chat over the room transport.
 * - Capture: AudioRecord (48 kHz mono PCM16, voice-communication source with echo/noise reduction)
 *   -> MediaCodec AAC-LC encoder (1024-sample frames, ~21 ms at 48 kbps) for low delay.
 * - Playback: one MediaCodec AAC decoder + low-latency AudioTrack per remote speaker, non-blocking writes
 *   so a slow speaker never delays other voices or the network loop.
 * Callbacks onConfig/onFrame/onCaptureStopped/onError are called from background threads.
 */
class VoiceChat(
    private val onConfig: (ByteArray) -> Unit,
    private val onFrame: (ByteArray) -> Unit,
    private val onCaptureStopped: () -> Unit,
    private val onError: (String) -> Unit
) {
    companion object {
        const val SAMPLE_RATE = 48000
        const val CHUNK_SAMPLES = 1024 // 21.3 ms (one AAC-LC frame)
        const val FRAME_US = 21_333L
        const val BIT_RATE = 48000
    }

    private val rxThread = HandlerThread("wmt-voice-rx").apply { start() }
    private val rxHandler = Handler(rxThread.looper)
    private val remotes = HashMap<String, RemoteVoice>()

    @Volatile private var muted = false
    @Volatile private var micActive = false
    @Volatile private var restartRequested = false
    @Volatile private var released = false
    private var captureThread: Thread? = null

    fun startCapture(): Boolean {
        if (released) return false
        if (captureThread?.isAlive == true) {
            if (!micActive) {
                restartRequested = true
                micActive = true
            }
            return true
        }
        micActive = true
        restartRequested = false
        captureThread = Thread({ captureLoop() }, "wmt-voice-tx").apply { start() }
        return true
    }

    fun stopCapture() {
        micActive = false
        restartRequested = false
    }

    fun setMuted(m: Boolean) {
        muted = m
        rxHandler.post {
            for (v in remotes.values) runCatching { v.setMuted(m) }
        }
    }

    fun onRemoteConfig(from: String, data: ByteArray) {
        rxHandler.post {
            if (released) return@post
            val v = remotes[from] ?: RemoteVoice { msg -> onError(msg) }.also { remotes[from] = it }
            v.onConfig(data)
        }
    }

    fun onRemoteFrame(from: String, seq: Long, data: ByteArray) {
        rxHandler.post {
            if (released) return@post
            remotes[from]?.onFrame(seq, data)
        }
    }

    fun onRemoteStop(from: String) {
        rxHandler.post {
            remotes.remove(from)?.release()
        }
    }

    fun release() {
        if (released) return
        released = true
        micActive = false
        restartRequested = false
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
        var encoder: MediaCodec? = null
        var initialized = false
        var aec: AcousticEchoCanceler? = null
        var ns: NoiseSuppressor? = null
        try {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                onError("audio init failed")
                return
            }
            fun openRecord(source: Int): AudioRecord = AudioRecord(
                source,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuf * 2, 8192)
            )
            var rec = openRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { rec.release() }
                rec = openRecord(MediaRecorder.AudioSource.MIC)
            }
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                rec.release()
                onError("microphone unavailable")
                return
            }
            record = rec
            aec = if (AcousticEchoCanceler.isAvailable()) runCatching { AcousticEchoCanceler.create(rec.audioSessionId) }.getOrNull() else null
            runCatching { aec?.enabled = true }
            ns = if (NoiseSuppressor.isAvailable()) runCatching { NoiseSuppressor.create(rec.audioSessionId) }.getOrNull() else null
            runCatching { ns?.enabled = true }
            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            enc.start()
            encoder = enc
            rec.startRecording()
            initialized = true

            val pcm = ByteArray(CHUNK_SAMPLES * 2)
            val info = MediaCodec.BufferInfo()
            val configSent = BooleanArray(1)
            var ptsUs = 0L

            while (micActive && !released) {
                val n = rec.read(pcm, 0, pcm.size)
                if (n <= 0) continue
                var offset = 0
                while (offset < n) {
                    val inIdx = enc.dequeueInputBuffer(10_000)
                    if (inIdx < 0) break
                    val buf = enc.getInputBuffer(inIdx) ?: break
                    buf.clear()
                    val toCopy = minOf(buf.remaining(), n - offset)
                    buf.put(pcm, offset, toCopy)
                    enc.queueInputBuffer(inIdx, 0, toCopy, ptsUs, 0)
                    ptsUs += toCopy / 2L * 1_000_000L / SAMPLE_RATE
                    offset += toCopy
                }
                drainEncoder(enc, info, configSent)
            }

            // Flush the encoder after the mic was turned off.
            runCatching {
                val inIdx = enc.dequeueInputBuffer(50_000)
                if (inIdx >= 0) enc.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                var guard = 0
                while (guard < 10 && !released) {
                    val outIdx = enc.dequeueOutputBuffer(info, 50_000)
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        guard++
                        continue
                    }
                    if (outIdx < 0) continue
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0) {
                        val out = enc.getOutputBuffer(outIdx)
                        if (out != null) {
                            out.position(info.offset)
                            out.limit(info.offset + info.size)
                            val b = ByteArray(info.size)
                            out.get(b)
                            onFrame(b)
                        }
                    }
                    enc.releaseOutputBuffer(outIdx, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
        } catch (e: Exception) {
            if (!released && micActive) onError(e.message ?: "voice capture error")
        } finally {
            micActive = false
            runCatching { aec?.release() }
            runCatching { ns?.release() }
            aec = null
            ns = null
            runCatching { record?.stop() }
            runCatching { record?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            if (restartRequested && !released) {
                restartRequested = false
                micActive = true
                captureThread = Thread({ captureLoop() }, "wmt-voice-tx").apply { start() }
            } else if (initialized && !released) {
                onCaptureStopped()
            }
        }
    }

    private fun drainEncoder(enc: MediaCodec, info: MediaCodec.BufferInfo, configSent: BooleanArray) {
        while (true) {
            val outIdx = enc.dequeueOutputBuffer(info, 0)
            if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
            if (outIdx < 0) continue
            val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
            if (isConfig) {
                if (!configSent[0] && info.size > 0) {
                    val out = enc.getOutputBuffer(outIdx)
                    if (out != null) {
                        out.position(info.offset)
                        out.limit(info.offset + info.size)
                        val b = ByteArray(info.size)
                        out.get(b)
                        configSent[0] = true
                        onConfig(b)
                    }
                }
            } else if (info.size > 0) {
                val out = enc.getOutputBuffer(outIdx)
                if (out != null) {
                    out.position(info.offset)
                    out.limit(info.offset + info.size)
                    val b = ByteArray(info.size)
                    out.get(b)
                    onFrame(b)
                }
            }
            enc.releaseOutputBuffer(outIdx, false)
        }
    }

    private inner class RemoteVoice(private val errorSink: (String) -> Unit) {
        private var decoder: MediaCodec? = null
        private var track: AudioTrack? = null
        private var configured = false
        private var released = false
        private var lastSeq = -1L

        fun setMuted(m: Boolean) {
            runCatching { track?.setVolume(if (m) 0f else 1f) }
        }

        fun onConfig(csd: ByteArray) {
            if (configured || released) return
            try {
                val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, 1)
                fmt.setByteBuffer("csd-0", ByteBuffer.wrap(csd))
                val dec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                dec.configure(fmt, null, null, 0)
                dec.start()
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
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
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, 4096))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build()
                tr.play()
                if (muted) tr.setVolume(0f)
                decoder = dec
                track = tr
                configured = true
            } catch (e: Exception) {
                errorSink(e.message ?: "voice playback error")
                release()
            }
        }

        fun onFrame(seq: Long, data: ByteArray) {
            if (!configured || released) return
            val dec = decoder ?: return
            val tr = track ?: return
            try {
                val info = MediaCodec.BufferInfo()
                fun drain() {
                    while (true) {
                        val outIdx = dec.dequeueOutputBuffer(info, 0)
                        if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                        if (outIdx < 0) continue
                        if (info.size > 0) {
                            val outBuf = dec.getOutputBuffer(outIdx)
                            if (outBuf != null) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val pcm = ByteArray(info.size)
                                outBuf.get(pcm)
                                // Non-blocking write: if the buffer is full, skip rather than build up delay.
                                runCatching { tr.write(pcm, 0, pcm.size, AudioTrack.WRITE_NON_BLOCKING) }
                            }
                        }
                        dec.releaseOutputBuffer(outIdx, false)
                    }
                }
                drain()
                val inIdx = dec.dequeueInputBuffer(0)
                if (inIdx >= 0) {
                    val buf = dec.getInputBuffer(inIdx)
                    if (buf != null && data.isNotEmpty() && data.size <= buf.capacity()) {
                        buf.clear()
                        buf.put(data)
                        val pts = if (seq > lastSeq) seq * FRAME_US else (lastSeq + 1) * FRAME_US
                        lastSeq = if (seq > lastSeq) seq else lastSeq + 1
                        dec.queueInputBuffer(inIdx, 0, data.size, pts, 0)
                    } else {
                        dec.queueInputBuffer(inIdx, 0, 0, 0, 0)
                    }
                }
                drain()
            } catch (e: Exception) {
                errorSink(e.message ?: "voice decode error")
                release()
            }
        }

        fun release() {
            if (released) return
            released = true
            configured = false
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            decoder = null
            runCatching { track?.pause() }
            runCatching { track?.flush() }
            runCatching { track?.release() }
            track = null
        }
    }
}
