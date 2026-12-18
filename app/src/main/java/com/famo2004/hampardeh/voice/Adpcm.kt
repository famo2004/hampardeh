package com.famo2004.hampardeh.voice

/** IMA ADPCM mono 16-bit codec used for cross-platform low-latency voice (Android, Windows, Web). */
object Adpcm {
    const val SAMPLE_RATE = 24000
    const val CHUNK_SAMPLES = 960 // 40 ms
    const val FRAME_US = 40_000L

    private val indexTable = intArrayOf(-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8)
    private val stepTable = intArrayOf(
        7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31,
        34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143,
        157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658,
        724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024,
        3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
        15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
    )

    fun encode(samples: ShortArray): ByteArray {
        var pred = 0
        var index = 0
        val out = ByteArray((samples.size + 1) / 2)
        var i = 0
        var oi = 0
        while (i < samples.size) {
            var code = encodeSample(samples[i].toInt(), pred, index)
            // update state (same math as decode)
            val step = stepTable[index]
            var diff = step shr 3
            if (code and 4 != 0) diff += step
            if (code and 2 != 0) diff += step shr 1
            if (code and 1 != 0) diff += step shr 2
            pred = (if (code and 8 != 0) pred - diff else pred + diff).coerceIn(-32768, 32767)
            index = (index + indexTable[code and 7]).coerceIn(0, 88)
            var b = (code and 0x0F).toByte()
            if (i + 1 < samples.size) {
                var code2 = encodeSample(samples[i + 1].toInt(), pred, index)
                val step2 = stepTable[index]
                var diff2 = step2 shr 3
                if (code2 and 4 != 0) diff2 += step2
                if (code2 and 2 != 0) diff2 += step2 shr 1
                if (code2 and 1 != 0) diff2 += step2 shr 2
                pred = (if (code2 and 8 != 0) pred - diff2 else pred + diff2).coerceIn(-32768, 32767)
                index = (index + indexTable[code2 and 7]).coerceIn(0, 88)
                b = ((code and 0x0F) or ((code2 and 0x0F) shl 4)).toByte()
                i += 2
            } else {
                i += 1
            }
            out[oi++] = b
        }
        return out
    }

    private fun encodeSample(sample: Int, pred: Int, index: Int): Int {
        val step = stepTable[index]
        var diff = sample - pred
        var code = 0
        if (diff < 0) {
            code = 8
            diff = -diff
        }
        val delta = if (diff > 32767) 32767 else diff
        if (delta >= step) {
            code = code or 4
            diff = delta - step
        } else {
            diff = delta
        }
        if (diff >= (step shr 1)) {
            code = code or 2
            diff -= step shr 1
        }
        if (diff >= (step shr 2)) code = code or 1
        return code
    }

    fun decode(data: ByteArray, sampleCount: Int = data.size * 2): ShortArray {
        val out = ShortArray(sampleCount)
        var pred = 0
        var index = 0
        var oi = 0
        for (b in data) {
            if (oi >= sampleCount) break
            out[oi++] = decodeNibble(b.toInt() and 0x0F, pred, index).also {
                val t = update(b.toInt() and 0x0F, pred, index)
                pred = t.first; index = t.second
            }
            if (oi >= sampleCount) break
            out[oi++] = decodeNibble((b.toInt() shr 4) and 0x0F, pred, index).also {
                val t = update((b.toInt() shr 4) and 0x0F, pred, index)
                pred = t.first; index = t.second
            }
        }
        return out
    }

    private fun decodeNibble(code: Int, pred: Int, index: Int): Short {
        var step = stepTable[index]
        var diff = step shr 3
        if (code and 4 != 0) diff += step
        if (code and 2 != 0) diff += step shr 1
        if (code and 1 != 0) diff += step shr 2
        val v = (if (code and 8 != 0) pred - diff else pred + diff).coerceIn(-32768, 32767)
        return v.toShort()
    }

    private fun update(code: Int, pred: Int, index: Int): Pair<Int, Int> {
        var step = stepTable[index]
        var diff = step shr 3
        if (code and 4 != 0) diff += step
        if (code and 2 != 0) diff += step shr 1
        if (code and 1 != 0) diff += step shr 2
        step = stepTable[index]
        val nextPred = (if (code and 8 != 0) pred - diff else pred + diff).coerceIn(-32768, 32767)
        val nextIndex = (index + indexTable[code and 7]).coerceIn(0, 88)
        return nextPred to nextIndex
    }
}
