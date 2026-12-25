package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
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
import com.shoughi.calendar.domain.DateNames

/**
 * What the backup file holds, beside what the phone holds now, before a single row is replaced.
 *
 * A restore is the one action in the app that throws away everything and puts something else in its
 * place. He should be able to count the file's contents and compare them with what he has, and to
 * close the window without anything having happened.
 */
@Composable
internal fun RestorePreviewDialog(
    fileCalendars: Int,
    fileEvents: Int,
    phoneCalendars: Int,
    phoneEvents: Int,
    arabic: Boolean = true,
    onRestore: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.testTag("restore-preview"),
        title = {
            Text(
                text = stringResource(R.string.restore_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(
                        R.string.restore_file_line,
                        DateNames.digits(fileCalendars, arabic),
                        DateNames.digits(fileEvents, arabic)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("restore-file-line")
                )
                Text(
                    text = stringResource(
                        R.string.restore_phone_line,
                        DateNames.digits(phoneCalendars, arabic),
                        DateNames.digits(phoneEvents, arabic)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp).testTag("restore-phone-line")
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onRestore, modifier = Modifier.testTag("restore-confirm")) {
                Text(stringResource(R.string.restore_confirm), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, modifier = Modifier.testTag("restore-cancel")) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
