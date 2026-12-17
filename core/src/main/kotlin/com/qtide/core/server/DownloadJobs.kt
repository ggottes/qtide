package com.qtide.core.server

import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.CancellationException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Deduplicates in-flight download/decrypt work per cache key. Two callers asking for
 * the same key share one job and wait on its latch; failures release waiters and let
 * the next caller start a fresh job.
 */
class DownloadJobs(
    threads: Int = DEFAULT_THREADS,
    queueCapacity: Int = DEFAULT_QUEUE,
) {
    enum class State { RUNNING, DONE, FAILED }

    class Job internal constructor(val key: String) {
        @Volatile
        var state: State = State.RUNNING
            private set

        @Volatile
        var error: Throwable? = null
            private set

        private val latch = CountDownLatch(1)

        val isDone: Boolean get() = latch.count == 0L

        internal fun finish(state: State, error: Throwable?) {
            this.state = state
            this.error = error
        }

        internal fun release() {
            latch.countDown()
        }

        /** Waits up to [timeoutMs]; true when the job finished (successfully or not). */
        fun await(timeoutMs: Long): Boolean = latch.await(timeoutMs, TimeUnit.MILLISECONDS)

        /** Waits until the job finishes. */
        fun await() = latch.await()
    }

    sealed interface EnsureOutcome {
        val job: Job?

        data class Started(override val job: Job) : EnsureOutcome
        data class Joined(override val job: Job) : EnsureOutcome
        data object Busy : EnsureOutcome {
            override val job: Job? = null
        }
    }

    private val jobs = ConcurrentHashMap<String, Job>()
    private val executor = ThreadPoolExecutor(
        threads,
        threads,
        60L,
        TimeUnit.SECONDS,
        ArrayBlockingQueue(queueCapacity),
        ThreadFactory { r ->
            Thread(r, "qtide-download-${counter.getAndIncrement()}").apply { isDaemon = true }
        },
        ThreadPoolExecutor.AbortPolicy(),
    )

    fun ensure(key: String, work: () -> Unit): EnsureOutcome {
        while (true) {
            val existing = jobs[key]
            if (existing != null) return EnsureOutcome.Joined(existing)
            val job = Job(key)
            if (jobs.putIfAbsent(key, job) != null) continue
            return try {
                executor.execute { runJob(job, work) }
                EnsureOutcome.Started(job)
            } catch (e: RejectedExecutionException) {
                jobs.remove(key, job)
                job.finish(State.FAILED, e)
                job.release()
                EnsureOutcome.Busy
            }
        }
    }

    private fun runJob(job: Job, work: () -> Unit) {
        var error: Throwable? = null
        try {
            work()
        } catch (t: Throwable) {
            error = t
        }
        job.finish(if (error == null) State.DONE else State.FAILED, error)
        jobs.remove(job.key, job)
        job.release()
    }

    /** Cancels queued/running work; every pending waiter is released with a failure. */
    fun shutdownNow() {
        val pending = jobs.values.toList()
        executor.shutdownNow()
        for (job in pending) {
            job.finish(State.FAILED, CancellationException("shutdown"))
            jobs.remove(job.key, job)
            job.release()
        }
    }

    fun activeCount(): Int = executor.activeCount

    fun queueSize(): Int = executor.queue.size

    fun isShutdown(): Boolean = executor.isShutdown

    fun awaitTermination(timeoutMs: Long): Boolean = executor.awaitTermination(timeoutMs, TimeUnit.MILLISECONDS)

    companion object {
        const val DEFAULT_THREADS: Int = 2
        const val DEFAULT_QUEUE: Int = 32
        private val counter = AtomicInteger(1)
    }
}
