package com.famo2004.hampardeh.screenshare

import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import java.nio.ByteBuffer

/** Decodes a remote H.264 screen share into a Surface (owned by the UI). All work runs on its own thread. */
class RemoteScreenDecoder(private val onError: (String) -> Unit) {
    private val thread = HandlerThread("wmt-screen-rx").apply { start() }
    private val handler = Handler(thread.looper)
    private var decoder: MediaCodec? = null
    private var surface: Surface? = null
    private var config: ByteArray? = null
    private var width = 0
    private var height = 0
    private var configured = false
    private var released = false
    private var ptsUs = 0L

    fun attachSurface(s: Surface?) {
        handler.post {
            if (released) return@post
            if (surface === s) return@post
            surface = s
            reconfigure()
        }
    }

    fun onConfig(csd: ByteArray, w: Int, h: Int) {
        handler.post {
            if (released) return@post
            val changed = width != w || height != h || config == null || !csd.contentEquals(config)
            config = csd.copyOf()
            width = w
            height = h
            if (changed) reconfigure()
        }
    }

    fun onFrame(data: ByteArray, key: Boolean) {
        handler.post {
            if (released || !configured) return@post
            val dec = decoder ?: return@post
            try {
                val inIdx = dec.dequeueInputBuffer(0)
                if (inIdx >= 0) {
                    val buf = dec.getInputBuffer(inIdx)
                    if (buf != null && data.isNotEmpty() && data.size <= buf.capacity()) {
                        buf.clear()
                        buf.put(data)
                        ptsUs += 66_666L
                        dec.queueInputBuffer(inIdx, 0, data.size, ptsUs, if (key) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                    } else {
                        dec.queueInputBuffer(inIdx, 0, 0, ptsUs, 0)
                    }
                }
                val info = MediaCodec.BufferInfo()
                var guard = 0
                while (guard < 32) {
                    guard++
                    val outIdx = dec.dequeueOutputBuffer(info, 0)
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (outIdx < 0) continue
                    dec.releaseOutputBuffer(outIdx, true)
                }
            } catch (e: Exception) {
                onError(e.message ?: "screen decode error")
                releaseCodec()
            }
        }
    }

    fun release() {
        handler.post {
            if (released) return@post
            released = true
            releaseCodec()
            thread.quitSafely()
        }
    }

    private fun reconfigure() {
        releaseCodec()
        val s = surface
        val cfg = config
        if (s == null || cfg == null || width <= 0 || height <= 0) return
        try {
            val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height)
            fmt.setByteBuffer("csd-0", ByteBuffer.wrap(cfg))
            val dec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            dec.configure(fmt, s, null, 0)
            dec.start()
            decoder = dec
            configured = true
            ptsUs = 0L
        } catch (e: Exception) {
            onError(e.message ?: "screen decoder init error")
            configured = false
        }
    }

    private fun releaseCodec() {
        configured = false
        runCatching { decoder?.stop() }
        runCatching { decoder?.release() }
        decoder = null
    }
}
