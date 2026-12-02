package com.avi.peek.util

import android.content.Context
import java.io.File

/**
 * Which local files Peek's UI may open.
 *
 * The app has exactly two places where it writes media itself: the durable
 * download store and the transient private playback cache. Restricting
 * `file://` playback to those roots means a crafted message, deep link or
 * stored path cannot make the player read an arbitrary file on the device.
 */
object LocalMediaPolicy {

    fun privatePlaybackRoot(context: Context): File =
        File(context.applicationContext.cacheDir, "private_playback")

    fun downloadRoot(context: Context): File =
        File(context.applicationContext.filesDir, "downloads")

    /** A path is local when it is an absolute path or a `file:` URI. */
    fun isLocal(url: String): Boolean =
        url.startsWith("file:", ignoreCase = true) ||
            url.startsWith("/") ||
            WINDOWS_ABSOLUTE.containsMatchIn(url)

    fun isAllowed(context: Context, url: String): Boolean {
        if (!isLocal(url)) return false
        val path = when {
            url.startsWith("file:", ignoreCase = true) -> runCatching {
                File(java.net.URI(url))
            }.getOrNull() ?: return false
            else -> File(url)
        }
        val canonical = runCatching { path.canonicalFile }.getOrNull() ?: return false
        val roots = listOf(
            runCatching { privatePlaybackRoot(context).canonicalFile }.getOrNull(),
            runCatching { downloadRoot(context).canonicalFile }.getOrNull(),
        ).filterNotNull()
        return roots.any { root ->
            canonical == root || canonical.path.startsWith(root.path + File.separator)
        }
    }

    /** True for plaintext that came out of the private vault. */
    fun isPrivatePlayback(context: Context, url: String): Boolean {
        if (!isLocal(url)) return false
        val path = when {
            url.startsWith("file:", ignoreCase = true) -> runCatching {
                File(java.net.URI(url))
            }.getOrNull() ?: return false
            else -> File(url)
        }
        val canonical = runCatching { path.canonicalFile }.getOrNull() ?: return false
        val root = runCatching {
            privatePlaybackRoot(context).canonicalFile
        }.getOrNull() ?: return false
        return canonical.path.startsWith(root.path + File.separator)
    }

    /** Only used so a Windows-hosted JVM test can exercise the same rule. */
    private val WINDOWS_ABSOLUTE = Regex("^[A-Za-z]:[\\\\/]")
}
