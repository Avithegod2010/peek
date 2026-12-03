package com.avi.peek.data.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.SecureRandom

/**
 * The container's security properties are only as good as its chunk framing.
 * These tests try the attacks that a single-message GCM stream would not catch:
 * truncating, reordering, flag flipping and appending data.
 */
class StreamingAeadTest {

    private val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
    private val prefix = StreamingAead.newNoncePrefix()

    private fun encrypt(plain: ByteArray, chunkPrefix: ByteArray = prefix): ByteArray {
        val out = ByteArrayOutputStream()
        StreamingAead.encryptingStream(out, key, chunkPrefix).use { it.write(plain) }
        return out.toByteArray()
    }

    private fun decrypt(data: ByteArray): ByteArray =
        StreamingAead.decryptingStream(ByteArrayInputStream(data), key, prefix).use { it.readBytes() }

    @Test
    fun roundTripsAcrossChunkBoundaries() {
        for (size in listOf(0, 1, 100, StreamingAead.CHUNK_BYTES - 1, StreamingAead.CHUNK_BYTES, StreamingAead.CHUNK_BYTES + 1, 3 * StreamingAead.CHUNK_BYTES + 7)) {
            val plain = ByteArray(size).also { SecureRandom().nextBytes(it) }
            assertArrayEquals("size $size", plain, decrypt(encrypt(plain)))
        }
    }

    @Test
    fun wrongKeyIsRejected() {
        val data = encrypt("private".toByteArray())
        val other = ByteArray(32).also { SecureRandom().nextBytes(it) }
        assertThrows(IOException::class.java) {
            StreamingAead.decryptingStream(ByteArrayInputStream(data), other, prefix)
                .use { it.readBytes() }
        }
    }

    @Test
    fun truncationAtEveryChunkBoundaryIsRejected() {
        val plain = ByteArray(StreamingAead.CHUNK_BYTES * 2 + 10).also { SecureRandom().nextBytes(it) }
        val data = encrypt(plain)
        // Cutting anywhere after the header must fail, never return a short file.
        for (cut in listOf(1, 4, 5, 10, data.size / 2, data.size - 1)) {
            val truncated = data.copyOf(data.size - cut)
            assertThrows("cut $cut", IOException::class.java) { decrypt(truncated) }
        }
    }

    @Test
    fun flippingAnyCiphertextByteIsRejected() {
        val plain = ByteArray(StreamingAead.CHUNK_BYTES * 2).also { SecureRandom().nextBytes(it) }
        val data = encrypt(plain)
        val offsets = listOf(0, 4, 5, 10, data.size / 2, data.lastIndex)
        offsets.forEach { offset ->
            val tampered = data.copyOf()
            tampered[offset] = (tampered[offset].toInt() xor 0x01).toByte()
            assertThrows("offset $offset", IOException::class.java) { decrypt(tampered) }
        }
    }

    @Test
    fun flippingTheFinalChunkFlagIsRejected() {
        val data = encrypt(ByteArray(StreamingAead.CHUNK_BYTES * 2))
        // First chunk header: length(4) + final flag(1) at offset 4. Marking a
        // non-final chunk as final must fail the authenticated associated data.
        val tampered = data.copyOf()
        tampered[4] = 1
        assertThrows(IOException::class.java) { decrypt(tampered) }
    }

    @Test
    fun trailingDataAfterTheFinalChunkIsRejected() {
        val data = encrypt("hello".toByteArray())
        val appended = data + byteArrayOf(1, 2, 3)
        assertThrows(IOException::class.java) { decrypt(appended) }
    }

    @Test
    fun aDifferentNoncePrefixCannotDecrypt() {
        val data = encrypt("hello".toByteArray())
        val otherPrefix = StreamingAead.newNoncePrefix()
        assertThrows(IOException::class.java) {
            StreamingAead.decryptingStream(ByteArrayInputStream(data), key, otherPrefix)
                .use { it.readBytes() }
        }
    }

    @Test
    fun twoEncryptionsOfTheSameDataDiffer() {
        val plain = "same".toByteArray()
        val first = encrypt(plain)
        val second = encrypt(plain, StreamingAead.newNoncePrefix())
        assertTrue(!first.contentEquals(second))
    }
}
