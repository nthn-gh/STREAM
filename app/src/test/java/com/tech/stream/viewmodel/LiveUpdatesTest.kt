package com.tech.stream.viewmodel

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveUpdatesTest {

    private val events = mutableListOf<String>()
    private val failures = mutableListOf<Throwable>()

    private suspend fun run(
        subscribe: suspend () -> Unit = { events += "subscribe" },
        collect: suspend () -> Unit = { events += "collect" },
        unsubscribe: suspend () -> Unit = { events += "unsubscribe" }
    ) = runLiveUpdates(subscribe, collect, unsubscribe) { failures += it }

    @Test
    fun healthySubscriptionSubscribesCollectsAndUnsubscribes() = runBlocking {
        run()
        assertEquals(listOf("subscribe", "collect", "unsubscribe"), events)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun failedSubscribeIsReportedNotThrown_andStillCleansUp() = runBlocking {
        val boom = IllegalStateException("offline")
        run(subscribe = { throw boom })
        assertEquals(listOf<Throwable>(boom), failures)
        assertEquals(listOf("unsubscribe"), events)
    }

    @Test
    fun failureWhileCollectingIsReportedNotThrown_andStillCleansUp() = runBlocking {
        val boom = RuntimeException("socket dropped")
        run(collect = { throw boom })
        assertEquals(listOf<Throwable>(boom), failures)
        assertEquals(listOf("subscribe", "unsubscribe"), events)
    }

    @Test
    fun failedUnsubscribeIsReportedNotThrown() = runBlocking {
        val boom = RuntimeException("already closed")
        run(unsubscribe = { throw boom })
        assertEquals(listOf<Throwable>(boom), failures)
    }

    @Test
    fun cancellationIsNotSwallowed_andUnsubscribeStillRuns() = runBlocking {
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            run(collect = {
                events += "collecting"
                awaitCancellation()
            })
        }
        yield()
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
        assertEquals(listOf("subscribe", "collecting", "unsubscribe"), events)
        assertTrue("cancellation must not be reported as a failure", failures.isEmpty())
    }
}
