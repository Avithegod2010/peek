package com.avi.peek.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Checks the project's public GitHub releases and downloads a verified APK.
 *
 * Trust rules:
 * - only `https` requests to GitHub-owned hosts (redirects included);
 * - a separate HTTP client with no cookie jar, so the Instagram session is
 *   never attached to an update request;
 * - the asset must match the SHA-256 in the release's `SHA256SUMS.txt`;
 * - the downloaded package must have this app's package name, a higher
 *   versionCode and the same signing certificate as the installed app.
 *
 * [check] only reads metadata; [download] fetches and verifies the APK after
 * the user agrees. Nothing is installed silently; [UpdateInstaller] hands the
 * verified file to the system installer, which still asks for confirmation.
 */
class UpdateClient(
    private val context: Context,
    private val client: OkHttpClient = defaultClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun check(currentVersionName: String): UpdateInfo? = withContext(Dispatchers.IO) {
        val body = getText(RELEASES_URL) ?: return@withContext null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: throw IOException("GitHub returned something unexpected")
        if (root["draft"]?.jsonPrimitive?.booleanOrNull == true) return@withContext null
        if (root["prerelease"]?.jsonPrimitive?.booleanOrNull == true) return@withContext null
        val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull ?: return@withContext null
        val versionName = tag.removePrefix("v")
        if (compareVersions(versionName, currentVersionName) <= 0) return@withContext null

        val assets = root["assets"]?.jsonArray?.mapNotNull { element ->
            val asset = element.jsonObject
            val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val size = asset["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
            Asset(name, url, size)
        }.orEmpty()
        val apk = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            ?: throw IOException("That release has no APK")
        val sums = assets.firstOrNull { it.name.equals("SHA256SUMS.txt", ignoreCase = true) }
            ?: throw IOException("That release has no checksum file")
        if (apk.size > MAX_APK_BYTES) throw IOException("That update is unexpectedly large")
        UpdateInfo(
            versionName = versionName,
            tag = tag,
            apkName = apk.name,
            apkUrl = apk.url,
            sumsUrl = sums.url,
            sizeBytes = apk.size,
            notesUrl = "https://github.com/$REPO/releases/tag/$tag",
            publishedAt = root["published_at"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
    }

    suspend fun download(
        info: UpdateInfo,
        currentVersionCode: Long,
        onProgress: (Float) -> Unit = {},
    ): UpdateRelease? = withContext(Dispatchers.IO) {
        val sums = getText(info.sumsUrl) ?: throw IOException("Could not read the release checksums")
        val expected = checksumFor(sums, info.apkName)
            ?: throw IOException("The release checksum does not cover its APK")

        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        directory.listFiles()?.forEach { it.delete() }
        val target = File(directory, info.apkName)
        val partial = File(directory, info.apkName + ".part")
        downloadFile(info.apkUrl, partial, info.sizeBytes, onProgress)
        val actual = sha256(partial)
        if (!MessageDigest.isEqual(expected.toByteArray(), actual.toByteArray())) {
            partial.delete()
            throw IOException("The update failed its checksum and was discarded")
        }
        if (!partial.renameTo(target)) {
            partial.delete()
            throw IOException("Could not store the downloaded update")
        }

        val archive = archiveInfo(target)
        if (archive == null) {
            target.delete()
            throw IOException("The downloaded file is not an Android package")
        }
        if (archive.packageName != context.packageName) {
            target.delete()
            throw IOException("That update belongs to a different app")
        }
        val archiveCode = PackageInfoCompat.getLongVersionCode(archive)
        if (archiveCode <= currentVersionCode) {
            target.delete()
            return@withContext null
        }
        val installed = context.packageManager.getPackageInfo(context.packageName, signingFlags())
        if (certificateHashes(installed) != certificateHashes(archive)) {
            target.delete()
            throw IOException("That update is signed by a different key")
        }
        UpdateRelease(
            info = info,
            versionCode = archiveCode,
            apk = target,
            sizeBytes = target.length(),
        )
    }

    private fun getText(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Peek/${com.avi.peek.BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) throw IOException("GitHub answered ${response.code}")
            return response.body?.string()
        }
    }

    private fun downloadFile(url: String, target: File, declaredSize: Long, onProgress: (Float) -> Unit) {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "Peek/${com.avi.peek.BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Download failed (${response.code})")
            val body = response.body ?: throw IOException("Empty update download")
            val total = body.contentLength().takeIf { it > 0 } ?: declaredSize
            if (total > MAX_APK_BYTES) throw IOException("That update is unexpectedly large")
            body.byteStream().use { input ->
                target.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        val step = input.read(buffer)
                        if (step <= 0) break
                        read += step
                        if (read > MAX_APK_BYTES) throw IOException("That update is unexpectedly large")
                        output.write(buffer, 0, step)
                        if (total > 0) onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        }
    }

    private fun archiveInfo(file: File): PackageInfo? = runCatching {
        context.packageManager.getPackageArchiveInfo(file.absolutePath, signingFlags())
    }.getOrNull()

    private fun signingFlags(): Int =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

    @Suppress("DEPRECATION")
    private fun certificateHashes(info: PackageInfo): Set<String> {
        val signatures = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners.orEmpty()
        } else {
            info.signatures.orEmpty()
        }
        return signatures.map { sha256(it.toByteArray()) }.toSet()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private data class Asset(val name: String, val url: String, val size: Long)

    companion object {
        const val REPO = "AviTheGod2010/peek"
        const val RELEASES_URL = "https://api.github.com/repos/$REPO/releases/latest"
        private const val MAX_APK_BYTES = 200L * 1024 * 1024

        private val allowedHosts = setOf(
            "api.github.com",
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com",
        )

        fun isAllowed(url: HttpUrl): Boolean =
            url.isHttps && (url.host in allowedHosts ||
                url.host.endsWith(".githubusercontent.com"))

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .cookieJar(okhttp3.CookieJar.NO_COOKIES)
            .addInterceptor(AllowlistInterceptor())
            .addNetworkInterceptor(AllowlistInterceptor())
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        private class AllowlistInterceptor : Interceptor {
            override fun intercept(chain: Interceptor.Chain): Response {
                if (!isAllowed(chain.request().url)) {
                    throw IOException("Peek blocked an update request to ${chain.request().url.host}")
                }
                return chain.proceed(chain.request())
            }
        }
    }
}
