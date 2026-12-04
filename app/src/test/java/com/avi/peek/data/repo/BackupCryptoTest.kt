package com.avi.peek.data.repo

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Failure paths of [BackupCrypto]: every malformed or unauthenticated payload
 * must be rejected, and the rejection must not echo the plaintext or the
 * passphrase back into the message (that text is shown in the UI and lands in
 * logcat/crash reports).
 */
class BackupCryptoTest {

    private val passphrase = "correct horse battery staple".toCharArray()
    private val plaintext = "PEEK-BACKUP-MARKER: private saved posts".toByteArray()
    private val marker = "PEEK-BACKUP-MARKER"

    // magic(5) + salt(16) + iterations(4) + nonce prefix(8)
    private val headerBytes = 33

    private fun rejectsWithoutLeaking(block: () -> Unit) {
        val failure = assertThrows(Throwable::class.java) { block() }
        assertNotNull(failure)
        val message = buildString {
            append(failure.message.orEmpty())
            append(' ')
            append(failure.cause?.message.orEmpty())
        }
        assertFalse("exception message leaked the plaintext: $message", message.contains(marker))
        assertFalse(
            "exception message leaked the passphrase: $message",
            message.contains("correct horse"),
        )
    }

    @Test
    fun roundTripUsesTheVersionTwoHeader() {
        val encrypted = BackupCrypto.encrypt(plaintext, passphrase)
        assertTrue(encrypted.copyOfRange(0, 5).contentEquals("PEEK2".toByteArray()))
        assertTrue(plaintext.contentEquals(BackupCrypto.decrypt(encrypted, passphrase)))
    }

    @Test
    fun wrongPassphraseFailsClosedWithoutLeakingAnything() {
        val encrypted = BackupCrypto.encrypt(plaintext, passphrase)
        rejectsWithoutLeaking { BackupCrypto.decrypt(encrypted, "not the passphrase".toCharArray()) }
    }

    @Test
    fun truncatedPayloadIsRejected() {
        val encrypted = BackupCrypto.encrypt(plaintext, passphrase)
        rejectsWithoutLeaking { BackupCrypto.decrypt(encrypted.copyOfRange(0, 20), passphrase) }
        rejectsWithoutLeaking { BackupCrypto.decrypt(encrypted.copyOfRange(0, headerBytes), passphrase) }
        rejectsWithoutLeaking { BackupCrypto.decrypt(encrypted.copyOf(encrypted.size - 1), passphrase) }
        rejectsWithoutLeaking { BackupCrypto.decrypt(ByteArray(0), passphrase) }
    }

    @Test
    fun bitFlipInsideTheCiphertextBodyFailsAuthentication() {
        val encrypted = BackupCrypto.encrypt(plaintext, passphrase)
        for (offset in listOf(headerBytes, headerBytes + 6, encrypted.lastIndex)) {
            val tampered = encrypted.copyOf()
            tampered[offset] = (tampered[offset].toInt() xor 0x10).toByte()
            rejectsWithoutLeaking { BackupCrypto.decrypt(tampered, passphrase) }
        }
        assertTrue(plaintext.contentEquals(BackupCrypto.decrypt(encrypted, passphrase)))
    }

    @Test
    fun corruptSaltOrNonceFailsClosed() {
        val encrypted = BackupCrypto.encrypt(plaintext, passphrase)
        // Salt lives at 5..21: a different salt derives a different key.
        val saltTampered = encrypted.copyOf()
        saltTampered[7] = (saltTampered[7].toInt() xor 0x01).toByte()
        rejectsWithoutLeaking { BackupCrypto.decrypt(saltTampered, passphrase) }
        // Nonce prefix lives at 25..33: a different prefix breaks every tag.
        val nonceTampered = encrypted.copyOf()
        nonceTampered[28] = (nonceTampered[28].toInt() xor 0x01).toByte()
        rejectsWithoutLeaking { BackupCrypto.decrypt(nonceTampered, passphrase) }
    }

    @Test
    fun anUnsupportedWorkFactorIsRejectedBeforeAnyDerivation() {
        val encrypted = BackupCrypto.encrypt(plaintext, passphrase)
        val tooLow = encrypted.copyOf()
        tooLow[21] = 0
        tooLow[22] = 0
        tooLow[23] = 0
        tooLow[24] = 1
        rejectsWithoutLeaking { BackupCrypto.decrypt(tooLow, passphrase) }

        val tooHigh = encrypted.copyOf()
        tooHigh[21] = 0x7F
        tooHigh[22] = 0x7F
        tooHigh[23] = 0x7F
        tooHigh[24] = 0x7F
        rejectsWithoutLeaking { BackupCrypto.decrypt(tooHigh, passphrase) }
    }

    @Test
    fun maxPlainBytesIsEnforced() {
        val encrypted = BackupCrypto.encrypt(ByteArray(100_000) { it.toByte() }, passphrase)
        assertThrows(IOException::class.java) {
            BackupCrypto.decryptingStream(
                ByteArrayInputStream(encrypted),
                passphrase,
                1_000,
            ).use { it.readBytes() }
        }
    }

    @Test
    fun emptyInputsAreRejected() {
        rejectsWithoutLeaking { BackupCrypto.encrypt(plaintext, CharArray(0)) }
        val encrypted = BackupCrypto.encrypt(plaintext, passphrase)
        rejectsWithoutLeaking { BackupCrypto.decrypt(encrypted, CharArray(0)) }
        rejectsWithoutLeaking { BackupCrypto.decrypt("not an encrypted backup".toByteArray(), passphrase) }
    }

    @Test
    fun isEncryptedRecognisesBothFormats() {
        assertFalse(BackupCrypto.isEncrypted("PEEK".toByteArray()))
        assertFalse(BackupCrypto.isEncrypted("PEEK1".toByteArray()))
        assertFalse(BackupCrypto.isEncrypted("XEEK2payload".toByteArray()))
        assertFalse(BackupCrypto.isEncrypted(ByteArray(0)))
        assertTrue(BackupCrypto.isEncrypted(BackupCrypto.encrypt(ByteArray(0), passphrase)))
        assertTrue(BackupCrypto.isEncrypted(legacyEncrypt(plaintext, passphrase)))
    }

    @Test
    fun identicalPlaintextNeverProducesIdenticalFiles() {
        val first = BackupCrypto.encrypt(plaintext, passphrase)
        val second = BackupCrypto.encrypt(plaintext, passphrase)
        assertFalse(
            "salt/nonce reuse: the two files share a header",
            first.copyOfRange(5, headerBytes).contentEquals(second.copyOfRange(5, headerBytes)),
        )
        assertTrue(plaintext.contentEquals(BackupCrypto.decrypt(first, passphrase)))
        assertTrue(plaintext.contentEquals(BackupCrypto.decrypt(second, passphrase)))
    }

    @Test
    fun versionOneBackupsStillOpen() {
        val encrypted = legacyEncrypt(plaintext, passphrase)
        assertTrue(plaintext.contentEquals(BackupCrypto.decrypt(encrypted, passphrase)))
    }

    @Test
    fun versionOneTruncationAndWrongPassphraseAreRejected() {
        val encrypted = legacyEncrypt(plaintext, passphrase)
        rejectsWithoutLeaking { BackupCrypto.decrypt(encrypted.copyOf(encrypted.size - 1), passphrase) }
        rejectsWithoutLeaking { BackupCrypto.decrypt(encrypted, "wrong".toCharArray()) }
    }

    @Test
    fun legacyReaderDoesNotSwallowABadTag() {
        val encrypted = legacyEncrypt(plaintext, passphrase)
        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0x01).toByte()
        // Reading the whole stream is what triggers doFinal/tag verification.
        rejectsWithoutLeaking {
            BackupCrypto.decryptingStream(ByteArrayInputStream(tampered), passphrase)
                .use { it.readBytes() }
        }
    }

    /** Writes the PEEK1 layout the v1.6.0 app produced. */
    private fun legacyEncrypt(plain: ByteArray, pass: CharArray): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val spec = PBEKeySpec(pass, salt, 120_000, 256)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        val body = cipher.doFinal(plain)
        val out = ByteArrayOutputStream()
        out.write("PEEK1".toByteArray())
        out.write(salt)
        out.write(iv)
        out.write(body)
        return out.toByteArray()
    }
}
