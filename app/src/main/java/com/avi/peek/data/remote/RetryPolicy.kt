package com.avi.peek.data.remote

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Reads a server's `Retry-After` instruction instead of inventing a backoff.
 *
 * The header is either delta-seconds or an HTTP date (RFC 7231). Values are
 * clamped: Peek will not display a pause shorter than a second, and it treats
 * anything beyond an hour as "come back later" rather than promising a time it
 * cannot honour. Nothing here schedules a request by itself.
 */
object RetryPolicy {
    const val MAX_SECONDS = 3_600L

    fun parse(headers: okhttp3.Headers, nowMillis: Long = System.currentTimeMillis()): Long? =
        parse(headers["Retry-After"], nowMillis)

    fun parse(raw: String?, nowMillis: Long = System.currentTimeMillis()): Long? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        value.toLongOrNull()?.let { return it.coerceAtLeast(1).coerceAtMost(MAX_SECONDS) }
        val date = runCatching {
            ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
        }.getOrNull() ?: return null
        val millis = date.toInstant().toEpochMilli() - nowMillis
        if (millis <= 0) return 1
        return ((millis + 999) / 1000).coerceAtLeast(1).coerceAtMost(MAX_SECONDS)
    }

    fun describe(seconds: Long?): String? {
        val value = seconds ?: return null
        return if (value >= 60) {
            val minutes = (value + 59) / 60
            "${minutes} minute" + if (minutes == 1L) "" else "s"
        } else {
            "${value.coerceAtLeast(1)} second" + if (value == 1L) "" else "s"
        }
    }

    /** Only sleeps for short, explicit instructions; longer waits surface to the UI. */
    const val MAX_INLINE_WAIT_SECONDS = 20L

    fun shouldWaitInline(seconds: Long?): Boolean =
        seconds != null && seconds in 1..MAX_INLINE_WAIT_SECONDS

    fun userSuffix(seconds: Long?): String {
        val description = describe(seconds) ?: return ""
        return " Instagram asked for a ${description.trim().lowercase(Locale.US)} pause."
    }
}
