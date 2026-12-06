package com.kestriel.vault

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Kestriel seal format (v1):
 * MAGIC(4) "KST1" + repeating frames: [u32 length][12-byte IV][ciphertext+tag]
 * First frame plaintext is JSON header: {"v":1,"mime":"...","name":"..."}
 *
 * v1 uses platform JCE AES-GCM. Optional Rust/JNI can replace this later without
 * changing the on-disk magic if frame layout stays identical.
 */
object VaultCrypto {
    val MAGIC = byteArrayOf(0x4B, 0x53, 0x54, 0x31) // KST1
    private const val ITERATIONS = 200_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val IV_LEN = 12
    private const val SALT_LEN = 16

    data class WrappedKey(
        val salt: ByteArray,
        val iv: ByteArray,
        val ciphertext: ByteArray,
    )

    fun deriveKek(password: CharArray, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        val skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = skf.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    fun newDataKey(): SecretKey {
        val raw = ByteArray(32)
        SecureRandom().nextBytes(raw)
        return SecretKeySpec(raw, "AES")
    }

    fun wrapDataKey(kek: SecretKey, dataKey: SecretKey): WrappedKey {
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, kek, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(dataKey.encoded)
        return WrappedKey(salt = ByteArray(0), iv = iv, ciphertext = ciphertext)
    }

    fun unwrapDataKey(kek: SecretKey, iv: ByteArray, ciphertext: ByteArray): SecretKey {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, kek, GCMParameterSpec(GCM_TAG_BITS, iv))
        val raw = cipher.doFinal(ciphertext)
        return SecretKeySpec(raw, "AES")
    }

    fun encryptFrame(key: SecretKey, plain: ByteArray): ByteArray {
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val body = cipher.doFinal(plain)
        val len = iv.size + body.size
        return ByteBuffer.allocate(4 + len)
            .order(ByteOrder.BIG_ENDIAN)
            .putInt(len)
            .put(iv)
            .put(body)
            .array()
    }

    fun decryptFrame(key: SecretKey, frame: ByteArray): ByteArray {
        require(frame.size >= 4 + IV_LEN + 16) { "Frame too short" }
        val buf = ByteBuffer.wrap(frame).order(ByteOrder.BIG_ENDIAN)
        val len = buf.int
        require(len == frame.size - 4) { "Frame length mismatch" }
        val iv = ByteArray(IV_LEN)
        buf.get(iv)
        val body = ByteArray(buf.remaining())
        buf.get(body)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(body)
    }

    fun seal(key: SecretKey, headerJson: ByteArray, media: ByteArray): ByteArray {
        val headerFrame = encryptFrame(key, headerJson)
        val mediaFrame = encryptFrame(key, media)
        return MAGIC + headerFrame + mediaFrame
    }

    fun openSeal(key: SecretKey, bytes: ByteArray): Pair<ByteArray, ByteArray> {
        require(bytes.size >= 4 && bytes.copyOfRange(0, 4).contentEquals(MAGIC)) {
            "Not a Kestriel seal"
        }
        var offset = 4
        fun nextFrame(): ByteArray {
            require(offset + 4 <= bytes.size) { "Truncated seal" }
            val len = ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.BIG_ENDIAN).int
            offset += 4
            require(len > 0 && offset + len <= bytes.size) { "Truncated seal frame" }
            val frame = bytes.copyOfRange(offset - 4, offset + len)
            offset += len
            return frame
        }
        val headerPlain = decryptFrame(key, nextFrame())
        require(offset < bytes.size) { "Seal has no media" }
        val mediaPlain = decryptFrame(key, nextFrame())
        return headerPlain to mediaPlain
    }

    fun newSalt(): ByteArray = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
}
