/*
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.player

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class PlaybackErrorTest {
    @Test
    fun `cause chain keeps each nested playback failure`() {
        val rootCause = EOFException("stream ended")
        val sourceCause = IOException("read failed", rootCause)
        val error = IllegalStateException("playback failed", sourceCause)

        assertEquals(
            listOf(error, sourceCause, rootCause),
            error.causeChain(),
        )
    }

    @Test
    fun `offline state classifies as no internet regardless of error details`() {
        val error = IllegalStateException("This track is unavailable")

        assertEquals(
            PlaybackErrorCategory.NO_INTERNET,
            classifyPlaybackError(
                isOnline = false,
                errorCode = PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                causeChain = error.causeChain(),
            ),
        )
    }

    @Test
    fun `nested network message classifies as no internet even when online`() {
        val rootCause = UnknownHostException("Unable to resolve host")
        val error = IllegalStateException("Unexpected PlaybackException: No network connection", rootCause)

        assertEquals(
            PlaybackErrorCategory.NO_INTERNET,
            classifyPlaybackError(
                isOnline = true,
                errorCode = PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                causeChain = error.causeChain(),
            ),
        )
    }

    @Test
    fun `timeout exception classifies as timeout`() {
        val error = IOException("Source error", SocketTimeoutException("Read timed out"))

        assertEquals(
            PlaybackErrorCategory.TIMEOUT,
            classifyPlaybackError(
                isOnline = true,
                errorCode = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                causeChain = error.causeChain(),
            ),
        )
    }

    @Test
    fun `age restricted message classifies as age restricted`() {
        val error = IllegalStateException("LOGIN_REQUIRED: Please confirm your age")

        assertEquals(
            PlaybackErrorCategory.AGE_RESTRICTED,
            classifyPlaybackError(
                isOnline = true,
                errorCode = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                causeChain = error.causeChain(),
            ),
        )
    }

    @Test
    fun `cancelled job or unavailable track classifies as unavailable`() {
        val error = IllegalStateException("Job was cancelled")

        assertEquals(
            PlaybackErrorCategory.UNAVAILABLE,
            classifyPlaybackError(
                isOnline = true,
                errorCode = PlaybackException.ERROR_CODE_REMOTE_ERROR,
                causeChain = error.causeChain(),
            ),
        )
    }

    @Test
    fun `audio decoder error classifies as audio format`() {
        val error = IllegalStateException("Decoder init failed")

        assertEquals(
            PlaybackErrorCategory.AUDIO_FORMAT,
            classifyPlaybackError(
                isOnline = true,
                errorCode = PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                causeChain = error.causeChain(),
            ),
        )
    }

    @Test
    fun `unrecognized error classifies as generic`() {
        val error = IllegalStateException("Unexpected internal error")

        assertEquals(
            PlaybackErrorCategory.GENERIC,
            classifyPlaybackError(
                isOnline = true,
                errorCode = PlaybackException.ERROR_CODE_UNSPECIFIED,
                causeChain = error.causeChain(),
            ),
        )
    }
}
