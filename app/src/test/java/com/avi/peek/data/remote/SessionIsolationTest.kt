package com.avi.peek.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The session jar is the only place cookies live in memory. Sign-out must
 * empty it, and a guest client must not carry cookies it never restored.
 */
class SessionIsolationTest {

    @Before
    fun clearJar() {
        GuestInstagramClient.cookieJar.clear()
    }

    @Test
    fun aFreshClientHasNoSession() {
        val client = GuestInstagramClient()
        assertFalse(client.hasSession())
        assertNull(client.sessionUserId())
        assertTrue(
            GuestInstagramClient.cookieJar.loadForRequest("https://www.instagram.com/".toHttpUrl())
                .isEmpty(),
        )
    }

    @Test
    fun restoredCookiesAreLoadedAndSignOutRemovesThem() {
        val client = GuestInstagramClient()
        client.restoreSession(
            listOf(
                "sessionid" to "session-value",
                "ds_user_id" to "42",
                "csrftoken" to "csrf-value",
            ),
        )
        assertTrue(client.hasSession())
        assertEquals("42", client.sessionUserId())
        val loaded = GuestInstagramClient.cookieJar.loadForRequest("https://www.instagram.com/".toHttpUrl())
        assertTrue(loaded.any { it.name == "sessionid" })

        client.clearSession()
        assertFalse(client.hasSession())
        assertNull(client.sessionUserId())
        assertTrue(
            GuestInstagramClient.cookieJar.loadForRequest("https://www.instagram.com/".toHttpUrl())
                .isEmpty(),
        )
    }

    @Test
    fun restoredCookiesAreScopedToInstagram() {
        val client = GuestInstagramClient()
        client.restoreSession(listOf("sessionid" to "session-value"))
        val cdn = GuestInstagramClient.cookieJar.loadForRequest("https://scontent.cdninstagram.com/x".toHttpUrl())
        assertTrue("a CDN request must not receive the session cookie", cdn.isEmpty())
    }

    @Test
    fun blankCookiesAreIgnored() {
        val client = GuestInstagramClient()
        client.restoreSession(listOf("" to "", "sessionid" to " ", "csrftoken" to "ok"))
        assertFalse(client.hasSession())
    }
}
