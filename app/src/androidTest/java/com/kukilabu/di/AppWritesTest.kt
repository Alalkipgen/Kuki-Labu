package com.kukilabu.di

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import java.io.IOException
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * User writes run in the app's own scope: a failing write (a full disk)
 * does not crash the app or stop later writes, and writes land in the
 * order they were made.
 */
@RunWith(AndroidJUnit4::class)
class AppWritesTest {

    private val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container

    @Test
    fun aFailedWriteIsNotACrashAndLaterWritesStillRun() {
        val done = CountDownLatch(1)
        container.write { throw IOException("disk full") }
        container.write { done.countDown() }
        assertTrue("the write after a failure did not run", done.await(TIMEOUT_S, TimeUnit.SECONDS))
    }

    @Test
    fun writesRunInTheOrderTheyWereMade() {
        val seen = Collections.synchronizedList(mutableListOf<Int>())
        val done = CountDownLatch(COUNT)
        repeat(COUNT) { i ->
            container.write {
                seen += i
                done.countDown()
            }
        }
        assertTrue(done.await(TIMEOUT_S, TimeUnit.SECONDS))
        assertEquals((0 until COUNT).toList(), seen.toList())
    }

    private companion object {
        const val TIMEOUT_S = 15L
        const val COUNT = 50
    }
}
