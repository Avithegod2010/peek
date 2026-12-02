package com.avi.peek.util

import android.app.Application
import android.content.Context
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** Local playback must not become an arbitrary-file reader. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class LocalMediaPolicyTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun theTwoPeekOwnedRootsAreAllowed() {
        val download = File(context.filesDir, "downloads/CODE/image_0.jpg")
        val playback = File(context.cacheDir, "private_playback/CODE/video_0.mp4")
        listOf(download, playback).forEach { file ->
            file.parentFile?.mkdirs()
            file.writeBytes(byteArrayOf(1))
            assertTrue(file.absolutePath, LocalMediaPolicy.isAllowed(context, file.absolutePath))
            assertTrue(
                "file URI ${file.toURI()}",
                LocalMediaPolicy.isAllowed(context, file.toURI().toString()),
            )
        }
    }

    @Test
    fun arbitraryFilesAreRejected() {
        listOf(
            "/etc/passwd",
            "/sdcard/DCIM/secret.jpg",
            File(context.filesDir, "peek.db").absolutePath,
            File(context.cacheDir, "image_cache/abc").absolutePath,
            "https://www.instagram.com/p/abc/",
            "content://media/external/images/1",
            "",
        ).forEach { url ->
            assertFalse("$url must be rejected", LocalMediaPolicy.isAllowed(context, url))
        }
    }

    @Test
    fun aSiblingDirectoryWithTheRightPrefixIsNotAllowed() {
        val sibling = File(context.cacheDir, "private_playback_evil/x.jpg")
        sibling.parentFile?.mkdirs()
        sibling.writeBytes(byteArrayOf(1))
        assertFalse(LocalMediaPolicy.isAllowed(context, sibling.absolutePath))
    }

    @Test
    fun pathTraversalOutOfThePlaybackRootIsRejected() {
        val escaped = File(context.cacheDir, "private_playback/../peek.db")
        assertFalse(LocalMediaPolicy.isAllowed(context, escaped.absolutePath))
    }

    @Test
    fun privatePlaybackIsIdentifiedSeparately() {
        val playback = File(context.cacheDir, "private_playback/CODE/image_0.jpg")
        val download = File(context.filesDir, "downloads/CODE/image_0.jpg")
        assertTrue(LocalMediaPolicy.isPrivatePlayback(context, playback.absolutePath))
        assertFalse(LocalMediaPolicy.isPrivatePlayback(context, download.absolutePath))
    }
}
