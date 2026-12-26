package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class HashedPin(
    val hashHex: String,
    val saltHex: String,
    val iterations: Int
)

object PinSecurityUtils {
    const val PIN_LENGTH = 6
    const val DEFAULT_ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    private val pinRegex = Regex("^\\d{$PIN_LENGTH}$")
    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean = pinRegex.matches(pin)

    fun hashPin(
        pin: String,
        salt: ByteArray = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) },
        iterations: Int = DEFAULT_ITERATIONS
    ): HashedPin {
        require(isValidPinFormat(pin)) { "Security PIN must be exactly $PIN_LENGTH digits." }
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hashBytes = factory.generateSecret(spec).encoded
            try {
                HashedPin(
                    hashHex = hashBytes.toHexString(),
                    saltHex = salt.toHexString(),
                    iterations = iterations
                )
            } finally {
                hashBytes.fill(0)
            }
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    fun verifyPin(
        pin: String,
        storedHashHex: String,
        storedSaltHex: String,
        iterations: Int
    ): Boolean {
        if (!isValidPinFormat(pin) || storedHashHex.isBlank() || storedSaltHex.isBlank() || iterations <= 0) {
            return false
        }
        val salt = storedSaltHex.hexToByteArray() ?: return false
        val expectedHash = storedHashHex.hexToByteArray() ?: return false
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, expectedHash.size * 8)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val candidateHash = factory.generateSecret(spec).encoded
            try {
                MessageDigest.isEqual(candidateHash, expectedHash)
            } finally {
                candidateHash.fill(0)
            }
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
            expectedHash.fill(0)
        }
    }

    private fun ByteArray.toHexString(): String {
        val hexDigits = "0123456789abcdef"
        val result = CharArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            result[i * 2] = hexDigits[v ushr 4]
            result[i * 2 + 1] = hexDigits[v and 0x0F]
        }
        return String(result)
    }

    private fun String.hexToByteArray(): ByteArray? {
        if (length % 2 != 0) return null
        val out = ByteArray(length / 2)
        var i = 0
        while (i < length) {
            val hi = Character.digit(this[i], 16)
            val lo = Character.digit(this[i + 1], 16)
            if (hi == -1 || lo == -1) return null
            out[i / 2] = ((hi shl 4) + lo).toByte()
            i += 2
        }
        return out
    }
}
