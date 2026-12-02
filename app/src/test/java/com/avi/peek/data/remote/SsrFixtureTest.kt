package com.avi.peek.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression fixtures for the shapes the parser actually sees. When upstream
 * changes these pages, these files are the first thing to update: a failure
 * here means Peek can no longer read a page it used to understand, which is a
 * PARSE error and must stay distinct from a network failure.
 */
class SsrFixtureTest {

    private val parser = SsrParser()

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResource("fixtures/$name")!!.readText()

    @Test
    fun profilePageFixtureStillParses() {
        val profile = parser.parseProfile(fixture("profile-page.html"), "@nasa")
        assertNotNull("the profile fixture stopped parsing", profile)
        assertEquals("NASA", profile!!.username)
        assertEquals("NASA", profile.fullName)
        assertEquals("42", profile.pk)
        assertEquals("Space", profile.biography)
        assertTrue(profile.isVerified)
        assertEquals(1_000L, profile.followerCount)
        assertEquals(1, profile.bioLinks.size)
        assertEquals("https://nasa.gov", profile.bioLinks[0].url)
        assertEquals(1, profile.highlights.size)
        assertEquals("Launch", profile.highlights[0].title)
        assertEquals(1, profile.media.size)
        assertEquals("abc", profile.media[0].code)
        assertEquals("hello", profile.media[0].caption)
        assertEquals(2, profile.media[0].carouselCount)
        assertTrue(profile.hasNextPage)
        assertEquals("next-page", profile.endCursor)
    }

    @Test
    fun postPageFixtureStillParses() {
        val post = parser.parsePost(fixture("post-page.html"), "p2")
        assertNotNull("the post fixture stopped parsing", post)
        assertEquals("p2", post!!.code)
        assertEquals("nasa", post.username)
        assertEquals("clip", post.caption)
        assertEquals(2, post.mediaType)
        assertEquals("https://cdn/v.mp4", post.children.firstOrNull { it.videoUrl != null }?.videoUrl)
        assertEquals("https://cdn/c.jpg", post.children.firstOrNull()?.imageUrl)
    }

    @Test
    fun anUnrelatedJsonScriptIsIgnored() {
        // The fixture starts with a config script that is not a page payload.
        val profile = parser.parseProfile(fixture("profile-page.html"), "nasa")
        assertNotNull(profile)
        // A page with only the unrelated script must produce no profile rather
        // than a half-filled one built from the wrong object.
        val html = """<html><script type="application/json" data-sjs>{"config":{}}</script></html>"""
        assertNull(parser.parseProfile(html, "nasa"))
    }

    @Test
    fun aDifferentPageShapeIsReportedAsUnparseable() {
        // The shape changed: no xig_user_by_username node at all.
        val changed = fixture("profile-page.html").replace("xig_user_by_username", "some_new_user_node")
        assertNull(parser.parseProfile(changed, "nasa"))
        assertNull(parser.parsePost(fixture("post-page.html"), "different-code"))
    }
}
