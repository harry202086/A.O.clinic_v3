package com.aoclinic.app.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {

    fun generateSalt(): ByteArray {
        val salt = ByteArray(PinPolicy.SALT_LENGTH_BYTES)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun hashPin(pinCharArray: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(
            pinCharArray,
            salt,
            PinPolicy.HASH_ITERATIONS,
            PinPolicy.HASH_OUTPUT_BITS
        )
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return hash
    }

    fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        return MessageDigest.isEqual(a, b)
    }
}
