package com.famo2004.hampardeh

import com.famo2004.hampardeh.net.RoomCipher
import com.famo2004.hampardeh.net.RoomCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomCryptoTest {
    @Test
    fun generatesAndNormalizesCodes() {
        val code = RoomCodes.generate()
        assertEquals(8, code.length)
        assertTrue(code.all { it in "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" })
        assertEquals("ABCD2345", RoomCodes.normalize("abcd-2345"))
        assertEquals("ABCD-2345", RoomCodes.pretty("ABCD2345"))
        assertTrue(RoomCodes.isValid("ABCD2345"))
        assertEquals(8, RoomCodes.generate().length)
    }

    @Test
    fun encryptsAndDecryptsWithSameRoom() {
        val cipher = RoomCipher("ABCD2345")
        val plain = """{"t":"chat","from":"x","text":"سلام hello 123"}"""
        val enc = cipher.encrypt(plain)
        assertNotEquals(plain, enc)
        assertEquals(plain, cipher.decrypt(enc))
        val enc2 = cipher.encrypt(plain)
        assertNotEquals(enc, enc2) // random IV
    }

    @Test
    fun cannotDecryptWithOtherRoomOrGarbage() {
        val a = RoomCipher("ABCD2345")
        val b = RoomCipher("ABCD2346")
        val enc = a.encrypt("secret")
        assertNull(b.decrypt(enc))
        assertNull(a.decrypt("not-base64!!"))
        assertNull(a.decrypt(""))
    }

    @Test
    fun topicIsDeterministicAndHidesTheCode() {
        val t1 = RoomCipher("ABCD2345").topic
        val t2 = RoomCipher("ABCD2345").topic
        val t3 = RoomCipher("ABCD2346").topic
        assertNotNull(t1)
        assertEquals(t1, t2)
        assertNotEquals(t1, t3)
        assertTrue(t1.startsWith("hampardeh/v1/"))
        assertTrue(t1.removePrefix("hampardeh/v1/").matches(Regex("[0-9a-f]{16}")))
        assertTrue(!t1.contains("ABCD2345"))
    }
}
