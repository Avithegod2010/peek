package com.avi.peek.data.repo

import com.avi.peek.data.crypto.StreamingAead
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Passphrase-encrypted Peek backups.
 *
 * v2 layout ("PEEK2"), all integers big-endian:
 *
 *     magic(5) | salt(16) | iterations(4) | noncePrefix(8) | chunks
 *
 * PBKDF2-HMAC-SHA256 derives a 256-bit key from the passphrase and salt; the
 * payload is encrypted with AES-256-GCM in authenticated 64 KiB chunks
 * (see [StreamingAead]). The iteration count travels in the header so a future
 * release can raise it without breaking existing files.
 *
 * v1 files ("PEEK1" — magic, salt, IV, one GCM message, fixed 120k iterations)
 * are still readable. They are never written again.
 *
 * The passphrase never leaves the device and is not stored.
 */
object BackupCrypto {
    private val MAGIC_V1 = "PEEK1".toByteArray(Charsets.US_ASCII)
    private val MAGIC_V2 = "PEEK2".toByteArray(Charsets.US_ASCII)
    private const val MAGIC_BYTES = 5
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256

    /** OWASP's 2023 floor for PBKDF2-HMAC-SHA256. */
    const val DEFAULT_ITERATIONS = 600_000

    /** v1 files were written with this count and cannot declare a different one. */
    private const val LEGACY_ITERATIONS = 120_000

    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun isEncrypted(data: ByteArray): Boolean =
        data.size > MAGIC_BYTES &&
            (data.copyOfRange(0, MAGIC_BYTES).contentEquals(MAGIC_V1) ||
                data.copyOfRange(0, MAGIC_BYTES).contentEquals(MAGIC_V2))

    fun encrypt(
        plain: ByteArray,
        passphrase: CharArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        encryptingStream(out, passphrase, iterations).use { it.write(plain) }
        return out.toByteArray()
    }

    fun decrypt(
        data: ByteArray,
        passphrase: CharArray,
        maxPlainBytes: Long = Long.MAX_VALUE,
    ): ByteArray =
        decryptingStream(ByteArrayInputStream(data), passphrase, maxPlainBytes)
            .use { it.readBytes() }

    /**
     * Writes the PEEK2 header and returns a stream that encrypts everything
     * written to it. The caller owns both streams; closing the returned stream
     * writes the final authenticated chunk and closes the destination.
     */
    fun encryptingStream(
        destination: OutputStream,
        passphrase: CharArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): OutputStream {
        require(passphrase.isNotEmpty()) { "A backup passphrase is required" }
        require(iterations == DEFAULT_ITERATIONS) {
            "Unsupported backup work factor"
        }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val prefix = StreamingAead.newNoncePrefix(random)
        val key = derive(passphrase, salt, iterations)
        try {
            destination.write(MAGIC_V2)
            destination.write(salt)
            writeInt(destination, iterations)
            destination.write(prefix)
            return StreamingAead.encryptingStream(destination, key, prefix)
        } finally {
            key.fill(0)
        }
    }

    /**
     * Returns a stream that decrypts a PEEK1 or PEEK2 file. [maxPlainBytes]
     * bounds how much a hostile input can make the caller allocate or write.
     */
    fun decryptingStream(
        source: InputStream,
        passphrase: CharArray,
        maxPlainBytes: Long = Long.MAX_VALUE,
    ): InputStream {
        require(passphrase.isNotEmpty()) { "Enter the backup passphrase" }
        val magic = ByteArray(MAGIC_BYTES)
        var read = 0
        while (read < MAGIC_BYTES) {
            val step = source.read(magic, read, MAGIC_BYTES - read)
            if (step <= 0) throw IllegalArgumentException("That file is too short to be a Peek backup")
            read += step
        }
        return when {
            magic.contentEquals(MAGIC_V1) -> legacyStream(source, passphrase, maxPlainBytes)
            magic.contentEquals(MAGIC_V2) -> {
                val salt = readExactly(source, SALT_BYTES)
                val iterations = readInt(source)
                // Pinning the work factor keeps a hostile file from choosing a
                // weak KDF or spending ten times the expected CPU before the
                // first authentication check. A future increase needs a new
                // container version, which is cheap because v3 is new.
                require(iterations == DEFAULT_ITERATIONS) {
                    "That backup asks for an unsupported work factor"
                }
                val prefix = readExactly(source, StreamingAead.noncePrefixBytes())
                val key = derive(passphrase, salt, iterations)
                val decrypted = try {
                    StreamingAead.decryptingStream(source, key, prefix)
                } finally {
                    key.fill(0)
                }
                BoundedInputStream(decrypted, maxPlainBytes)
            }
            else -> throw IllegalArgumentException("That file is not an encrypted Peek backup")
        }
    }

    private fun legacyStream(
        source: InputStream,
        passphrase: CharArray,
        maxPlainBytes: Long,
    ): InputStream {
        val salt = readExactly(source, SALT_BYTES)
        val iv = readExactly(source, IV_BYTES)
        val key = derive(passphrase, salt, LEGACY_ITERATIONS)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        try {
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_BITS, iv),
            )
        } finally {
            key.fill(0)
        }
        return BoundedInputStream(LegacyGcmInputStream(source, cipher), maxPlainBytes)
    }

    private fun derive(passphrase: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun writeInt(out: OutputStream, value: Int) {
        out.write((value ushr 24) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private fun readInt(input: InputStream): Int {
        val bytes = readExactly(input, 4)
        return ((bytes[0].toInt() and 0xFF) shl 24) or
            ((bytes[1].toInt() and 0xFF) shl 16) or
            ((bytes[2].toInt() and 0xFF) shl 8) or
            (bytes[3].toInt() and 0xFF)
    }

    private fun readExactly(input: InputStream, size: Int): ByteArray {
        val bytes = ByteArray(size)
        var read = 0
        while (read < size) {
            val step = input.read(bytes, read, size - read)
            if (step <= 0) throw IllegalArgumentException("That backup file is truncated")
            read += step
        }
        return bytes
    }

    /**
     * Decrypts the legacy single-message GCM payload without
     * `CipherInputStream`, whose AEAD handling silently reports a clean EOF on
     * a bad tag on several Android versions. The tag is checked when the input
     * ends, and that failure is surfaced as [IOException].
     */
    private class LegacyGcmInputStream(
        input: InputStream,
        private val cipher: Cipher,
    ) : FilterInputStream(input) {
        private var buffer = ByteArray(0)
        private var start = 0
        private var ended = false

        override fun read(): Int {
            if (!fill()) return -1
            return buffer[start++].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (!fill()) return -1
            val take = minOf(len, buffer.size - start)
            System.arraycopy(buffer, start, b, off, take)
            start += take
            return take
        }

        override fun available(): Int = buffer.size - start

        private fun fill(): Boolean {
            while (start >= buffer.size) {
                if (ended) return false
                val chunk = ByteArray(16 * 1024)
                val read = `in`.read(chunk)
                buffer = try {
                    if (read < 0) {
                        ended = true
                        cipher.doFinal() ?: ByteArray(0)
                    } else {
                        cipher.update(chunk, 0, read) ?: ByteArray(0)
                    }
                } catch (e: GeneralSecurityException) {
                    throw IOException("The backup failed its integrity check", e)
                }
                start = 0
            }
            return true
        }
    }

    private class BoundedInputStream(
        input: InputStream,
        private val limit: Long,
    ) : FilterInputStream(input) {
        private var read = 0L

        override fun read(): Int {
            val value = super.read()
            if (value >= 0) count(1)
            return value
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val value = super.read(b, off, len)
            if (value > 0) count(value.toLong())
            return value
        }

        private fun count(bytes: Long) {
            read += bytes
            if (read > limit) throw IOException("This backup is larger than Peek will restore")
        }
    }
}
