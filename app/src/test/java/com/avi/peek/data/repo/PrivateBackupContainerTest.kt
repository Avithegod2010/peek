package com.avi.peek.data.repo

import android.app.Application
import android.content.Context
import android.net.Uri
import com.avi.peek.data.local.MediaEntity
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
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
import java.io.File
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * End-to-end portability: a v3 backup made with key A must restore on an
 * installation whose vault key is B, and the restored media must be sealed with
 * B again. The old v2 container is also exercised, including the honest failure
 * when this device cannot decrypt its files.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PrivateBackupContainerTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val passphrase = "a long backup passphrase"
    private val keyA = ByteArray(32) { 0x11 }
    private val keyB = ByteArray(32) { 0x22 }

    private class FakeStore : BackupMediaStore {
        val items = LinkedHashMap<String, MediaEntity>()
        override suspend fun privateDownloaded(): List<MediaEntity> =
            items.values.filter { it.isDownloaded }

        override suspend fun get(code: String): MediaEntity? = items[code]
        override suspend fun upsert(entity: MediaEntity) {
            items[entity.code] = entity
        }
    }

    @Before
    fun clean() {
        listOf("private_vault", "downloads").forEach {
            File(context.filesDir, it).deleteRecursively()
        }
        File(context.cacheDir, "private_playback").deleteRecursively()
        File(context.cacheDir, "vault_restore").deleteRecursively()
        File(context.cacheDir, "backup-test").deleteRecursively()
    }

    @After
    fun cleanup() = clean()

    private fun manager(vault: VaultStore, store: FakeStore): PrivateBackupManager =
        PrivateBackupManager(
            context = context,
            db = null,
            vault = vault,
            store = store,
            authorize = { true },
        )

    private fun entity(code: String) = MediaEntity(
        code = code,
        username = "private_person",
        caption = "a private caption",
        isPrivate = true,
        isDownloaded = true,
        downloadedAt = 1L,
        mediaType = 8,
        carouselCount = 2,
    )

    private fun sourceDir(name: String): File {
        val dir = File(context.cacheDir, "backup-test/$name").apply { mkdirs() }
        return dir
    }

    @Test
    fun portableRoundTripReSealsWithTheDestinationKey() = runBlocking {
        val vaultA = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val storeA = FakeStore()
        val imageBytes = ByteArray(180_000).also { java.security.SecureRandom().nextBytes(it) }
        val videoBytes = ByteArray(90_000).also { java.security.SecureRandom().nextBytes(it) }
        val source = sourceDir("source")
        val image = File(source, "image_0.jpg").apply { writeBytes(imageBytes) }
        val video = File(source, "video_0.mp4").apply { writeBytes(videoBytes) }
        vaultA.sealFile("CODE1", image)
        vaultA.sealFile("CODE1", video)
        storeA.upsert(entity("CODE1"))

        val backup = File(context.cacheDir, "backup-test/v3.peekvault")
        backup.parentFile?.mkdirs()
        val exported = manager(vaultA, storeA).exportTo(Uri.fromFile(backup), passphrase)
        assertEquals(1, exported.posts)
        assertEquals(2, exported.files)
        assertTrue(backup.length() > 10_000)
        assertTrue(
            "the container must be the v3 format",
            backup.readBytes().copyOfRange(0, 5).contentEquals("PEEK2".toByteArray()),
        )

        // A different installation: no vault, no rows, and a different key.
        File(context.filesDir, "private_vault").deleteRecursively()
        File(context.cacheDir, "private_playback").deleteRecursively()
        val vaultB = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB))
        val storeB = FakeStore()
        val restored = manager(vaultB, storeB).importFrom(Uri.fromFile(backup), passphrase)

        assertEquals(1, restored.posts)
        assertEquals(2, restored.files)
        assertFalse(restored.legacy)
        assertTrue(vaultB.hasSealed("CODE1"))
        assertTrue(storeB.items["CODE1"]?.isDownloaded == true)
        assertTrue(storeB.items["CODE1"]?.isPrivate == true)

        vaultB.open(listOf("CODE1"))
        assertArrayEquals(imageBytes, File(vaultB.playbackDir("CODE1"), "image_0.jpg").readBytes())
        assertArrayEquals(videoBytes, File(vaultB.playbackDir("CODE1"), "video_0.mp4").readBytes())

        // The seal is authoritative: wiping playback does not lose the media.
        vaultB.clearPlayback()
        vaultB.open(listOf("CODE1"))
        assertArrayEquals(imageBytes, File(vaultB.playbackDir("CODE1"), "image_0.jpg").readBytes())
    }

    @Test
    fun wrongPassphraseImportsNothing() = runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val store = FakeStore()
        val source = sourceDir("wrong-pass")
        val file = File(source, "image_0.jpg").apply { writeBytes(ByteArray(1_000)) }
        vault.sealFile("CODE1", file)
        store.upsert(entity("CODE1"))
        val backup = File(context.cacheDir, "backup-test/wrong.peekvault")
        backup.parentFile?.mkdirs()
        manager(vault, store).exportTo(Uri.fromFile(backup), passphrase)

        File(context.filesDir, "private_vault").deleteRecursively()
        val fresh = FakeStore()
        assertThrows(Throwable::class.java) {
            runBlocking {
                manager(
                    VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB)),
                    fresh,
                ).importFrom(Uri.fromFile(backup), "the wrong passphrase")
            }
        }
        assertTrue(fresh.items.isEmpty())
    }

    @Test
    fun truncatedContainerImportsNothing() = runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val store = FakeStore()
        val source = sourceDir("truncated")
        vault.sealFile("CODE1", File(source, "image_0.jpg").apply { writeBytes(ByteArray(70_000)) })
        store.upsert(entity("CODE1"))
        val backup = File(context.cacheDir, "backup-test/truncated.peekvault")
        backup.parentFile?.mkdirs()
        manager(vault, store).exportTo(Uri.fromFile(backup), passphrase)
        val damaged = File(context.cacheDir, "backup-test/damaged.peekvault")
        val bytes = backup.readBytes()
        damaged.writeBytes(bytes.copyOf(bytes.size / 2))

        val fresh = FakeStore()
        assertThrows(Throwable::class.java) {
            runBlocking {
                manager(
                    VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB)),
                    fresh,
                ).importFrom(Uri.fromFile(damaged), passphrase)
            }
        }
        assertTrue(fresh.items.isEmpty())
    }

    @Test
    fun entriesOutsideTheMediaDirectoryAreRejected() = runBlocking {
        val backup = File(context.cacheDir, "backup-test/evil.peekvault")
        backup.parentFile?.mkdirs()
        writeContainer(
            backup,
            manifestJson(listOf("CODE1"), listOf(Triple("CODE1", "../evil.jpg", "00".repeat(32)))),
            listOf("media/CODE1/../evil.jpg" to ByteArray(32)),
        )
        val store = FakeStore()
        assertThrows(Throwable::class.java) {
            runBlocking {
                manager(
                    VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB)),
                    store,
                ).importFrom(Uri.fromFile(backup), passphrase)
            }
        }
        assertFalse(File(context.filesDir, "evil.jpg").exists())
        assertTrue(store.items.isEmpty())
    }

    @Test
    fun anAbsoluteEntryIsRejected() = runBlocking {
        val backup = File(context.cacheDir, "backup-test/absolute.peekvault")
        backup.parentFile?.mkdirs()
        writeContainer(
            backup,
            manifestJson(listOf("CODE1"), listOf(Triple("CODE1", "image_0.jpg", "00".repeat(32)))),
            listOf("/data/local/tmp/evil.jpg" to ByteArray(32)),
        )
        assertThrows(Throwable::class.java) {
            runBlocking {
                manager(
                    VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB)),
                    FakeStore(),
                ).importFrom(Uri.fromFile(backup), passphrase)
            }
        }
        assertFalse(File("/data/local/tmp/evil.jpg").exists())
    }

    @Test
    fun aManifestThatDoesNotMatchItsFilesIsRejected() = runBlocking {
        val backup = File(context.cacheDir, "backup-test/mismatch.peekvault")
        backup.parentFile?.mkdirs()
        writeContainer(
            backup,
            manifestJson(
                listOf("CODE1"),
                listOf(Triple("CODE1", "image_0.jpg", "11".repeat(32))),
            ),
            listOf("media/CODE1/image_0.jpg" to ByteArray(32) { 7 }),
        )
        val store = FakeStore()
        assertThrows(Throwable::class.java) {
            runBlocking {
                manager(
                    VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB)),
                    store,
                ).importFrom(Uri.fromFile(backup), passphrase)
            }
        }
        assertTrue(store.items.isEmpty())
    }

    @Test
    fun aVersionTwoBackupRestoresWhereItsFilesStillDecrypt() = runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val store = FakeStore()
        val source = sourceDir("legacy-ok")
        val plain = ByteArray(4_000) { (it % 251).toByte() }
        val sealed = vault.sealFile("CODE1", File(source, "image_0.jpg").apply { writeBytes(plain) })

        val legacy = LegacyPrivateBackupData(
            media = listOf(PrivateMediaRecord(code = "CODE1", username = "private_person")),
            files = listOf(
                LegacyPrivateFileRecord(
                    code = "CODE1",
                    name = "image_0.jpg.vault",
                    dataBase64 = Base64.getEncoder().encodeToString(sealed.readBytes()),
                ),
            ),
        )
        val backup = File(context.cacheDir, "backup-test/legacy.peekvault")
        backup.parentFile?.mkdirs()
        backup.writeBytes(
            BackupCrypto.encrypt(
                json.encodeToString(LegacyPrivateBackupData.serializer(), legacy).toByteArray(),
                passphrase.toCharArray(),
            ),
        )

        val restored = manager(vault, store).importFrom(Uri.fromFile(backup), passphrase)
        assertTrue(restored.legacy)
        assertEquals(1, restored.posts)
        assertEquals(1, restored.files)
        assertTrue(store.items["CODE1"]?.isDownloaded == true)
        vault.open(listOf("CODE1"))
        assertArrayEquals(plain, File(vault.playbackDir("CODE1"), "image_0.jpg").readBytes())
    }

    @Test
    fun aVersionTwoBackupOnAnotherKeyReportsInsteadOfPretending() = runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val source = sourceDir("legacy-foreign")
        val sealed = vault.sealFile("CODE1", File(source, "image_0.jpg").apply { writeBytes(ByteArray(1_000)) })
        val legacy = LegacyPrivateBackupData(
            media = listOf(PrivateMediaRecord(code = "CODE1", username = "private_person")),
            files = listOf(
                LegacyPrivateFileRecord(
                    code = "CODE1",
                    name = "image_0.jpg.vault",
                    dataBase64 = Base64.getEncoder().encodeToString(sealed.readBytes()),
                ),
            ),
        )
        val backup = File(context.cacheDir, "backup-test/legacy-foreign.peekvault")
        backup.parentFile?.mkdirs()
        backup.writeBytes(
            BackupCrypto.encrypt(
                json.encodeToString(LegacyPrivateBackupData.serializer(), legacy).toByteArray(),
                passphrase.toCharArray(),
            ),
        )

        // Remove the source vault so only the backup carries the bytes, then
        // restore with a key that cannot open them.
        File(context.filesDir, "private_vault").deleteRecursively()
        val store = FakeStore()
        val restored = manager(
            VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB)),
            store,
        ).importFrom(Uri.fromFile(backup), passphrase)

        assertEquals(0, restored.posts)
        assertTrue(restored.skippedFiles >= 1)
        assertTrue(store.items.isEmpty())
        assertFalse(File(context.filesDir, "private_vault/CODE1").exists())
    }

    @Test
    fun importIsRefusedWithoutAnAuthorizationGrant() = runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val store = FakeStore()
        val source = sourceDir("no-auth")
        vault.sealFile("CODE1", File(source, "image_0.jpg").apply { writeBytes(ByteArray(100)) })
        store.upsert(entity("CODE1"))
        val backup = File(context.cacheDir, "backup-test/no-auth.peekvault")
        backup.parentFile?.mkdirs()
        manager(vault, store).exportTo(Uri.fromFile(backup), passphrase)

        File(context.filesDir, "private_vault").deleteRecursively()
        val fresh = FakeStore()
        val locked = PrivateBackupManager(
            context = context,
            db = null,
            vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB)),
            store = fresh,
            authorize = { false },
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { locked.importFrom(Uri.fromFile(backup), passphrase) }
        }
        assertTrue(fresh.items.isEmpty())
    }

    @Test
    fun aTruncatedAeadTailIsRejectedEvenWhenTheZipLooksComplete() = runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val store = FakeStore()
        val source = sourceDir("tail")
        vault.sealFile("CODE1", File(source, "image_0.jpg").apply { writeBytes(ByteArray(2_000)) })
        store.upsert(entity("CODE1"))
        val backup = File(context.cacheDir, "backup-test/tail.peekvault")
        backup.parentFile?.mkdirs()
        manager(vault, store).exportTo(Uri.fromFile(backup), passphrase)

        // Remove the last 10 bytes: the zip still contains every entry and the
        // manifest, but the authenticated final chunk is incomplete.
        val bytes = backup.readBytes()
        val damaged = File(context.cacheDir, "backup-test/tail-damaged.peekvault")
        damaged.writeBytes(bytes.copyOf(bytes.size - 10))
        val fresh = FakeStore()
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                manager(
                    VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyB)),
                    fresh,
                ).importFrom(Uri.fromFile(damaged), passphrase)
            }
        }
        assertTrue(fresh.items.isEmpty())
    }

    @Test
    fun aForeignVersionTwoBackupDoesNotDestroyLocalMedia() = runBlocking {
        val vault = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val localBytes = "LOCAL-SEALED-IMAGE".toByteArray()
        val local = File(sourceDir("local"), "image_0.jpg").apply { writeBytes(localBytes) }
        vault.sealFile("CODE1", local)
        local.delete()
        val store = FakeStore()
        store.upsert(entity("CODE1"))

        val foreignBytes = sealWith(
            "FOREIGN-IMAGE".toByteArray(),
            ByteArray(32) { 0x55 },
        )
        val legacy = LegacyPrivateBackupData(
            media = listOf(PrivateMediaRecord(code = "CODE1", username = "private_person")),
            files = listOf(
                LegacyPrivateFileRecord(
                    code = "CODE1",
                    name = "image_0.jpg.vault",
                    dataBase64 = Base64.getEncoder().encodeToString(foreignBytes),
                ),
            ),
        )
        val backup = File(context.cacheDir, "backup-test/foreign.peekvault")
        backup.parentFile?.mkdirs()
        backup.writeBytes(
            BackupCrypto.encrypt(
                json.encodeToString(LegacyPrivateBackupData.serializer(), legacy).toByteArray(),
                passphrase.toCharArray(),
            ),
        )

        val restored = manager(vault, store).importFrom(Uri.fromFile(backup), passphrase)
        assertEquals(0, restored.posts)
        assertTrue(restored.skippedFiles >= 1)

        // The local sealed media is untouched and still opens with its own key.
        assertTrue(vault.hasSealed("CODE1"))
        vault.clearPlayback()
        vault.open(listOf("CODE1"))
        assertArrayEquals(localBytes, File(vault.playbackDir("CODE1"), "image_0.jpg").readBytes())
    }

    @Test
    fun aLockedKeyAbortsALegacyImportWithoutTouchingMedia() = runBlocking {
        val working = VaultStore(context, requireUserAuth = false, keys = StaticVaultKeyProvider(keyA))
        val localBytes = "STILL-HERE".toByteArray()
        val local = File(sourceDir("locked"), "image_0.jpg").apply { writeBytes(localBytes) }
        working.sealFile("CODE1", local)
        local.delete()

        val sealedBytes = File(context.filesDir, "private_vault/CODE1/image_0.jpg.vault").readBytes()
        val legacy = LegacyPrivateBackupData(
            media = listOf(PrivateMediaRecord(code = "CODE1", username = "private_person")),
            files = listOf(
                LegacyPrivateFileRecord(
                    code = "CODE1",
                    name = "image_0.jpg.vault",
                    dataBase64 = Base64.getEncoder().encodeToString(sealedBytes),
                ),
            ),
        )
        val backup = File(context.cacheDir, "backup-test/locked.peekvault")
        backup.parentFile?.mkdirs()
        backup.writeBytes(
            BackupCrypto.encrypt(
                json.encodeToString(LegacyPrivateBackupData.serializer(), legacy).toByteArray(),
                passphrase.toCharArray(),
            ),
        )

        val locked = VaultStore(
            context,
            requireUserAuth = false,
            keys = object : VaultKeyProvider {
                override fun key(): javax.crypto.SecretKey =
                    throw android.security.keystore.UserNotAuthenticatedException("locked")

                override fun legacyKey(): javax.crypto.SecretKey? = null
            },
        )
        assertThrows(VaultLockedException::class.java) {
            runBlocking {
                manager(locked, FakeStore()).importFrom(Uri.fromFile(backup), passphrase)
            }
        }

        // Nothing was removed; the original still opens with its real key.
        assertTrue(working.hasSealed("CODE1"))
        val playback = File(working.playbackDir("CODE1"), "image_0.jpg")
        working.open(listOf("CODE1"))
        assertArrayEquals(localBytes, playback.readBytes())
    }

    private fun sealWith(plain: ByteArray, key: ByteArray): ByteArray {
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.ENCRYPT_MODE,
            javax.crypto.spec.SecretKeySpec(key, "AES"),
        )
        return cipher.iv + cipher.doFinal(plain)
    }

    private fun manifestJson(
        codes: List<String>,
        files: List<Triple<String, String, String>>,
    ): String {
        val records = codes.map { "{\"code\":\"$it\",\"username\":\"private_person\"}" }
        val entries = files.joinToString(",") { (code, name, hash) ->
            "{\"code\":\"$code\",\"name\":\"$name\",\"size\":32,\"sha256\":\"$hash\"}"
        }
        return "{\"app\":\"Peek\",\"kind\":\"private-vault\",\"version\":3," +
            "\"media\":[${records.joinToString(",")}],\"files\":[$entries]}"
    }

    private fun writeContainer(
        destination: File,
        manifest: String,
        entries: List<Pair<String, ByteArray>>,
    ) {
        destination.outputStream().use { raw ->
            val encrypted = BackupCrypto.encryptingStream(raw, passphrase.toCharArray())
            ZipOutputStream(encrypted).use { zip ->
                entries.forEach { (name, bytes) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toByteArray())
                zip.closeEntry()
            }
        }
    }
}
