package com.themuhammad.dinlipi.data

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Port of `Ge` in src/dinlipi/engine.js: PBKDF2-SHA256 (600 000 rounds, 16-byte salt) and
 * AES-256-GCM with a 12-byte IV, a 128-bit tag appended to the cipher text and the
 * additional data "dinlipi:" + label. Labels used by the web app: "index", "photo:<id>",
 * "backup" and "notebook:<salt>".
 */
object Crypto {
    const val ITERATIONS = 600_000
    const val ALGORITHM = "PBKDF2-SHA256/AES-256-GCM"
    private val random = SecureRandom()

    fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    fun decode(text: String): ByteArray = Base64.getDecoder().decode(text.filterNot { it == ' ' || it == '\n' || it == '\r' || it == '\t' })

    private fun bytes(count: Int) = ByteArray(count).also { random.nextBytes(it) }

    fun policy(extra: Boolean = false): JsonObject = buildJsonObject {
        put("salt", encode(bytes(16)))
        put("iterations", ITERATIONS)
        put("extra", extra)
        put("algorithm", ALGORITHM)
    }

    fun derive(secret: String, policy: JsonObject): SecretKey {
        val salt = try { decode(policy["salt"].str ?: "") } catch (_: IllegalArgumentException) { ByteArray(0) }
        if (policy["iterations"].num != ITERATIONS.toDouble() || salt.size != 16) throw GeneralSecurityException("Crypto")
        // WebCrypto receives the UTF-8 bytes of the NFC-normalised secret.
        val password = Normalizer.normalize(secret, Normalizer.Form.NFC).toByteArray(Charsets.UTF_8)
        if (password.isEmpty()) throw GeneralSecurityException("Crypto")
        return SecretKeySpec(pbkdf2(password, salt), "AES")
    }

    // One 32-byte block of PBKDF2-HMAC-SHA256, written out so that the password bytes are
    // exactly the ones the browser used, whatever the platform provider does with char[].
    private fun pbkdf2(password: ByteArray, salt: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        mac.update(salt)
        mac.update(byteArrayOf(0, 0, 0, 1))
        var u = mac.doFinal()
        val out = u.clone()
        repeat(ITERATIONS - 1) {
            u = mac.doFinal(u)
            for (i in out.indices) out[i] = (out[i].toInt() xor u[i].toInt()).toByte()
        }
        return out
    }

    private fun cipher(mode: Int, key: SecretKey, iv: ByteArray, label: String): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key, GCMParameterSpec(128, iv))
            updateAAD(("dinlipi:$label").toByteArray(Charsets.UTF_8))
        }

    /** Returns `{iv, cipher}` exactly as the web app stores it. */
    fun seal(key: SecretKey, text: String, label: String): JsonObject {
        val iv = bytes(12)
        val sealed = cipher(Cipher.ENCRYPT_MODE, key, iv, label).doFinal(text.toByteArray(Charsets.UTF_8))
        return buildJsonObject {
            put("iv", encode(iv))
            put("cipher", encode(sealed))
        }
    }

    fun unseal(key: SecretKey, box: JsonObject, label: String): String {
        val iv = decode(box["iv"].str ?: throw GeneralSecurityException("Crypto"))
        val data = decode(box["cipher"].str ?: throw GeneralSecurityException("Crypto"))
        return String(cipher(Cipher.DECRYPT_MODE, key, iv, label).doFinal(data), Charsets.UTF_8)
    }
}
