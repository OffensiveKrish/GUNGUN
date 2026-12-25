/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class StreamSingleFlightTest {
    @Test
    fun deduplicatesConcurrentRequestsForSameKey() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val singleFlight = StreamSingleFlight<String, String>(scope)
            val fetchCount = AtomicInteger(0)

            val first = async {
                singleFlight.getOrFetch("track_1|AUTO") {
                    fetchCount.incrementAndGet()
                    delay(120)
                    Result.success("https://example.com/1")
                }
            }
            val second = async {
                singleFlight.getOrFetch("track_1|AUTO") {
                    fetchCount.incrementAndGet()
                    delay(120)
                    Result.success("https://example.com/1")
                }
            }

            assertEquals("https://example.com/1", first.await().getOrThrow())
            assertEquals("https://example.com/1", second.await().getOrThrow())
            assertEquals(1, fetchCount.get())
            assertFalse(singleFlight.isInFlight("track_1|AUTO"))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun cancelledPrefetchDoesNotAbortActiveWaiter() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val singleFlight = StreamSingleFlight<String, String>(scope)
            val fetchCount = AtomicInteger(0)

            val prefetch = launch {
                singleFlight.getOrFetch("track_2|HIGH") {
                    fetchCount.incrementAndGet()
                    delay(150)
                    Result.success("https://example.com/2")
                }
            }
            delay(30)
            val active = async {
                singleFlight.getOrFetch("track_2|HIGH") {
                    fetchCount.incrementAndGet()
                    Result.success("should-not-run")
                }
            }
            delay(20)
            prefetch.cancel()

            assertEquals("https://example.com/2", active.await().getOrThrow())
            assertEquals(1, fetchCount.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun failedRequestIsRemovedSoNextAttemptRetries() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val singleFlight = StreamSingleFlight<String, String>(scope)
            val attempts = AtomicInteger(0)

            val first = singleFlight.getOrFetch("track_3|LOW") {
                attempts.incrementAndGet()
                Result.failure(IllegalStateException("network blip"))
            }
            assertTrue(first.isFailure)

            val second = singleFlight.getOrFetch("track_3|LOW") {
                attempts.incrementAndGet()
                Result.success("https://example.com/3")
            }
            assertEquals("https://example.com/3", second.getOrThrow())
            assertEquals(2, attempts.get())
        } finally {
            scope.cancel()
        }
    }
}
