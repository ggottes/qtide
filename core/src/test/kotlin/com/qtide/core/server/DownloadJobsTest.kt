package com.qtide.core.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.CancellationException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class DownloadJobsTest {

    @Test
    fun sameKeySharesOneJobBetweenTwoCallers() {
        val jobs = DownloadJobs()
        val runs = AtomicInteger(0)
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val work: () -> Unit = {
            runs.incrementAndGet()
            started.countDown()
            release.await(5, TimeUnit.SECONDS)
            Unit
        }
        val first = jobs.ensure("k1", work)
        assertTrue(first is DownloadJobs.EnsureOutcome.Started)
        assertTrue(started.await(3, TimeUnit.SECONDS))
        val second = jobs.ensure("k1", work)
        assertTrue(second is DownloadJobs.EnsureOutcome.Joined)
        assertEquals(first.job, second.job)
        release.countDown()
        assertTrue(second.job!!.await(3000))
        assertEquals(DownloadJobs.State.DONE, second.job!!.state)
        assertNull(second.job!!.error)
        assertEquals(1, runs.get())
        jobs.shutdownNow()
    }

    @Test
    fun failedJobReleasesWaitersAndNextEnsureStartsFreshJob() {
        val jobs = DownloadJobs()
        val failing = jobs.ensure("k2") { throw IOException("boom") }
        assertTrue(failing is DownloadJobs.EnsureOutcome.Started)
        assertTrue(failing.job!!.await(3000))
        assertEquals(DownloadJobs.State.FAILED, failing.job!!.state)
        assertTrue(failing.job!!.error is IOException)

        // After completion the key is no longer mapped: the next ensure starts a new job.
        val ok = jobs.ensure("k2") { }
        assertTrue(ok is DownloadJobs.EnsureOutcome.Started)
        assertTrue(ok.job!!.await(3000))
        assertEquals(DownloadJobs.State.DONE, ok.job!!.state)
        jobs.shutdownNow()
    }

    @Test
    fun fullQueueReturnsBusy() {
        val jobs = DownloadJobs(threads = 1, queueCapacity = 1)
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val blocking: () -> Unit = {
            started.countDown()
            release.await(5, TimeUnit.SECONDS)
            Unit
        }
        val a = jobs.ensure("a", blocking)
        assertTrue(a is DownloadJobs.EnsureOutcome.Started)
        assertTrue(started.await(3, TimeUnit.SECONDS))
        val b = jobs.ensure("b", blocking)
        assertTrue(b is DownloadJobs.EnsureOutcome.Started) // queued
        Thread.sleep(150)
        val c = jobs.ensure("c", blocking)
        assertEquals(DownloadJobs.EnsureOutcome.Busy, c)
        release.countDown()
        assertTrue(b.job!!.await(3000))
        jobs.shutdownNow()
    }

    @Test
    fun shutdownNowReleasesWaitersAndRunsCleanup() {
        val jobs = DownloadJobs()
        val dir = Files.createTempDirectory("qtide-jobs-test").toFile()
        val part = File(dir, "x.part")
        val started = CountDownLatch(1)
        val outcome = jobs.ensure("k3") {
            part.writeBytes(ByteArray(10))
            started.countDown()
            try {
                Thread.sleep(60_000)
            } catch (e: InterruptedException) {
                part.delete()
                throw e
            }
        }
        assertTrue(outcome is DownloadJobs.EnsureOutcome.Started)
        assertTrue(started.await(3, TimeUnit.SECONDS))
        jobs.shutdownNow()
        assertTrue(outcome.job!!.await(3000))
        assertTrue(jobs.awaitTermination(2000))
        assertEquals(DownloadJobs.State.FAILED, outcome.job!!.state)
        assertNotNull(outcome.job!!.error)
        assertFalse(part.exists())
        assertTrue(outcome.job!!.error is InterruptedException || outcome.job!!.error is CancellationException)

        // A waiter joining just before shutdown also gets released.
        val jobs2 = DownloadJobs()
        val gate = CountDownLatch(1)
        val job = jobs2.ensure("k4") { gate.await(5, TimeUnit.SECONDS) }.job!!
        jobs2.shutdownNow()
        assertTrue(job.await(3000))
        assertEquals(DownloadJobs.State.FAILED, job.state)
        gate.countDown()
    }
}
