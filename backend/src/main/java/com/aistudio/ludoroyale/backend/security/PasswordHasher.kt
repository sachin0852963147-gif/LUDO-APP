package com.aistudio.ludoroyale.backend.security

import java.security.MessageDigest
import java.security.SecureRandom

object PasswordHasher {
    private val secureRandom = SecureRandom()

    fun hash(password: String): String {
        val saltBytes = ByteArray(16)
        secureRandom.nextBytes(saltBytes)
        val saltHex = saltBytes.toHex()
        val digest = sha256("$saltHex:$password")
        return "$saltHex:$digest"
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        val saltHex = parts[0]
        val expectedHash = parts[1]
        val actualHash = sha256("$saltHex:$password")
        return MessageDigest.isEqual(expectedHash.toByteArray(), actualHash.toByteArray())
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
