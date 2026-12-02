package com.avi.peek.data.remote

import okhttp3.Headers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * `Retry-After` is the only backoff instruction Instagram actually gives.
 * Peek must read both forms, clamp hostile values, and never sleep inline for a
 * long pause (the UI shows it instead).
 */
class RetryPolicyTest {

    private val now = 1_700_000_000_000L

    @Test
    fun readsDeltaSeconds() {
        assertEquals(30L, RetryPolicy.parse("30", now))
        assertEquals(1L, RetryPolicy.parse("0", now))
        assertEquals(RetryPolicy.MAX_SECONDS, RetryPolicy.parse("999999", now))
    }

    @Test
    fun readsAnHttpDate() {
        val future = ZonedDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(now + 90_000),
            ZoneOffset.UTC,
        ).format(DateTimeFormatter.RFC_1123_DATE_TIME)
        assertEquals(90L, RetryPolicy.parse(future, now))

        val past = ZonedDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(now - 90_000),
            ZoneOffset.UTC,
        ).format(DateTimeFormatter.RFC_1123_DATE_TIME)
        assertEquals(1L, RetryPolicy.parse(past, now))
    }

    @Test
    fun ignoresMissingOrGarbageValues() {
        assertNull(RetryPolicy.parse(null, now))
        assertNull(RetryPolicy.parse("", now))
        assertNull(RetryPolicy.parse("soon", now))
        assertNull(RetryPolicy.parse("12.5", now))
    }

    @Test
    fun readsTheHeaderThroughOkHttp() {
        val headers = Headers.headersOf("Retry-After", "42")
        assertEquals(42L, RetryPolicy.parse(headers, now))
    }

    @Test
    fun onlyShortInstructionsAreWaitedOnInline() {
        assertTrue(RetryPolicy.shouldWaitInline(1))
        assertTrue(RetryPolicy.shouldWaitInline(RetryPolicy.MAX_INLINE_WAIT_SECONDS))
        assertEquals(false, RetryPolicy.shouldWaitInline(RetryPolicy.MAX_INLINE_WAIT_SECONDS + 1))
        assertEquals(false, RetryPolicy.shouldWaitInline(null))
        assertEquals(false, RetryPolicy.shouldWaitInline(0))
    }

    @Test
    fun describesThePauseWithoutInventingPrecision() {
        assertEquals("1 second", RetryPolicy.describe(1))
        assertEquals("45 seconds", RetryPolicy.describe(45))
        assertEquals("2 minutes", RetryPolicy.describe(90))
        assertNull(RetryPolicy.describe(null))
        assertTrue(RetryPolicy.userSuffix(30).contains("30 seconds"))
    }
}
