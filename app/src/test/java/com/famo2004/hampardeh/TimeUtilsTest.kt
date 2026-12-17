package com.famo2004.hampardeh

import com.famo2004.hampardeh.util.SyncPolicy
import com.famo2004.hampardeh.util.formatTimeMs
import com.famo2004.hampardeh.util.parseTimestampToMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeUtilsTest {
    @Test
    fun parsesMinutesAndSeconds() {
        assertEquals(754_000L, parseTimestampToMs("12:34"))
        assertEquals(0L, parseTimestampToMs("0:00"))
        assertEquals(59 * 60_000L + 59_000L, parseTimestampToMs("59:59"))
    }

    @Test
    fun parsesHoursMinutesSeconds() {
        assertEquals(3_920_000L, parseTimestampToMs("1:05:20"))
        assertEquals(0L, parseTimestampToMs("0:00:00"))
    }

    @Test
    fun parsesSecondsAndPersianDigits() {
        assertEquals(45_000L, parseTimestampToMs("45"))
        assertEquals(754_000L, parseTimestampToMs("۱۲:۳۴"))
        assertEquals(3_920_000L, parseTimestampToMs(" ۱:۰۵:۲۰ "))
    }

    @Test
    fun rejectsBadInputs() {
        assertNull(parseTimestampToMs(""))
        assertNull(parseTimestampToMs("abc"))
        assertNull(parseTimestampToMs("12:60"))
        assertNull(parseTimestampToMs("1:60:00"))
        assertNull(parseTimestampToMs("1:2:3:4"))
        assertNull(parseTimestampToMs("-5"))
    }

    @Test
    fun formatsTime() {
        assertEquals("00:00", formatTimeMs(0))
        assertEquals("01:05", formatTimeMs(65_000))
        assertEquals("1:01:01", formatTimeMs(3_661_000))
        assertEquals("00:00", formatTimeMs(-500))
    }

    @Test
    fun masterIsSmallestId() {
        assertEquals("a", SyncPolicy.masterId("b", listOf("c", "a")))
        assertEquals("me", SyncPolicy.masterId("me", emptyList()))
        assertEquals("b", SyncPolicy.masterId("b", listOf("x", "y")))
    }

    @Test
    fun tickTargetAndDrift() {
        assertEquals(1_150L, SyncPolicy.tickTarget(1_000L, playing = true, latencyMs = 150L))
        assertEquals(1_000L, SyncPolicy.tickTarget(1_000L, playing = false, latencyMs = 150L))
        assertTrue(SyncPolicy.shouldCorrectDrift(2_000L, 1_000L, playing = true, lan = false, playbackReady = true, msSinceLastRemoteSeek = 3_000L))
        assertFalse(SyncPolicy.shouldCorrectDrift(1_200L, 1_000L, playing = true, lan = false, playbackReady = true, msSinceLastRemoteSeek = 3_000L))
        assertFalse(SyncPolicy.shouldCorrectDrift(2_000L, 1_000L, playing = true, lan = false, playbackReady = false, msSinceLastRemoteSeek = 3_000L))
        assertFalse(SyncPolicy.shouldCorrectDrift(2_000L, 1_000L, playing = true, lan = false, playbackReady = true, msSinceLastRemoteSeek = 500L))
    }
}
