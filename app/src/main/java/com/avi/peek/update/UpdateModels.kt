package com.avi.peek.update

import java.io.File

/** A newer release advertised by GitHub, before anything is downloaded. */
data class UpdateInfo(
    val versionName: String,
    val tag: String,
    val apkName: String,
    val apkUrl: String,
    val sumsUrl: String,
    val sizeBytes: Long,
    val notesUrl: String,
    val publishedAt: String,
)

/** A verified release APK that is newer than the running build. */
data class UpdateRelease(
    val info: UpdateInfo,
    val versionCode: Long,
    val apk: File,
    val sizeBytes: Long,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val fraction: Float) : UpdateState
    data class NeedsPermission(val info: UpdateInfo) : UpdateState
    data class Error(val message: String) : UpdateState
}

/**
 * Compares dotted version names numerically ("1.10.0" > "1.9.2"). Build
 * suffixes such as "-debug" are ignored. Anything unparseable compares as 0, so
 * a malformed tag can never look newer than the installed build.
 */
fun compareVersions(left: String, right: String): Int {
    val a = numericParts(left)
    val b = numericParts(right)
    val size = maxOf(a.size, b.size)
    for (index in 0 until size) {
        val x = a.getOrElse(index) { 0 }
        val y = b.getOrElse(index) { 0 }
        if (x != y) return x.compareTo(y)
    }
    return 0
}

private fun numericParts(value: String): List<Long> =
    value.trim()
        .removePrefix("v")
        .substringBefore('-')
        .substringBefore('+')
        .split('.')
        .map { part -> part.takeWhile { it.isDigit() }.toLongOrNull() ?: 0L }

/**
 * Reads a `SHA256SUMS.txt` body and returns the lowercase hex digest for
 * [fileName], if present. Lines are `<hash>  <name>` (also accepts `*name`).
 */
fun checksumFor(sums: String, fileName: String): String? {
    return sums.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split(Regex("\\s+"), limit = 2)
            if (parts.size != 2) return@mapNotNull null
            val name = parts[1].removePrefix("*")
            if (name != fileName) return@mapNotNull null
            val hash = parts[0].lowercase()
            if (hash.length != 64 || hash.any { it !in "0123456789abcdef" }) null else hash
        }
        .firstOrNull()
}
