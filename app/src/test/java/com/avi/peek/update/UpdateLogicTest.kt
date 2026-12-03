package com.avi.peek.update

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    @Test
    fun comparesDottedVersionsNumerically() {
        assertTrue(compareVersions("1.10.0", "1.9.9") > 0)
        assertTrue(compareVersions("1.7.1", "1.7.0") > 0)
        assertEquals(0, compareVersions("1.7.0", "v1.7.0"))
        assertEquals(0, compareVersions("1.7.0-debug", "1.7.0"))
        assertTrue(compareVersions("1.7.0", "2.0.0") < 0)
        // A malformed tag must never look newer than the installed build.
        assertTrue(compareVersions("nightly", "1.7.0") <= 0)
        assertTrue(compareVersions("", "1.7.0") <= 0)
    }

    @Test
    fun readsTheChecksumForTheApkOnly() {
        val sums = """
            1111111111111111111111111111111111111111111111111111111111111111  other.apk
            2222222222222222222222222222222222222222222222222222222222222222  peek-1.7.1-release.apk
            eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee *starred.apk
        """.trimIndent()
        assertEquals(
            "2222222222222222222222222222222222222222222222222222222222222222",
            checksumFor(sums, "peek-1.7.1-release.apk"),
        )
        assertEquals(
            "eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee",
            checksumFor(sums, "starred.apk"),
        )
        assertNull(checksumFor(sums, "missing.apk"))
        assertNull(checksumFor("not a sums file", "peek.apk"))
    }

    @Test
    fun rejectsMalformedChecksums() {
        assertNull(checksumFor("xyz  peek.apk", "peek.apk"))
        assertNull(checksumFor("abc  peek.apk", "peek.apk"))
    }

    @Test
    fun onlyHttpsGithubHostsAreAllowed() {
        assertTrue(UpdateClient.isAllowed("https://api.github.com/repos/x/y".toHttpUrl()))
        assertTrue(UpdateClient.isAllowed("https://github.com/x/y/releases".toHttpUrl()))
        assertTrue(UpdateClient.isAllowed("https://objects.githubusercontent.com/x".toHttpUrl()))
        assertFalse(UpdateClient.isAllowed("http://api.github.com/repos/x/y".toHttpUrl()))
        assertFalse(UpdateClient.isAllowed("https://github.com.evil.test/x".toHttpUrl()))
        assertFalse(UpdateClient.isAllowed("https://instagram.com/x".toHttpUrl()))
        assertFalse(UpdateClient.isAllowed("https://evil.test/x".toHttpUrl()))
    }
}
