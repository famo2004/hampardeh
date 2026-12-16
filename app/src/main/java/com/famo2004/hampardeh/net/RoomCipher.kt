package com.famo2004.hampardeh.net

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object RoomCodes {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    fun generate(length: Int = 8): String = buildString {
        repeat(length) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }

    fun normalize(input: String): String {
        val upper = input.uppercase()
        return buildString {
            for (ch in upper) {
                if (ch in ALPHABET) append(ch)
            }
        }
    }

    fun pretty(code: String): String =
        if (code.length == 8) code.substring(0, 4) + "-" + code.substring(4) else code

    fun isValid(code: String): Boolean = code.length == 8
}

class RoomCipher(code: String) {
    private val key = SecretKeySpec(
        MessageDigest.getInstance("SHA-256").digest("hampardeh/v1|$code".toByteArray(Charsets.UTF_8)),
        "AES"
    )
    private val random = SecureRandom()

    val topic: String = "hampardeh/v1/" + MessageDigest.getInstance("SHA-256")
        .digest("topic|$code".toByteArray(Charsets.UTF_8))
        .take(8)
        .joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

    fun encrypt(plain: String): String {
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + ct, Base64.NO_WRAP)
    }

    fun decrypt(encoded: String): String? = try {
        val all = Base64.decode(encoded, Base64.NO_WRAP)
        if (all.size < 13) {
            null
        } else {
            val iv = all.copyOfRange(0, 12)
            val ct = all.copyOfRange(12, all.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }
    } catch (_: Exception) {
        null
    }
}
