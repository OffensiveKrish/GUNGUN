package com.gungun.music.ui.component

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gungun.music.R

/**
 * Cast / Audio Output selector button for FOSS builds.
 * Opens the system Media Output panel when supported, falling back to Android Cast or Bluetooth settings.
 */
@Composable
fun CastButton(
    modifier: Modifier = Modifier,
    tintColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val context = LocalContext.current
    val fallbackText = stringResource(R.string.no_cast_device_selector)

    IconButton(
        onClick = {
            val candidates =
                listOf(
                    Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                        putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                    Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            val launched =
                candidates.any { intent ->
                    runCatching {
                        context.startActivity(intent)
                        true
                    }.getOrDefault(false)
                }
            if (!launched) {
                Toast.makeText(context, fallbackText, Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier.size(48.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.cast),
            contentDescription = stringResource(R.string.google_cast),
            tint = tintColor,
            modifier = Modifier.size(23.dp),
        )
    }
}
