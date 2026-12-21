package com.auracinema.universal.core

import android.app.Application
import com.auracinema.universal.AuraApplication
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class AuraCoreTest {
    @Test
    fun applicationInitializesTheProcessWideCore() {
        val application: Application = RuntimeEnvironment.getApplication()
        assertTrue(application is AuraApplication)
        val auraApplication = application as AuraApplication

        assertSame(auraApplication.auraCore, AuraCore.get(application.applicationContext))
    }

    @Test
    fun concurrentLookupsReturnTheSameCoreInstance() {
        val application = RuntimeEnvironment.getApplication()
        val callers = 12
        val ready = CountDownLatch(callers)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(callers)

        try {
            val results = (1..callers).map {
                executor.submit<AuraCore> {
                    ready.countDown()
                    check(start.await(3, TimeUnit.SECONDS))
                    AuraCore.get(application)
                }
            }

            assertTrue(ready.await(3, TimeUnit.SECONDS))
            start.countDown()
            val instances = results.map { it.get(5, TimeUnit.SECONDS) }
            assertTrue(instances.all { it === instances.first() })
        } finally {
            start.countDown()
            executor.shutdownNow()
        }
    }
}
