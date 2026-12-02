package com.avi.peek.data.local

import android.app.Application
import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The download queue has to survive a process death, which is exactly the
 * lifecycle DataStore is for. A new store instance stands in for a cold start.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PendingDownloadsTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Before
    fun clean() = runBlocking {
        PendingDownloadsStore(context).clear()
    }

    @Test
    fun pendingCodesSurviveANewStoreInstance() = runBlocking {
        PendingDownloadsStore(context).apply {
            add("code_one")
            add("code_two")
        }
        val afterRestart = PendingDownloadsStore(context).pending.first()
        assertEquals(setOf("code_one", "code_two"), afterRestart)
    }

    @Test
    fun addingTheSameCodeTwiceKeepsOneEntry() = runBlocking {
        val store = PendingDownloadsStore(context)
        store.add("code_one")
        store.add("code_one")
        assertEquals(setOf("code_one"), store.pending.first())
    }

    @Test
    fun removingOneCodeKeepsTheRest() = runBlocking {
        val store = PendingDownloadsStore(context)
        store.add("code_one")
        store.add("code_two")
        store.remove("code_one")
        assertEquals(setOf("code_two"), PendingDownloadsStore(context).pending.first())
    }

    @Test
    fun clearingEmptiesTheQueue() = runBlocking {
        val store = PendingDownloadsStore(context)
        store.add("code_one")
        store.clear()
        assertTrue(PendingDownloadsStore(context).pending.first().isEmpty())
    }
}
