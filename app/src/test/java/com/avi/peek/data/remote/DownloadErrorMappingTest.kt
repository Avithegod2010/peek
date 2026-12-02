package com.avi.peek.data.remote

import com.avi.peek.util.userMessage
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A blocked download is not a broken connection. These status mappings drive
 * both the queue text and the profile/post error copy, and a 403 in particular
 * used to read as "No connection to Instagram".
 */
class DownloadErrorMappingTest {

    private lateinit var server: MockWebServer
    private lateinit var client: GuestInstagramClient

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        // The default client enforces the Instagram host allowlist; this test
        // only exercises status mapping against a local server.
        client = GuestInstagramClient(okHttp = OkHttpClient())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun downloadExpectingFailure(code: Int, headers: Map<String, String> = emptyMap()): GuestException {
        val response = MockResponse().setResponseCode(code)
        headers.forEach { (name, value) -> response.addHeader(name, value) }
        server.enqueue(response)
        val destination = File.createTempFile("peek-download", ".bin")
        destination.deleteOnExit()
        return assertThrows(GuestException::class.java) {
            runBlocking {
                client.download(server.url("/media.bin").toString(), destination)
            }
        }
    }

    @Test
    fun forbiddenIsBlockedNotNetwork() {
        val failure = downloadExpectingFailure(403)
        assertEquals(GuestErrorKind.BLOCKED, failure.kind)
        assertTrue(failure.userMessage().contains("blocked", ignoreCase = true))
    }

    @Test
    fun unauthorizedAsksForLogin() {
        assertEquals(GuestErrorKind.LOGIN_REQUIRED, downloadExpectingFailure(401).kind)
    }

    @Test
    fun missingMediaIsNotFound() {
        assertEquals(GuestErrorKind.NOT_FOUND, downloadExpectingFailure(404).kind)
    }

    @Test
    fun rateLimitKeepsRetryAfter() {
        val failure = downloadExpectingFailure(429, mapOf("Retry-After" to "45"))
        assertEquals(GuestErrorKind.RATE_LIMITED, failure.kind)
        assertEquals(45L, failure.retryAfterSeconds)
    }

    @Test
    fun serverErrorsAreNotReportedAsConnectivity() {
        assertEquals(GuestErrorKind.SERVER, downloadExpectingFailure(503).kind)
    }

    @Test
    fun otherClientErrorsStayUnknown() {
        assertEquals(GuestErrorKind.UNKNOWN, downloadExpectingFailure(400).kind)
    }
}
