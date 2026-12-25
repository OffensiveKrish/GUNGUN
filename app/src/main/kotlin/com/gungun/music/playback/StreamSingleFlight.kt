/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.playback

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import java.util.concurrent.ConcurrentHashMap

/**
 * Deduplicates concurrent stream extraction requests for the same key.
 *
 * Launching the underlying fetch on [scope] (instead of the caller's coroutine)
 * ensures a cancelled background prefetch never aborts an active skip waiting on
 * the same track — the active caller simply joins the in-flight request.
 */
internal class StreamSingleFlight<K : Any, V>(
    private val scope: CoroutineScope,
) {
    private val inFlight = ConcurrentHashMap<K, Deferred<Result<V>>>()

    suspend fun getOrFetch(
        key: K,
        fetcher: suspend () -> Result<V>,
    ): Result<V> {
        val deferred =
            inFlight.computeIfAbsent(key) {
                scope.async {
                    try {
                        fetcher()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        Result.failure(e)
                    } finally {
                        inFlight.remove(key)
                    }
                }
            }
        return deferred.await()
    }

    fun isInFlight(key: K): Boolean = inFlight.containsKey(key)

    fun cancelAll() {
        val snapshot = inFlight.values.toList()
        inFlight.clear()
        snapshot.forEach { it.cancel() }
    }
}
