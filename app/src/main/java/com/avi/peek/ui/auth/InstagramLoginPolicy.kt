package com.avi.peek.ui.auth

import java.util.Locale

/**
 * The login WebView's navigation policy, kept pure so it can be tested without
 * an Activity.
 *
 * Only Instagram-owned hosts may load inside the WebView, where the session
 * cookies live. Any other `http(s)` link goes to the user's browser. Non-web
 * schemes (`intent:`, `javascript:`, `file:`, ...) are dropped: an untrusted
 * page must not be able to hand itself to another app or run script in place.
 */
object InstagramLoginPolicy {

    private val trustedExact = setOf("instagram.com", "facebook.com", "fb.com", "messenger.com")

    fun isWebScheme(scheme: String?): Boolean {
        val value = scheme?.lowercase(Locale.US) ?: return false
        return value == "https" || value == "http"
    }

    fun isTrustedHost(host: String?): Boolean {
        val value = host?.lowercase(Locale.US)?.trimEnd('.') ?: return false
        if (value.isEmpty()) return false
        return value in trustedExact || trustedExact.any { value.endsWith(".$it") }
    }

    /** Load inside the WebView (keeping cookies same-origin). */
    fun staysInWebView(scheme: String?, host: String?): Boolean =
        isWebScheme(scheme) && isTrustedHost(host)

    /** Hand to the external browser, without cookies. */
    fun opensExternally(scheme: String?, host: String?): Boolean =
        isWebScheme(scheme) && !isTrustedHost(host)

    /** Neither load nor open; drop the navigation. */
    fun isBlocked(scheme: String?): Boolean = !isWebScheme(scheme)
}
