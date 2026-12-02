package com.avi.peek.data.repo

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.UserNotAuthenticatedException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class VaultLockedException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Where the vault's AES-256 key comes from. Tests substitute a fixed key. */
interface VaultKeyProvider {
    fun key(): SecretKey
    fun legacyKey(): SecretKey?
}

/**
 * AES-GCM at-rest storage for downloads that belong to private profiles.
 *
 * Sealed files live in `filesDir/private_vault/<code>/<name>.vault`. The vault
 * copy is the authoritative copy: opening decrypts into a *playback cache*
 * under `cacheDir/private_playback` and leaves the sealed file in place, so a
 * force-stop, an OS cache trim or a failed playback can never destroy the only
 * copy. The playback cache is wiped on lock and on every cold start.
 *
 * Sealing is per-post transactional: every plaintext file is encrypted to a
 * temporary name and atomically renamed only after the whole post succeeded.
 * The plaintext is deleted only after that, so a Keystore failure (screen
 * locked, biometrics re-enrolled) leaves the original files intact.
 *
 * The data key lives in Android Keystore and is bound to user authentication:
 * on Android 11+ it can only be used after a biometric or device-credential
 * check, it is unusable while the device is locked, and it is invalidated when
 * biometrics are re-enrolled. The 30-minute authentication window is what lets
 * background sealing finish after the UI re-locks; this is why these files do
 * not use a per-operation `CryptoObject` (see docs/SECURITY.md).
 */
class VaultStore(
    context: Context,
    requireUserAuth: Boolean = true,
    private val keys: VaultKeyProvider = KeystoreVaultKeyProvider(requireUserAuth),
) {

    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "private_vault").apply { mkdirs() }
    private val playbackRoot = File(appContext.cacheDir, PLAYBACK_DIR).apply { mkdirs() }

    fun hasSealed(code: String): Boolean = vaultFiles(code).isNotEmpty()

    fun sizeFor(code: String): Long = vaultFiles(code).sumOf { it.length() }

    fun sizeBytes(): Long = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun playbackSizeBytes(): Long =
        playbackRoot.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun playbackDir(code: String): File = File(playbackRoot, safeSegment(code))

    /** Files that are currently decrypted for playback, if any. */
    fun playbackFiles(code: String): List<File> =
        playbackDir(code).listFiles()?.filter { it.isFile }.orEmpty()

    fun playbackPath(code: String, name: String): File {
        requireSafeName(name)
        return File(playbackDir(code), name)
    }

    /**
     * Encrypts every plaintext file for [code] that still lives under
     * [downloadRoot] and, only when every file succeeded, deletes the plaintext.
     */
    suspend fun seal(codes: List<String>, downloadRoot: File) = withContext(Dispatchers.IO) {
        codes.forEach { code ->
            val source = File(downloadRoot, code)
            val files = source.listFiles()?.filter { it.isFile }.orEmpty()
            if (files.isEmpty()) return@forEach
            val destination = File(root, safeSegment(code)).apply { mkdirs() }
            val written = mutableListOf<File>()
            try {
                files.forEach { file ->
                    val target = File(destination, "${file.name}.vault")
                    val temporary = File(destination, "${file.name}.vault.tmp")
                    encrypt(file, temporary)
                    if (!temporary.renameTo(target)) {
                        temporary.delete()
                        throw IOException("Could not finalise the sealed copy of ${file.name}")
                    }
                    written += target
                }
            } catch (e: Exception) {
                // Sources are still intact; remove the destinations this call
                // created so a retry starts clean. Any pre-existing sealed copy
                // of the same name was overwritten by the successful files
                // above, but the plaintext source for it still exists.
                written.forEach { runCatching { it.delete() } }
                throw e
            }
            files.forEach { it.delete() }
            if (source.listFiles()?.isEmpty() == true) source.delete()
        }
    }

    /**
     * Decrypts sealed files into the playback cache. The sealed files stay in
     * place; [clearPlayback] removes the plaintext copies.
     */
    suspend fun open(codes: List<String>) = withContext(Dispatchers.IO) {
        codes.forEach { code ->
            val files = vaultFiles(code)
            if (files.isEmpty()) return@forEach
            val destination = playbackDir(code).apply { mkdirs() }
            files.forEach { file ->
                val name = file.name.removeSuffix(".vault")
                val target = File(destination, name)
                if (target.isFile && target.length() > 0) return@forEach
                val temporary = File(destination, "$name.part")
                try {
                    decrypt(file, temporary)
                    if (!temporary.renameTo(target)) {
                        temporary.delete()
                        throw IOException("Could not open the sealed copy of $name")
                    }
                } catch (e: Exception) {
                    temporary.delete()
                    throw e
                }
            }
        }
    }

    /** Encrypts one file into the vault and returns the sealed file. */
    suspend fun sealFile(code: String, source: File): File = withContext(Dispatchers.IO) {
        require(source.isFile) { "Nothing to seal" }
        requireSafeName(source.name)
        val destination = File(root, safeSegment(code)).apply { mkdirs() }
        val target = File(destination, "${source.name}.vault")
        val temporary = File(destination, "${source.name}.vault.tmp")
        encrypt(source, temporary)
        if (!temporary.renameTo(target)) {
            temporary.delete()
            throw IOException("Could not seal ${source.name}")
        }
        target
    }

    /** Streams a sealed file, decrypted, to [sink] without writing plaintext. */
    suspend fun copySealedTo(code: String, name: String, sink: OutputStream): Boolean =
        withContext(Dispatchers.IO) {
            requireSafeName(name)
            val source = File(root, safeSegment(code)).resolve(name + ".vault")
            if (!source.isFile) return@withContext false
            val key = keys.key()
            try {
                decryptInto(source, sink, key)
                true
            } catch (e: UserNotAuthenticatedException) {
                throw VaultLockedException(
                    "Unlock private content with your biometric before exporting it.",
                    e,
                )
            } catch (e: KeyPermanentlyInvalidatedException) {
                throw VaultLockedException("Biometrics changed, so the old vault key was invalidated.", e)
            }
        }

    /**
     * True when this device can still decrypt every sealed file for [code].
     * Used when importing a v2 backup, whose files are sealed with the *other*
     * installation's Keystore key.
     */
    suspend fun canDecrypt(code: String): Boolean = canDecryptFiles(vaultFiles(code))

    /**
     * Checks a set of sealed files that are *not* in the vault yet, without
     * touching any live media. A locked key is surfaced as [VaultLockedException]
     * instead of being reported as "wrong key": the two need different advice.
     */
    suspend fun canDecryptFiles(files: List<File>): Boolean = withContext(Dispatchers.IO) {
        if (files.isEmpty()) return@withContext false
        val key = try {
            keys.key()
        } catch (e: UserNotAuthenticatedException) {
            throw VaultLockedException(
                "Unlock private content again before restoring this older backup.",
                e,
            )
        } catch (e: KeyPermanentlyInvalidatedException) {
            throw VaultLockedException("Biometrics changed, so the old vault key was invalidated.", e)
        }
        files.all { file ->
            try {
                decryptInto(file, NullSink, key)
                true
            } catch (e: UserNotAuthenticatedException) {
                throw VaultLockedException(
                    "Unlock private content again before restoring this older backup.",
                    e,
                )
            } catch (e: KeyPermanentlyInvalidatedException) {
                throw VaultLockedException(
                    "Biometrics changed, so the old vault key was invalidated.",
                    e,
                )
            } catch (e: Exception) {
                false
            }
        }
    }

    /** Deletes every decrypted playback copy. The sealed originals stay. */
    fun clearPlayback() {
        playbackRoot.deleteRecursively()
        playbackRoot.mkdirs()
        // A killed restore leaves its staging directory behind; that is private
        // plaintext too, so every lock and cold start sweeps it.
        File(appContext.cacheDir, RESTORE_DIR).deleteRecursively()
    }

    fun clearPlayback(code: String) {
        playbackDir(code).deleteRecursively()
    }

    fun purge() {
        root.deleteRecursively()
        root.mkdirs()
        clearPlayback()
    }

    fun purge(code: String) {
        File(root, safeSegment(code)).deleteRecursively()
        playbackDir(code).deleteRecursively()
    }

    private fun vaultFiles(code: String): List<File> =
        File(root, safeSegment(code))
            .listFiles()
            ?.filter { it.isFile && it.name.endsWith(".vault") }
            .orEmpty()

    private fun encrypt(source: File, target: File) {
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keys.key())
            target.parentFile?.mkdirs()
            target.outputStream().buffered().use { output ->
                output.write(cipher.iv)
                source.inputStream().buffered().use { input ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        val chunk = cipher.update(buffer, 0, read) ?: continue
                        output.write(chunk)
                    }
                }
                val tail = cipher.doFinal()
                if (tail != null) output.write(tail)
            }
        } catch (e: UserNotAuthenticatedException) {
            target.delete()
            throw VaultLockedException("Unlock private content with your biometric before using the vault.", e)
        } catch (e: KeyPermanentlyInvalidatedException) {
            target.delete()
            throw VaultLockedException("Biometrics changed, so the old vault key was invalidated.", e)
        } catch (e: Exception) {
            target.delete()
            throw e
        }
    }

    private fun decrypt(source: File, target: File) {
        try {
            decryptWithKey(source, target, keys.key())
        } catch (e: UserNotAuthenticatedException) {
            target.delete()
            throw VaultLockedException("Unlock private content with your biometric before opening the vault.", e)
        } catch (e: KeyPermanentlyInvalidatedException) {
            target.delete()
            throw VaultLockedException("Biometrics changed, so the old vault key was invalidated.", e)
        } catch (e: Exception) {
            target.delete()
            // Files sealed by older Peek builds used a key without user
            // authentication. Try that key once so upgrades don't lose access.
            val legacy = keys.legacyKey() ?: throw e
            runCatching { decryptWithKey(source, target, legacy) }
                .onFailure {
                    target.delete()
                    throw e
                }
        }
    }

    private fun decryptWithKey(source: File, target: File, secretKey: SecretKey) {
        target.parentFile?.mkdirs()
        target.outputStream().buffered().use { decryptInto(source, it, secretKey) }
    }

    /**
     * Decrypts [source] into [sink], verifying the GCM tag by hand. A wrong key,
     * a truncated file or a flipped byte raises [IOException]; it is never
     * reported as a successful read.
     */
    private fun decryptInto(source: File, sink: OutputStream, secretKey: SecretKey) {
        source.inputStream().buffered().use { input ->
            val iv = ByteArray(IV_BYTES)
            readFully(input, iv)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey,
                GCMParameterSpec(TAG_BITS, iv),
            )
            val buffer = ByteArray(BUFFER_BYTES)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                val plain = try {
                    cipher.update(buffer, 0, read)
                } catch (e: GeneralSecurityException) {
                    throw IOException("The vault file is damaged", e)
                }
                if (plain != null && plain.isNotEmpty()) sink.write(plain)
            }
            val tail = try {
                cipher.doFinal()
            } catch (e: GeneralSecurityException) {
                throw IOException("The vault file failed its integrity check", e)
            }
            if (tail != null && tail.isNotEmpty()) sink.write(tail)
        }
    }

    private fun readFully(input: InputStream, target: ByteArray) {
        var read = 0
        while (read < target.size) {
            val step = input.read(target, read, target.size - read)
            if (step <= 0) throw IOException("Incomplete vault file")
            read += step
        }
    }

    private fun safeSegment(raw: String): String =
        raw.takeIf { it.matches(SAFE_SEGMENT) } ?: safeHash(raw)

    private fun safeHash(raw: String): String =
        "m_" + raw.hashCode().toUInt().toString(16)

    private fun requireSafeName(name: String) {
        require(name.matches(SAFE_SEGMENT)) { "Unsafe vault file name" }
    }

    private object NullSink : OutputStream() {
        override fun write(b: Int) = Unit
        override fun write(b: ByteArray, off: Int, len: Int) = Unit
    }

    private companion object {
        const val PLAYBACK_DIR = "private_playback"
        const val RESTORE_DIR = "vault_restore"
        const val BUFFER_BYTES = 64 * 1024
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        val SAFE_SEGMENT = Regex("^[A-Za-z0-9._-]{1,64}$")
    }
}

/**
 * The production key: an Android Keystore AES-256 key bound to user
 * authentication in the normal build.
 */
class KeystoreVaultKeyProvider(
    private val requireUserAuth: Boolean = true,
) : VaultKeyProvider {

    private var cached: SecretKey? = null
    private var cachedLegacy: SecretKey? = null

    @Synchronized
    override fun key(): SecretKey {
        cached?.let { return it }
        val alias = if (requireUserAuth) KEY_ALIAS_AUTH else KEY_ALIAS_TEST
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = (keyStore.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) {
            cached = existing
            return existing
        }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore",
        )
        val builder = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
        if (requireUserAuth) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setUserAuthenticationParameters(
                    AUTH_WINDOW_SECONDS,
                    KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL,
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setUserAuthenticationValidityDurationSeconds(AUTH_WINDOW_SECONDS)
            }
            builder.setInvalidatedByBiometricEnrollment(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // The vault key is unusable while the device is locked, even if
                // the authentication window has not expired.
                builder.setUnlockedDeviceRequired(true)
            }
        }
        generator.init(builder.build())
        return generator.generateKey().also { cached = it }
    }

    @Synchronized
    override fun legacyKey(): SecretKey? {
        cachedLegacy?.let { return it }
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (keyStore.getEntry(KEY_ALIAS_LEGACY, null) as? KeyStore.SecretKeyEntry)
            ?.secretKey
            ?.also { cachedLegacy = it }
    }

    private companion object {
        const val KEY_ALIAS_AUTH = "peek_private_vault_v2"
        const val KEY_ALIAS_LEGACY = "peek_private_vault"
        const val KEY_ALIAS_TEST = "peek_private_vault_test"
        // Long enough to cover the largest auto-lock interval (15 minutes) so
        // background sealing still works after the UI has re-locked.
        const val AUTH_WINDOW_SECONDS = 1_800
    }
}

/** A fixed key for JVM tests; never used by the app. */
class StaticVaultKeyProvider(private val secret: ByteArray) : VaultKeyProvider {
    private val key = SecretKeySpec(secret, "AES")
    override fun key(): SecretKey = key
    override fun legacyKey(): SecretKey? = null
}
