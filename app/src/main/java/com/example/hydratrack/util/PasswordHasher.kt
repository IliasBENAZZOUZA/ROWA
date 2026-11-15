package com.example.hydratrack.util

import android.os.Build
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {

    private const val HASH_LENGTH = 256
    private const val SALT_LENGTH = 16

    private const val SHA256_ITERATIONS = 600_000
    private const val SHA1_ITERATIONS = 1_400_000

    private const val SHA256_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SHA1_ALGORITHM = "PBKDF2WithHmacSHA1"

    fun hash(password: String): String {

        val algorithm: String
        val iterations: Int

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            algorithm = SHA256_ALGORITHM
            iterations = SHA256_ITERATIONS
        } else {
            algorithm = SHA1_ALGORITHM
            iterations = SHA1_ITERATIONS
        }

        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)

        val hash = generateHash(
            password,
            salt,
            iterations,
            algorithm
        )

        val encodedSalt = Base64.encodeToString(
            salt,
            Base64.NO_WRAP
        )

        val encodedHash = Base64.encodeToString(
            hash,
            Base64.NO_WRAP
        )

        return listOf(
            algorithm,
            iterations.toString(),
            encodedSalt,
            encodedHash
        ).joinToString("$")
    }

    fun verify(password: String, storedHash: String): Boolean {

        return try {
            val parts = storedHash.split("$")

            if (parts.size != 4) return false

            val algorithm = parts[0]
            val iterations = parts[1].toInt()

            if (algorithm != SHA256_ALGORITHM &&
                algorithm != SHA1_ALGORITHM
            ) return false

            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[3], Base64.NO_WRAP)

            val actualHash = generateHash(
                password,
                salt,
                iterations,
                algorithm
            )

            java.security.MessageDigest.isEqual(
                expectedHash,
                actualHash
            )

        } catch (e: Exception) {
            false
        }
    }

    private fun generateHash(
        password: String,
        salt: ByteArray,
        iterations: Int,
        algorithm: String
    ): ByteArray {

        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            iterations,
            HASH_LENGTH
        )

        return try {
            SecretKeyFactory.getInstance(algorithm)
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }
}

