package com.avi.peek.ui.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramLoginPolicyTest {

    @Test
    fun instagramAndItsLoginPartnersStayInTheWebView() {
        assertTrue(InstagramLoginPolicy.staysInWebView("https", "www.instagram.com"))
        assertTrue(InstagramLoginPolicy.staysInWebView("https", "i.instagram.com"))
        assertTrue(InstagramLoginPolicy.staysInWebView("https", "m.facebook.com"))
        assertTrue(InstagramLoginPolicy.staysInWebView("https", "fb.com"))
        assertTrue(InstagramLoginPolicy.staysInWebView("https", "www.messenger.com"))
    }

    @Test
    fun lookalikeHostsAreNotTrusted() {
        assertFalse(InstagramLoginPolicy.isTrustedHost("instagram.com.evil.test"))
        assertFalse(InstagramLoginPolicy.isTrustedHost("evilinstagram.com"))
        assertFalse(InstagramLoginPolicy.isTrustedHost("instagram.com@evil.test"))
        assertFalse(InstagramLoginPolicy.isTrustedHost(""))
        assertFalse(InstagramLoginPolicy.isTrustedHost(null))
    }

    @Test
    fun otherWebLinksOpenOutsideWithoutCookies() {
        assertTrue(InstagramLoginPolicy.opensExternally("https", "help.example"))
        assertFalse(InstagramLoginPolicy.staysInWebView("https", "help.example"))
    }

    @Test
    fun appAndScriptSchemesAreDropped() {
        listOf("intent", "javascript", "file", "content", "data", null).forEach { scheme ->
            assertTrue("$scheme must be blocked", InstagramLoginPolicy.isBlocked(scheme))
            assertFalse(InstagramLoginPolicy.opensExternally(scheme, "instagram.com"))
            assertFalse(InstagramLoginPolicy.staysInWebView(scheme, "instagram.com"))
        }
    }

    @Test
    fun schemeMatchingIsCaseInsensitive() {
        assertTrue(InstagramLoginPolicy.isWebScheme("HTTPS"))
        assertTrue(InstagramLoginPolicy.staysInWebView("HTTPS", "WWW.INSTAGRAM.COM"))
    }
}
