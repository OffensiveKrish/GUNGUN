/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.PlaybackException
import com.gungun.music.LocalPlayerConnection
import com.gungun.music.R
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeoutException

internal enum class PlaybackErrorCategory {
    NO_INTERNET,
    TIMEOUT,
    AGE_RESTRICTED,
    UNAVAILABLE,
    AUDIO_FORMAT,
    GENERIC,
}

@Composable
fun PlaybackError(
    error: PlaybackException,
    retry: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val isOnline by playerConnection.service.connectivityObserver.networkStatus.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val category =
        remember(error, isOnline) {
            classifyPlaybackError(
                isOnline = isOnline,
                errorCode = error.errorCode,
                causeChain = error.causeChain(),
            )
        }

    val iconRes =
        when (category) {
            PlaybackErrorCategory.NO_INTERNET -> R.drawable.offline
            else -> R.drawable.error
        }

    val titleRes =
        when (category) {
            PlaybackErrorCategory.NO_INTERNET -> R.string.error_no_internet_connection
            PlaybackErrorCategory.TIMEOUT -> R.string.error_timeout
            PlaybackErrorCategory.AGE_RESTRICTED,
            PlaybackErrorCategory.UNAVAILABLE,
            PlaybackErrorCategory.AUDIO_FORMAT,
            PlaybackErrorCategory.GENERIC,
            -> R.string.error_playback_failed
        }

    val messageRes =
        when (category) {
            PlaybackErrorCategory.NO_INTERNET -> R.string.error_offline_playback
            PlaybackErrorCategory.TIMEOUT -> R.string.error_connection_timeout
            PlaybackErrorCategory.AGE_RESTRICTED -> R.string.error_explicit_login_recommended
            PlaybackErrorCategory.UNAVAILABLE -> R.string.error_playback_unavailable
            PlaybackErrorCategory.AUDIO_FORMAT -> R.string.error_playback_format
            PlaybackErrorCategory.GENERIC -> R.string.error_playback_generic
        }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = retry,
                shape = RoundedCornerShape(20.dp),
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.replay),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.retry))
            }

            if (canSkipNext) {
                OutlinedButton(
                    onClick = playerConnection::seekToNext,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.skip_next),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.next))
                }
            }
        }
    }
}

internal fun Throwable.causeChain(): List<Throwable> =
    generateSequence(this) { it.cause }.take(8).toList()

internal fun classifyPlaybackError(
    isOnline: Boolean,
    errorCode: Int,
    causeChain: List<Throwable>,
): PlaybackErrorCategory {
    if (!isOnline) {
        return PlaybackErrorCategory.NO_INTERNET
    }

    val messages = causeChain.mapNotNull { it.message?.takeIf(String::isNotBlank) }

    val isNetworkError =
        errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            causeChain.any { it is UnknownHostException || it is ConnectException } ||
            messages.any {
                it.contains("no network connection", ignoreCase = true) ||
                    it.contains("no internet", ignoreCase = true) ||
                    it.contains("unable to resolve host", ignoreCase = true)
            }
    if (isNetworkError) {
        return PlaybackErrorCategory.NO_INTERNET
    }

    val isTimeout =
        errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
            causeChain.any { it is SocketTimeoutException || it is TimeoutException } ||
            messages.any {
                it.contains("timed out", ignoreCase = true) ||
                    it.contains("timeout", ignoreCase = true)
            }
    if (isTimeout) {
        return PlaybackErrorCategory.TIMEOUT
    }

    val isExplicitRestricted =
        messages.any {
            it.contains("confirm your age", ignoreCase = true) ||
                it.contains("age-restricted", ignoreCase = true) ||
                it.contains("LOGIN_REQUIRED", ignoreCase = true) ||
                it.contains("403", ignoreCase = true)
        }
    if (isExplicitRestricted) {
        return PlaybackErrorCategory.AGE_RESTRICTED
    }

    val isUnavailable =
        errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
            errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
            messages.any { msg ->
                (msg.contains("job", ignoreCase = true) &&
                    (msg.contains("cancelled", ignoreCase = true) ||
                        msg.contains("canceled", ignoreCase = true) ||
                        msg.contains("cancellat", ignoreCase = true))) ||
                    msg.contains("unavailable", ignoreCase = true) ||
                    msg.contains("not available", ignoreCase = true)
            }
    if (isUnavailable) {
        return PlaybackErrorCategory.UNAVAILABLE
    }

    if (errorCode in AUDIO_FORMAT_ERROR_CODES) {
        return PlaybackErrorCategory.AUDIO_FORMAT
    }

    return PlaybackErrorCategory.GENERIC
}

private val AUDIO_FORMAT_ERROR_CODES =
    setOf(
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
    )
