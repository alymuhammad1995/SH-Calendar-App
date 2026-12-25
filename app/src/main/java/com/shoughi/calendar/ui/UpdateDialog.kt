package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.R

/**
 * The one window the update check speaks through, wherever it is opened from: the app starting, or
 * the row in settings he pressed himself.
 *
 * It has exactly two answers, and neither of them forgets the finding: "update now" downloads and
 * hands the file to the installer, "later" closes the window and the offer stands until the update
 * is installed. It does not close when he taps outside it - a window that disappears under a stray
 * finger reads as the app having changed its mind - and while a download runs it stays with its
 * progress and cannot be answered at all.
 */
@Composable
internal fun UpdateDialog(
    version: String,
    /** 0..100 while downloading, null when no download is running. */
    progress: Int?,
    /** What to say when the check itself did not get through, or was refused. */
    notice: String? = null,
    /** Whether the percentage is written in Arabic-Indic digits, as the rest of the screen is. */
    arabic: Boolean = true,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit
) {
    val downloading = progress != null
    AlertDialog(
        onDismissRequest = { if (!downloading) onLater() },
        modifier = Modifier.testTag("update-dialog"),
        title = {
            Text(
                text = if (version.isNotBlank()) {
                    stringResource(R.string.update_title, version)
                } else {
                    stringResource(R.string.update_check_title)
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = notice ?: if (downloading) {
                        stringResource(R.string.update_downloading)
                    } else {
                        stringResource(R.string.update_message)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (downloading) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (progress ?: 0) / 100f },
                        modifier = Modifier.fillMaxWidth().testTag("update-progress")
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = com.shoughi.calendar.domain.DateNames.digits(progress ?: 0, arabic) + "%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (!downloading && version.isNotBlank()) {
                TextButton(
                    onClick = onUpdateNow,
                    modifier = Modifier.testTag("update-now")
                ) {
                    Text(stringResource(R.string.update_now), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (!downloading) {
                TextButton(onClick = onLater, modifier = Modifier.testTag("update-later")) {
                    Text(stringResource(R.string.update_later))
                }
            }
        }
    )
}
