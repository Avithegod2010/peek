package com.avi.peek.data.repo

import android.app.Application
import android.content.Context
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/**
 * The vault's data-loss and plaintext rules, without a device:
 * the sealed file is authoritative, sealing is per-post transactional, the
 * playback cache lives under cacheDir, and a failed seal keeps the only copy.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class VaultStoreRobolectricTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val key = ByteArray(32) { 0x33 }
    private val downloadRoot = File(context.filesDir, "downloads")

    @Before
    fun clean() {
        File(context.filesDir, "private_vault").deleteRecursively()
        downloadRoot.deleteRecursively()
        File(context.cacheDir, "private_playback").deleteRecursively()
    }

    @Test
    fun sealThenOpenKeepsTheSealedCopy() = kotlinx.coroutines.runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(key))
        val plain = ByteArray(150_000) { (it % 241).toByte() }
        val source = File(downloadRoot, "CODE1/image_0.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(plain)
        }

        vault.seal(listOf("CODE1"), downloadRoot)
        assertFalse("plaintext must be deleted after sealing", source.exists())
        assertTrue(vault.hasSealed("CODE1"))

        vault.open(listOf("CODE1"))
        assertTrue("the sealed copy must survive opening", vault.hasSealed("CODE1"))
        val playback = File(vault.playbackDir("CODE1"), "image_0.jpg")
        assertTrue(playback.absolutePath.startsWith(context.cacheDir.absolutePath))
        assertArrayEquals(plain, playback.readBytes())

        vault.clearPlayback()
        assertFalse(playback.exists())
        assertTrue(vault.hasSealed("CODE1"))

        vault.open(listOf("CODE1"))
        assertArrayEquals(plain, playback.readBytes())
    }

    @Test
    fun aFailedSealLeavesEveryPlaintextFileIntact() = kotlinx.coroutines.runBlocking {
        val first = File(downloadRoot, "CODE1/image_0.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(1_000))
        }
        val second = File(downloadRoot, "CODE1/image_1.jpg").apply {
            writeBytes(ByteArray(1_000))
        }
        val flaky = object : VaultKeyProvider {
            private var calls = 0
            override fun key(): SecretKey {
                calls++
                if (calls > 1) throw IOException("key became unavailable")
                return SecretKeySpec(key, "AES")
            }

            override fun legacyKey(): SecretKey? = null
        }
        val vault = VaultStore(context, requireUserAuth = false, keys = flaky)

        assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking { vault.seal(listOf("CODE1"), downloadRoot) }
        }
        assertTrue(first.exists())
        assertTrue(second.exists())
        assertFalse("a failed seal must not leave a half-written sealed copy", vault.hasSealed("CODE1"))
    }

    @Test
    fun wrongKeyCannotOpenAndDoesNotWritePlaintext() = kotlinx.coroutines.runBlocking {
        val writer = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(key))
        val source = File(downloadRoot, "CODE1/image_0.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(2_000) { it.toByte() })
        }
        writer.seal(listOf("CODE1"), downloadRoot)
        assertTrue(source.delete() || !source.exists())

        val reader = VaultStore(
            context,
            requireUserAuth = false,
            keys = StaticVaultKeyProvider(ByteArray(32) { 0x44 }),
        )
        assertFalse(reader.canDecrypt("CODE1"))
        assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking { reader.open(listOf("CODE1")) }
        }
        assertFalse(File(reader.playbackDir("CODE1"), "image_0.jpg").exists())
        assertTrue(reader.hasSealed("CODE1"))
    }

    @Test
    fun copySealedToMatchesTheOriginal() = kotlinx.coroutines.runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(key))
        val plain = ByteArray(70_000) { (it * 3 % 256).toByte() }
        vault.sealFile(
            "CODE1",
            File(downloadRoot, "CODE1/video_0.mp4").apply {
                parentFile?.mkdirs()
                writeBytes(plain)
            },
        )
        val out = ByteArrayOutputStream()
        assertTrue(vault.copySealedTo("CODE1", "video_0.mp4", out))
        assertArrayEquals(plain, out.toByteArray())
        assertEquals(plain.size.toLong(), vault.sizeFor("CODE1") - 28)
    }

    @Test
    fun clearPlaybackAlsoSweepsACrashedRestoreStagingDirectory() {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(key))
        val staging = File(context.cacheDir, "vault_restore/crashed")
        staging.mkdirs()
        File(staging, "private.jpg").writeBytes(byteArrayOf(1, 2, 3))
        assertTrue(staging.exists())

        vault.clearPlayback()
        assertFalse(staging.exists())
    }

    @Test
    fun deletingAnEntryRemovesSealedAndPlaybackCopies() = kotlinx.coroutines.runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(key))
        vault.sealFile(
            "CODE1",
            File(downloadRoot, "CODE1/image_0.jpg").apply {
                parentFile?.mkdirs()
                writeBytes(ByteArray(100))
            },
        )
        vault.open(listOf("CODE1"))
        assertTrue(vault.hasSealed("CODE1"))

        vault.purge("CODE1")
        assertFalse(vault.hasSealed("CODE1"))
        assertFalse(vault.playbackDir("CODE1").exists())
    }
}
