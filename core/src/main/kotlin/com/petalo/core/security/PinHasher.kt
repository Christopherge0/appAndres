package com.petalo.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Guarda el PIN como un resumen con sal; nunca se guarda el PIN en sí. */
object PinHasher {
    private const val ROUNDS = 20_000

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hash(pin: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val pinBytes = pin.toByteArray()
        var digest = (salt + pin).toByteArray()
        repeat(ROUNDS) { digest = md.digest(digest + pinBytes) }
        return Base64.getEncoder().encodeToString(digest)
    }

    fun matches(pin: String, salt: String, expectedHash: String): Boolean =
        MessageDigest.isEqual(hash(pin, salt).toByteArray(), expectedHash.toByteArray())

    fun isValidPin(pin: String): Boolean = pin.length in 4..8 && pin.all { it.isDigit() }
}
