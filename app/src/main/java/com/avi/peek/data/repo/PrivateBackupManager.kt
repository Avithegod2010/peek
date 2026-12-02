package com.avi.peek.data.repo

import android.content.Context
import android.net.Uri
import com.avi.peek.data.local.MediaEntity
import com.avi.peek.data.local.PeekDatabase
import com.avi.peek.data.local.SecureMediaDao
import com.avi.peek.util.PrivateAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class PrivateBackupManifest(
    val app: String = "Peek",
    val kind: String = "private-vault",
    val version: Int = 3,
    val createdAt: Long = System.currentTimeMillis(),
    val media: List<PrivateMediaRecord> = emptyList(),
    val files: List<PrivateFileEntry> = emptyList(),
)

@Serializable
data class PrivateMediaRecord(
    val code: String,
    val username: String,
    val pk: String? = null,
    val caption: String? = null,
    val displayUrl: String? = null,
    val videoUrl: String? = null,
    val takenAt: Long? = null,
    val mediaType: Int = 1,
    val productType: String? = null,
    val childrenJson: String? = null,
    val locationName: String? = null,
    val audioTitle: String? = null,
    val audioArtist: String? = null,
    val likeCount: Long? = null,
    val commentCount: Long? = null,
)

@Serializable
data class PrivateFileEntry(
    val code: String,
    val name: String,
    val size: Long,
    val sha256: String,
)

/** The v2 JSON shape, kept only so old backups can still be read. */
@Serializable
data class LegacyPrivateBackupData(
    val app: String = "Peek",
    val kind: String = "private-vault",
    val version: Int = 2,
    val createdAt: Long = 0L,
    val media: List<PrivateMediaRecord> = emptyList(),
    val files: List<LegacyPrivateFileRecord> = emptyList(),
)

@Serializable
data class LegacyPrivateFileRecord(
    val code: String,
    val name: String,
    val dataBase64: String,
)

data class BackupSummary(
    val posts: Int,
    val files: Int,
    val skippedFiles: Int,
    val skippedPosts: Int,
)

data class RestoreSummary(
    val posts: Int,
    val files: Int,
    val skippedFiles: Int,
    val skippedPosts: Int,
    val legacy: Boolean = false,
)

/**
 * Passphrase-encrypted private-vault backup, format v3.
 *
 * The container is the `PEEK2` stream from [BackupCrypto] around a zip:
 *
 *     manifest.json          (written last, read last)
 *     media/<code>/<name>    (plaintext bytes *inside* the encrypted container)
 *
 * v2 copied the device-sealed `.vault` bytes, which only the source device's
 * Android Keystore key could open; a restore elsewhere produced unreadable
 * files while still writing rows that claimed success. v3 streams the decrypted
 * bytes into the container and re-seals them with the destination device's key,
 * so the backup is portable and the restored media is encrypted at rest again.
 *
 * Everything here treats the backup as hostile input: fixed names, bounded
 * sizes, canonical path checks, no entry can escape the staging directory, and
 * a post's row is written only after all of its files are sealed.
 */
/** The metadata operations the backup needs, so tests can run without Room. */
interface BackupMediaStore {
    suspend fun privateDownloaded(): List<MediaEntity>
    suspend fun get(code: String): MediaEntity?
    suspend fun upsert(entity: MediaEntity)
}

class RoomBackupMediaStore(db: PeekDatabase) : BackupMediaStore {
    private val dao = SecureMediaDao(db.media())
    override suspend fun privateDownloaded(): List<MediaEntity> =
        dao.allPrivateMedia().filter { it.isDownloaded }

    override suspend fun get(code: String): MediaEntity? = dao.get(code)

    override suspend fun upsert(entity: MediaEntity) = dao.upsert(entity)
}

class PrivateBackupManager(
    private val context: Context,
    db: PeekDatabase? = null,
    private val vault: VaultStore = VaultStore(context),
    private val store: BackupMediaStore = RoomBackupMediaStore(requireNotNull(db)),
    private val authorize: () -> Boolean = { BackupAccess.consume() || PrivateAccess.isRevealed() },
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val vaultRoot = File(context.filesDir, "private_vault")
    private val downloadRoot = File(context.filesDir, "downloads")
    private val playbackRoot = File(context.cacheDir, "private_playback")

    suspend fun exportTo(uri: Uri, passphrase: String): BackupSummary = withContext(Dispatchers.IO) {
        require(passphrase.isNotBlank()) { "Choose a backup passphrase" }
        require(authorize()) {
            "Unlock private content before exporting a vault backup."
        }
        val media = store.privateDownloaded()
        val records = mutableListOf<PrivateMediaRecord>()
        val entries = mutableListOf<PrivateFileEntry>()
        var skippedFiles = 0
        var skippedPosts = 0

        val destination = context.contentResolver.openOutputStream(uri)
            ?: error("Could not open that file for writing")
        try {
            destination.use { raw ->
                val encrypted = BackupCrypto.encryptingStream(raw, passphrase.toCharArray())
                ZipOutputStream(BufferedOutputStream(encrypted)).use { zip ->
                    media.forEach { item ->
                        val names = sourceNames(item.code)
                        if (names.isEmpty()) {
                            skippedPosts++
                            return@forEach
                        }
                        val exported = mutableListOf<PrivateFileEntry>()
                        names.forEach { name ->
                            val source = sourceFor(item.code, name)
                            if (source == null || source.size() > MAX_FILE_BYTES) {
                                skippedFiles++
                                return@forEach
                            }
                            val digest = MessageDigest.getInstance("SHA-256")
                            val entryName = "$MEDIA_DIR/${item.code}/$name"
                            zip.putNextEntry(ZipEntry(entryName).apply { time = 0L })
                            val written = try {
                                val digestSink = DigestSink(zip, digest)
                                source.copyTo(digestSink)
                                digestSink.flush()
                                true
                            } catch (e: VaultLockedException) {
                                throw e
                            } catch (e: Exception) {
                                false
                            } finally {
                                runCatching { zip.closeEntry() }
                            }
                            if (!written) {
                                skippedFiles++
                                // A partially written entry cannot be removed from a
                                // zip, and the manifest will not reference it, so the
                                // whole export must stop rather than ship a file that
                                // looks complete.
                                throw IllegalStateException(
                                    "Could not read ${item.code}/$name for the backup. Nothing was changed; try again after unlocking the vault.",
                                )
                            }
                            exported += PrivateFileEntry(
                                code = item.code,
                                name = name,
                                size = source.size(),
                                sha256 = digest.digest().toHex(),
                            )
                        }
                        if (exported.isEmpty()) {
                            // Every file failed and is already counted in
                            // skippedFiles; do not count the post again.
                            return@forEach
                        } else {
                            records += item.toRecord()
                            entries += exported
                        }
                    }
                    val manifest = PrivateBackupManifest(media = records, files = entries)
                    zip.putNextEntry(ZipEntry(MANIFEST).apply { time = 0L })
                    zip.write(json.encodeToString(PrivateBackupManifest.serializer(), manifest).toByteArray())
                    zip.closeEntry()
                }
            }
        } catch (e: Exception) {
            // Do not leave a half-written file that looks like a usable backup.
            runCatching {
                if (android.provider.DocumentsContract.isDocumentUri(context, uri)) {
                    android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri)
                } else {
                    context.contentResolver.delete(uri, null, null)
                }
            }
            throw e
        }
        BackupSummary(
            posts = records.size,
            files = entries.size,
            skippedFiles = skippedFiles,
            skippedPosts = skippedPosts,
        )
    }

    suspend fun importFrom(uri: Uri, passphrase: String): RestoreSummary = withContext(Dispatchers.IO) {
        require(passphrase.isNotBlank()) { "Enter the backup passphrase" }
        require(authorize()) {
            "Unlock private content before restoring a vault backup."
        }
        val staging = File(context.cacheDir, "vault_restore/${UUID.randomUUID()}")
        if (!staging.mkdirs()) error("Could not prepare a safe place to restore the backup")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Could not read that file")
            try {
                input.use { raw ->
                    val decrypted = BackupCrypto.decryptingStream(
                        raw,
                        passphrase.toCharArray(),
                        MAX_TOTAL_BYTES + MAX_MANIFEST_BYTES + SLACK_BYTES,
                    )
                    val pushback = PushbackInputStream(BufferedInputStream(decrypted), 2)
                    val signature = ByteArray(2)
                    var read = 0
                    while (read < 2) {
                        val step = pushback.read(signature, read, 2 - read)
                        if (step <= 0) throw IllegalArgumentException("That backup is empty or truncated")
                        read += step
                    }
                    pushback.unread(signature)
                    val isZip = signature[0] == 'P'.code.toByte() && signature[1] == 'K'.code.toByte()
                    if (isZip) restoreZip(pushback, staging) else restoreLegacy(pushback, staging)
                }
            } catch (e: IOException) {
                // Truncated ciphertext, a bad tag or a broken zip all mean the
                // same thing to the user; none of them is a network problem.
                throw IllegalArgumentException("That backup is truncated or damaged", e)
            }
        } finally {
            staging.deleteRecursively()
            val parent = staging.parentFile
            if (parent?.listFiles()?.isEmpty() == true) parent.delete()
        }
    }

    private suspend fun restoreZip(input: InputStream, staging: File): RestoreSummary {
        val mediaRoot = File(staging, MEDIA_DIR)
        if (!mediaRoot.mkdirs()) error("Could not prepare the restore directory")
        var entries = 0
        var totalBytes = 0L
        var manifest: PrivateBackupManifest? = null
        val staged = LinkedHashMap<String, File>()
        val seen = HashSet<String>()

        val zip = ZipInputStream(input)
        while (true) {
            val entry = zip.nextEntry ?: break
            entries++
            if (entries > MAX_ENTRIES) throw IllegalArgumentException("That backup has too many entries")
            val name = entry.name
            if (name == MANIFEST) {
                val bytes = readBounded(zip, MAX_MANIFEST_BYTES, "manifest")
                manifest = runCatching {
                    json.decodeFromString(PrivateBackupManifest.serializer(), bytes.toString(Charsets.UTF_8))
                }.getOrElse {
                    throw IllegalArgumentException("That doesn't look like a Peek private vault backup")
                }
                zip.closeEntry()
                continue
            }
            val parts = name.split('/')
            if (parts.size != 3 || parts[0] != MEDIA_DIR) {
                throw IllegalArgumentException("That backup contains an unexpected entry")
            }
            val code = safeSegment(parts[1])
            val fileName = safeSegment(parts[2])
            if (code == null || fileName == null) {
                throw IllegalArgumentException("That backup contains an unsafe file name")
            }
            val key = "$code/$fileName"
            if (!seen.add(key)) throw IllegalArgumentException("That backup repeats a file")
            val target = File(mediaRoot, "$code/$fileName")
            ensureInside(target, mediaRoot)
            if (!target.parentFile!!.mkdirs() && target.parentFile?.exists() != true) {
                error("Could not create the restore directory")
            }
            val usable = freeSpace()
            if (usable > 0 && totalBytes > usable - FREE_SPACE_MARGIN) {
                throw IllegalStateException("There is not enough free space to restore this backup.")
            }
            var written = 0L
            target.outputStream().buffered().use { sink ->
                val buffer = ByteArray(BUFFER_BYTES)
                while (true) {
                    val step = zip.read(buffer)
                    if (step <= 0) break
                    written += step
                    if (written > MAX_FILE_BYTES) {
                        throw IllegalArgumentException("That backup contains a file that is too large")
                    }
                    totalBytes += step
                    if (totalBytes > MAX_TOTAL_BYTES) {
                        throw IllegalArgumentException("That backup is larger than Peek will restore")
                    }
                    sink.write(buffer, 0, step)
                }
            }
            staged[key] = target
            zip.closeEntry()
        }

        // ZipInputStream swallows an EOFException from its underlying stream and
        // reports a clean end of entries. Draining the authenticated stream
        // itself proves that the final chunk arrived, so truncation is rejected
        // even if a damaged file still happened to contain a manifest.
        val drain = ByteArray(BUFFER_BYTES)
        try {
            while (input.read(drain) >= 0) {
                // Discard the zip central directory; the AEAD layer authenticates it.
            }
        } catch (e: IOException) {
            throw IllegalArgumentException("That backup is truncated or damaged", e)
        }

        val data = manifest ?: throw IllegalArgumentException("That backup has no manifest")
        if (data.app != "Peek" || data.kind != "private-vault") {
            throw IllegalArgumentException("That is not a Peek private vault backup")
        }
        require(data.version == 3) { "That backup uses an unsupported format (version ${data.version})" }
        validateManifest(data)

        val declared = data.files.associateBy { "${it.code}/${it.name}" }
        if (declared.keys != staged.keys) {
            throw IllegalArgumentException("That backup is damaged: its manifest does not match its files")
        }
        declared.forEach { (key, entry) ->
            val file = staged.getValue(key)
            if (file.length() != entry.size) {
                throw IllegalArgumentException("That backup is damaged: a file has the wrong size")
            }
            if (sha256(file) != entry.sha256) {
                throw IllegalArgumentException("That backup is damaged: a file failed its checksum")
            }
        }

        return sealAndRecord(data, staged)
    }

    private suspend fun restoreLegacy(input: InputStream, staging: File): RestoreSummary {
        val plain = readBounded(input, MAX_LEGACY_BYTES, "legacy backup")
        val data = runCatching {
            json.decodeFromString(LegacyPrivateBackupData.serializer(), plain.toString(Charsets.UTF_8))
        }.getOrElse {
            throw IllegalArgumentException("That doesn't look like a Peek private vault backup")
        }
        if (data.app != "Peek" || data.kind != "private-vault") {
            throw IllegalArgumentException("That is not a Peek private vault backup")
        }
        if (data.version > 2) throw IllegalArgumentException("That backup needs a newer version of Peek")
        if (data.files.size > MAX_ENTRIES) throw IllegalArgumentException("That backup has too many files")

        var restoredPosts = 0
        var restoredFiles = 0
        var skippedFiles = 0
        var skippedPosts = 0
        var total = 0L
        val byCode = data.files.groupBy { it.code }

        data.media.forEach { record ->
            val code = safeSegment(record.code) ?: run {
                skippedPosts++
                return@forEach
            }
            val legacyDir = File(staging, "legacy/$code").apply { mkdirs() }
            val staged = mutableListOf<File>()
            byCode[code].orEmpty().forEach legacy@{ legacy ->
                val name = safeSegment(legacy.name) ?: run {
                    skippedFiles++
                    return@legacy
                }
                if (legacy.dataBase64.length > MAX_FILE_BYTES * 2) {
                    skippedFiles++
                    return@legacy
                }
                val bytes = runCatching { Base64.getDecoder().decode(legacy.dataBase64) }.getOrNull()
                    ?: run {
                        skippedFiles++
                        return@legacy
                    }
                if (bytes.size > MAX_FILE_BYTES) {
                    skippedFiles++
                    return@legacy
                }
                total += bytes.size
                if (total > MAX_LEGACY_BYTES) {
                    throw IllegalArgumentException("That backup is larger than Peek will restore")
                }
                val target = File(legacyDir, name)
                ensureInside(target, legacyDir)
                target.writeBytes(bytes)
                staged += target
            }
            if (staged.isEmpty()) {
                skippedPosts++
                return@forEach
            }
            // v2 files are sealed with the *source* installation's Keystore key.
            // Verify them in staging first: nothing in the live vault is touched
            // unless this device can actually open every file. A locked key is a
            // VaultLockedException and aborts the import instead of being read as
            // "wrong device" and deleting anything.
            if (!vault.canDecryptFiles(staged)) {
                skippedPosts++
                skippedFiles += staged.size
                return@forEach
            }
            val destination = File(vaultRoot, code).apply { mkdirs() }
            staged.forEach { source ->
                val target = File(destination, source.name)
                ensureInside(target, destination)
                moveReplacing(source, target)
            }
            val images = staged
                .filter { it.name.startsWith("image_") }
                .sortedBy { it.name.removePrefix("image_").removeSuffix(".vault").toIntOrNull() ?: Int.MAX_VALUE }
                .map { vault.playbackPath(code, it.name.removeSuffix(".vault")).absolutePath }
            val video = staged.firstOrNull { it.name.startsWith("video_") }
                ?.let { vault.playbackPath(code, it.name.removeSuffix(".vault")).absolutePath }
            upsertRow(record, code, video, images)
            restoredPosts++
            restoredFiles += staged.size
        }
        return RestoreSummary(
            posts = restoredPosts,
            files = restoredFiles,
            skippedFiles = skippedFiles,
            skippedPosts = skippedPosts,
            legacy = true,
        )
    }

    private suspend fun sealAndRecord(
        data: PrivateBackupManifest,
        staged: Map<String, File>,
    ): RestoreSummary {
        val byCode = staged.entries.groupBy { it.key.substringBefore('/') }
        var posts = 0
        var files = 0
        var skippedPosts = 0
        val available = freeSpace()
        val needed = staged.values.sumOf { it.length() } + FREE_SPACE_MARGIN
        if (available > 0 && available < needed) {
            throw IllegalStateException(
                "There is not enough free space left to seal the restored files.",
            )
        }

        data.media.forEach { record ->
            val code = safeSegment(record.code) ?: run {
                skippedPosts++
                return@forEach
            }
            val items = byCode[code].orEmpty()
            if (items.isEmpty()) {
                skippedPosts++
                return@forEach
            }
            val newFiles = mutableListOf<File>()
            val preexisting = items.map {
                File(vaultRoot, "$code/${it.key.substringAfter('/')}.vault").absolutePath
            }.toSet()
            try {
                // Any older decrypted copy is stale now; the restored file is
                // the one that should be opened next.
                vault.clearPlayback(code)
                items.forEach { (key, source) ->
                    val name = key.substringAfter('/')
                    if (name != source.name) throw IllegalStateException("Unexpected staging name")
                    val sealed = vault.sealFile(code, source)
                    if (sealed.absolutePath !in preexisting) newFiles += sealed
                }
            } catch (e: Exception) {
                // Remove only the sealed files this restore created. A file that
                // already existed before this run is not ours to delete.
                newFiles.forEach { runCatching { it.delete() } }
                vault.clearPlayback(code)
                skippedPosts++
                return@forEach
            }
            val images = items.map { it.key }
                .map { it.substringAfter('/') }
                .filter { it.startsWith("image_") }
                .sortedBy { it.removePrefix("image_").substringBefore('.').toIntOrNull() ?: Int.MAX_VALUE }
                .map { vault.playbackPath(code, it).absolutePath }
            val video = items.map { it.key }
                .map { it.substringAfter('/') }
                .firstOrNull { it.startsWith("video_") }
                ?.let { vault.playbackPath(code, it).absolutePath }
            upsertRow(record, code, video, images)
            posts++
            files += items.size
        }
        return RestoreSummary(posts = posts, files = files, skippedPosts = skippedPosts, skippedFiles = 0)
    }

    private suspend fun upsertRow(
        record: PrivateMediaRecord,
        code: String,
        videoPath: String?,
        imagePaths: List<String>,
    ) {
        val existing = store.get(code)
        val imageJson = if (imagePaths.isEmpty()) {
            null
        } else {
            json.encodeToString(ListSerializer(String.serializer()), imagePaths)
        }
        store.upsert(
            MediaEntity(
                code = code,
                pk = record.pk ?: existing?.pk,
                username = record.username,
                userAvatar = existing?.userAvatar,
                userFullName = existing?.userFullName.orEmpty(),
                userVerified = existing?.userVerified ?: false,
                isPrivate = true,
                mediaType = record.mediaType,
                productType = record.productType,
                caption = record.caption,
                displayUrl = record.displayUrl,
                videoUrl = record.videoUrl,
                likeCount = record.likeCount,
                commentCount = record.commentCount,
                takenAt = record.takenAt,
                fetchedAt = existing?.fetchedAt ?: System.currentTimeMillis(),
                carouselCount = existing?.carouselCount ?: 0,
                childrenJson = record.childrenJson,
                locationName = record.locationName,
                audioTitle = record.audioTitle,
                audioArtist = record.audioArtist,
                isLiked = existing?.isLiked ?: false,
                isSaved = existing?.isSaved ?: false,
                isDownloaded = true,
                downloadedAt = existing?.downloadedAt ?: System.currentTimeMillis(),
                localImagePathsJson = imageJson,
                localVideoPath = videoPath,
            ),
        )
    }

    private fun validateManifest(data: PrivateBackupManifest) {
        if (data.files.size > MAX_ENTRIES) throw IllegalArgumentException("That backup has too many files")
        val codes = HashSet<String>()
        data.media.forEach { record ->
            if (safeSegment(record.code) == null) {
                throw IllegalArgumentException("That backup contains an unsafe post id")
            }
            if (!codes.add(record.code)) throw IllegalArgumentException("That backup repeats a post")
        }
        var total = 0L
        val names = HashSet<String>()
        data.files.forEach { file ->
            if (safeSegment(file.code) == null || safeSegment(file.name) == null) {
                throw IllegalArgumentException("That backup contains an unsafe file name")
            }
            if (file.size < 0 || file.size > MAX_FILE_BYTES) {
                throw IllegalArgumentException("That backup contains a file that is too large")
            }
            if (file.sha256.length != 64 || file.sha256.any { it !in "0123456789abcdef" }) {
                throw IllegalArgumentException("That backup contains an invalid checksum")
            }
            if (!names.add("${file.code}/${file.name}")) {
                throw IllegalArgumentException("That backup repeats a file")
            }
            total += file.size
            if (total > MAX_TOTAL_BYTES) {
                throw IllegalArgumentException("That backup is larger than Peek will restore")
            }
        }
    }

    private fun sourceNames(code: String): List<String> {
        val names = LinkedHashSet<String>()
        File(vaultRoot, code).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".vault") }
            ?.map { it.name.removeSuffix(".vault") }
            ?.let { names += it }
        File(downloadRoot, code).listFiles()
            ?.filter { it.isFile }
            ?.map { it.name }
            ?.let { names += it }
        File(playbackRoot, code).listFiles()
            ?.filter { it.isFile }
            ?.map { it.name }
            ?.let { names += it }
        return names.filter { safeSegment(it) != null }.sorted()
    }

    private fun sourceFor(code: String, name: String): Source? {
        val sealed = File(vaultRoot, "$code/$name.vault")
        if (sealed.isFile) return SealedSource(code, name, sealed.length() - 12 - 16)
        val download = File(downloadRoot, "$code/$name")
        if (download.isFile) return FileSource(download)
        val playback = File(playbackRoot, "$code/$name")
        if (playback.isFile) return FileSource(playback)
        return null
    }

    private interface Source {
        fun size(): Long
        suspend fun copyTo(sink: OutputStream)
    }

    private inner class FileSource(private val file: File) : Source {
        override fun size(): Long = file.length()
        override suspend fun copyTo(sink: OutputStream) {
            file.inputStream().buffered().use { it.copyTo(sink) }
        }
    }

    private inner class SealedSource(
        private val code: String,
        private val name: String,
        private val plainSize: Long,
    ) : Source {
        override fun size(): Long = plainSize.coerceAtLeast(0)
        override suspend fun copyTo(sink: OutputStream) {
            val ok = vault.copySealedTo(code, name, sink)
            if (!ok) error("The sealed file is missing")
        }
    }

    private fun freeSpace(): Long =
        runCatching { context.filesDir.usableSpace }.getOrDefault(0L)

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(BUFFER_BYTES)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    private fun readBounded(input: InputStream, limit: Long, what: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_BYTES)
        var read = 0L
        while (true) {
            val step = input.read(buffer)
            if (step <= 0) break
            read += step
            if (read > limit) throw IllegalArgumentException("That backup's $what is too large")
            out.write(buffer, 0, step)
        }
        return out.toByteArray()
    }

    private fun ensureInside(target: File, root: File) {
        val canonicalRoot = root.canonicalFile
        val canonicalTarget = target.canonicalFile
        if (canonicalTarget != canonicalRoot &&
            !canonicalTarget.path.startsWith(canonicalRoot.path + File.separator)
        ) {
            throw IllegalArgumentException("That backup tries to write outside its directory")
        }
    }

    /** Replaces [target] with [source] atomically where the filesystem allows it. */
    private fun moveReplacing(source: File, target: File) {
        val from = source.toPath()
        val to = target.toPath()
        runCatching {
            java.nio.file.Files.move(
                from,
                to,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE,
            )
        }.onFailure {
            java.nio.file.Files.move(
                from,
                to,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
            )
        }
    }

    private fun safeSegment(raw: String): String? {
        val value = raw.trim()
        if (value.isEmpty() || value == "." || value == "..") return null
        if (!value.matches(SAFE_SEGMENT)) return null
        return value
    }

    private fun MediaEntity.toRecord(): PrivateMediaRecord = PrivateMediaRecord(
        code = code,
        username = username,
        pk = pk,
        caption = caption,
        displayUrl = displayUrl,
        videoUrl = videoUrl,
        takenAt = takenAt,
        mediaType = mediaType,
        productType = productType,
        childrenJson = childrenJson,
        locationName = locationName,
        audioTitle = audioTitle,
        audioArtist = audioArtist,
        likeCount = likeCount,
        commentCount = commentCount,
    )

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private class DigestSink(
        output: OutputStream,
        private val digest: MessageDigest,
    ) : FilterOutputStream(output) {
        override fun write(b: Int) {
            digest.update(b.toByte())
            out.write(b)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            digest.update(b, off, len)
            out.write(b, off, len)
        }
    }

    private companion object {
        const val MANIFEST = "manifest.json"
        const val MEDIA_DIR = "media"
        const val MAX_ENTRIES = 5_000
        const val MAX_FILE_BYTES = 768L * 1024 * 1024
        const val MAX_TOTAL_BYTES = 4L * 1024 * 1024 * 1024
        const val MAX_MANIFEST_BYTES = 4L * 1024 * 1024
        const val MAX_LEGACY_BYTES = 256L * 1024 * 1024
        const val SLACK_BYTES = 64L * 1024 * 1024
        const val FREE_SPACE_MARGIN = 64L * 1024 * 1024
        const val BUFFER_BYTES = 64 * 1024
        val SAFE_SEGMENT = Regex("^[A-Za-z0-9._-]{1,64}$")
    }
}
