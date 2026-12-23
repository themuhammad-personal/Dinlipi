package com.themuhammad.dinlipi.data

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Base64
import javax.crypto.Cipher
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

    /**
     * One 32-byte block of PBKDF2-HMAC-SHA256. The two padded key blocks are compressed once and
     * every round then costs two compressions, all in compiled Kotlin: a javax.crypto.Mac would
     * cross into native code 600 000 times and take several seconds on a phone.
     */
    private fun pbkdf2(password: ByteArray, salt: ByteArray): ByteArray {
        val key = (if (password.size > 64) java.security.MessageDigest.getInstance("SHA-256").digest(password) else password).copyOf(64)
        val w = IntArray(64)
        fun pad(value: Int): IntArray { for (i in 0..15) w[i] = int(key, i * 4) xor value; return IV.copyOf().also { compress(it, w) } }
        val inner = pad(0x36363636)
        val outer = pad(0x5c5c5c5c)
        val u = IntArray(8)
        /** HMAC of the [words] first ints of w. */
        fun round(words: Int) {
            w[words] = 0x80000000.toInt()
            for (i in words + 1..14) w[i] = 0
            w[15] = (64 + words * 4) * 8
            inner.copyInto(u)
            compress(u, w)
            u.copyInto(w)
            w[8] = 0x80000000.toInt()
            for (i in 9..14) w[i] = 0
            w[15] = 96 * 8
            outer.copyInto(u)
            compress(u, w)
        }
        for (i in 0..3) w[i] = int(salt, i * 4)
        w[4] = 1
        round(5)
        val out = u.copyOf()
        for (n in 2..ITERATIONS) {
            u.copyInto(w)
            round(8)
            for (i in 0..7) out[i] = out[i] xor u[i]
        }
        return ByteArray(32) { (out[it / 4] ushr (24 - it % 4 * 8)).toByte() }
    }

    private fun int(b: ByteArray, at: Int) = (b[at].toInt() and 255 shl 24) or (b[at + 1].toInt() and 255 shl 16) or (b[at + 2].toInt() and 255 shl 8) or (b[at + 3].toInt() and 255)

    private val IV = intArrayOf(0x6a09e667, 0xbb67ae85.toInt(), 0x3c6ef372, 0xa54ff53a.toInt(), 0x510e527f, 0x9b05688c.toInt(), 0x1f83d9ab, 0x5be0cd19)
    private val K = longArrayOf(
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5, 0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
        0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da, 0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85, 0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3, 0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
    ).let { long -> IntArray(64) { long[it].toInt() } }

    /** SHA-256 compression of the first 16 words of [w] into [s]. */
    private fun compress(s: IntArray, w: IntArray) {
        val k = K
        for (i in 16..63) {
            val x = w[i - 15]
            val y = w[i - 2]
            w[i] = w[i - 16] + (Integer.rotateRight(x, 7) xor Integer.rotateRight(x, 18) xor (x ushr 3)) + w[i - 7] + (Integer.rotateRight(y, 17) xor Integer.rotateRight(y, 19) xor (y ushr 10))
        }
        var a = s[0]; var b = s[1]; var c = s[2]; var d = s[3]; var e = s[4]; var f = s[5]; var g = s[6]; var h = s[7]
        for (i in 0..63) {
            val one = h + (Integer.rotateRight(e, 6) xor Integer.rotateRight(e, 11) xor Integer.rotateRight(e, 25)) + ((e and f) xor (e.inv() and g)) + k[i] + w[i]
            val two = (Integer.rotateRight(a, 2) xor Integer.rotateRight(a, 13) xor Integer.rotateRight(a, 22)) + ((a and b) xor (a and c) xor (b and c))
            h = g; g = f; f = e; e = d + one; d = c; c = b; b = a; a = one + two
        }
        s[0] += a; s[1] += b; s[2] += c; s[3] += d; s[4] += e; s[5] += f; s[6] += g; s[7] += h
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
