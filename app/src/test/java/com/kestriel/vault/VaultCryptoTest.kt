package com.kestriel.vault

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class VaultCryptoTest {
    @Test
    fun sealRoundTripAndRejectsTamper() {
        val salt = VaultCrypto.newSalt()
        val kek = VaultCrypto.deriveKek("correct horse".toCharArray(), salt)
        val data = VaultCrypto.newDataKey()
        val header = """{"v":1,"name":"t.mp4","mime":"video/mp4"}""".toByteArray()
        val media = byteArrayOf(1, 2, 3, 4, 5, 9)
        val sealed = VaultCrypto.seal(data, header, media)
        val (h, m) = VaultCrypto.openSeal(data, sealed)
        assertThat(h.toString(Charsets.UTF_8)).contains("t.mp4")
        assertThat(m).isEqualTo(media)

        val tampered = sealed.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        try {
            VaultCrypto.openSeal(data, tampered)
            throw AssertionError("expected failure")
        } catch (_: Exception) {
            // expected
        }

        val wrongKek = VaultCrypto.deriveKek("wrong".toCharArray(), salt)
        val wrapped = VaultCrypto.wrapDataKey(kek, data)
        try {
            VaultCrypto.unwrapDataKey(wrongKek, wrapped.iv, wrapped.ciphertext)
            throw AssertionError("expected unwrap failure")
        } catch (_: Exception) {
            // expected
        }
    }
}
