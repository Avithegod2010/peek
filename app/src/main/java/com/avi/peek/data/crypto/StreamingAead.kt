package com.avi.peek.data.crypto

import java.io.EOFException
import java.io.FilterInputStream
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Authenticated streaming encryption with AES-256-GCM.
 *
 * AES-GCM authenticates one message, so a file that is too large to hold in
 * memory is split into chunks. Each chunk is its own GCM message with
 * - a 64-bit nonce prefix chosen randomly for the file,
 * - a 32-bit chunk counter as the rest of the nonce,
 * - the counter and a final-chunk flag as associated data.
 *
 * This is the STREAM construction (Hoang–Reyhanitabar–Rogaway–Vizár) that
 * Tink's streaming AEAD and age use; it is not a new primitive. Consequences:
 * every chunk is authenticated on its own, truncation is detected because the
 * final chunk never arrives, and reordering or swapping chunks fails the tag
 * because the counter is authenticated. Memory stays bounded by [CHUNK_BYTES].
 *
 * The JCA `CipherInputStream` is deliberately not used: on several Android
 * versions it swallows `AEADBadTagException` and reports a clean end of file,
 * which would turn a damaged backup into a silently truncated one.
 */
object StreamingAead {
    const val CHUNK_BYTES = 64 * 1024
    private const val TAG_BYTES = 16
    private const val NONCE_PREFIX_BYTES = 8
    private const val COUNTER_BYTES = 4
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128
    private const val MAX_CHUNK_CIPHERTEXT = CHUNK_BYTES + TAG_BYTES
    private const val MAX_CHUNKS = Int.MAX_VALUE.toLong()

    fun encryptingStream(
        output: OutputStream,
        key: ByteArray,
        noncePrefix: ByteArray,
    ): OutputStream {
        require(noncePrefix.size == NONCE_PREFIX_BYTES) { "Bad nonce prefix" }
        return ChunkedEncryptingStream(output, secret(key), noncePrefix.copyOf())
    }

    fun decryptingStream(
        input: InputStream,
        key: ByteArray,
        noncePrefix: ByteArray,
    ): InputStream {
        require(noncePrefix.size == NONCE_PREFIX_BYTES) { "Bad nonce prefix" }
        return ChunkedDecryptingStream(input, secret(key), noncePrefix.copyOf())
    }

    fun newNoncePrefix(random: java.security.SecureRandom = java.security.SecureRandom()): ByteArray =
        ByteArray(NONCE_PREFIX_BYTES).also { random.nextBytes(it) }

    fun noncePrefixBytes(): Int = NONCE_PREFIX_BYTES

    private fun secret(key: ByteArray): SecretKeySpec {
        require(key.size == 32) { "AES-256 needs a 32-byte key" }
        return SecretKeySpec(key, "AES")
    }

    private fun nonce(prefix: ByteArray, counter: Int): ByteArray {
        val nonce = ByteArray(12)
        System.arraycopy(prefix, 0, nonce, 0, NONCE_PREFIX_BYTES)
        nonce[8] = (counter ushr 24).toByte()
        nonce[9] = (counter ushr 16).toByte()
        nonce[10] = (counter ushr 8).toByte()
        nonce[11] = counter.toByte()
        return nonce
    }

    private fun associatedData(counter: Int, final: Boolean): ByteArray = byteArrayOf(
        'P'.code.toByte(),
        'K'.code.toByte(),
        (counter ushr 24).toByte(),
        (counter ushr 16).toByte(),
        (counter ushr 8).toByte(),
        counter.toByte(),
        if (final) 1 else 0,
    )

    private class ChunkedEncryptingStream(
        output: OutputStream,
        private val key: SecretKeySpec,
        private val prefix: ByteArray,
    ) : FilterOutputStream(output) {
        private val buffer = ByteArray(CHUNK_BYTES)
        private var used = 0
        private var counter = 0
        private var finished = false

        override fun write(b: Int) {
            ensureOpen()
            if (used == CHUNK_BYTES) emit(final = false)
            buffer[used++] = b.toByte()
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            ensureOpen()
            var index = off
            var remaining = len
            while (remaining > 0) {
                if (used == CHUNK_BYTES) emit(final = false)
                val take = minOf(remaining, CHUNK_BYTES - used)
                System.arraycopy(b, index, buffer, used, take)
                used += take
                index += take
                remaining -= take
            }
        }

        override fun flush() {
            ensureOpen()
            out.flush()
        }

        override fun close() {
            if (finished) return
            finished = true
            try {
                emit(final = true)
                out.flush()
            } finally {
                java.util.Arrays.fill(buffer, 0)
                out.close()
            }
        }

        private fun emit(final: Boolean) {
            if (counter == Int.MAX_VALUE) throw IOException("Backup stream is too long")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.ENCRYPT_MODE,
                key,
                GCMParameterSpec(TAG_BITS, nonce(prefix, counter)),
            )
            cipher.updateAAD(associatedData(counter, final))
            val ciphertext = cipher.doFinal(buffer, 0, used)
            check(ciphertext.size <= MAX_CHUNK_CIPHERTEXT) { "Chunk grew unexpectedly" }
            writeInt(out, ciphertext.size)
            out.write(if (final) 1 else 0)
            out.write(ciphertext)
            counter++
            used = 0
        }

        private fun ensureOpen() {
            check(!finished) { "Stream is closed" }
        }
    }

    private class ChunkedDecryptingStream(
        input: InputStream,
        private val key: SecretKeySpec,
        private val prefix: ByteArray,
    ) : FilterInputStream(input) {
        private val plain = ByteArray(CHUNK_BYTES)
        private var plainStart = 0
        private var plainEnd = 0
        private var counter = 0
        private var done = false

        override fun read(): Int {
            if (!fill()) return -1
            return plain[plainStart++].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (!fill()) return -1
            val take = minOf(len, plainEnd - plainStart)
            System.arraycopy(plain, plainStart, b, off, take)
            plainStart += take
            return take
        }

        override fun available(): Int = plainEnd - plainStart

        override fun close() {
            java.util.Arrays.fill(plain, 0)
            `in`.close()
        }

        private fun fill(): Boolean {
            while (plainStart >= plainEnd) {
                if (done) return false
                val length = readInt(`in`) ?: throw EOFException("The encrypted stream ended mid-chunk")
                if (length < TAG_BYTES || length > MAX_CHUNK_CIPHERTEXT) {
                    throw IOException("Damaged encrypted stream")
                }
                val flag = `in`.read()
                if (flag != 0 && flag != 1) throw IOException("Damaged encrypted stream")
                val final = flag == 1
                val ciphertext = ByteArray(length)
                readFully(`in`, ciphertext)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    GCMParameterSpec(TAG_BITS, nonce(prefix, counter)),
                )
                cipher.updateAAD(associatedData(counter, final))
                val cleartext = try {
                    cipher.doFinal(ciphertext)
                } catch (e: GeneralSecurityException) {
                    throw IOException("The encrypted stream failed its integrity check", e)
                }
                java.util.Arrays.fill(ciphertext, 0)
                plainStart = 0
                plainEnd = cleartext.size
                System.arraycopy(cleartext, 0, plain, 0, cleartext.size)
                java.util.Arrays.fill(cleartext, 0)
                counter++
                if (final) {
                    done = true
                    // Anything after the final chunk is not part of this container.
                    if (`in`.read() != -1) throw IOException("Trailing data after the encrypted stream")
                }
            }
            return true
        }
    }

    private fun writeInt(out: OutputStream, value: Int) {
        out.write((value ushr 24) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private fun readInt(input: InputStream): Int? {
        val b0 = input.read()
        if (b0 < 0) return null
        val b1 = input.read()
        val b2 = input.read()
        val b3 = input.read()
        if (b1 < 0 || b2 < 0 || b3 < 0) throw EOFException("The encrypted stream ended mid-length")
        return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
    }

    private fun readFully(input: InputStream, target: ByteArray) {
        var read = 0
        while (read < target.size) {
            val step = input.read(target, read, target.size - read)
            if (step <= 0) throw EOFException("The encrypted stream ended mid-chunk")
            read += step
        }
    }
}
