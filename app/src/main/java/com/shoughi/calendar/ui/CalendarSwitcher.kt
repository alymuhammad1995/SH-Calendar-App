package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.domain.CalendarInfo

/**
 * The calendars, each with its colour and a switch. Turning one off hides its events everywhere
 * without deleting anything; tapping the colour walks it through the palette.
 */
@Composable
fun CalendarSwitcher(
    calendars: List<CalendarInfo>,
    arabic: Boolean = true,
    onToggle: (Long) -> Unit = {},
    onCycleColor: (Long) -> Unit = {},
    onCycleReminder: (Long) -> Unit = {},
    onAdd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(
            text = stringResource(com.shoughi.calendar.R.string.calendars),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        calendars.forEach { calendar ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag("calendar-row-${calendar.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(calendar.colorArgb))
                        .testTag("calendar-color-${calendar.id}")
                        .clickable { onCycleColor(calendar.id) }
                )
                Text(
                    // The occasions calendar is stored under its Arabic name, which is the row's
                    // identity; what it says on screen follows the app's language.
                    text = when (calendar.name) {
                        com.shoughi.calendar.domain.HijriOccasions.CALENDAR_NAME ->
                            androidx.compose.ui.res.stringResource(com.shoughi.calendar.R.string.occasions_calendar)
                        com.shoughi.calendar.domain.NationalOccasions.CALENDAR_NAME ->
                            androidx.compose.ui.res.stringResource(com.shoughi.calendar.R.string.occasions_national)
                        else -> calendar.name
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // How a new event in this calendar reminds, the way Google sets it per calendar.
                TextButton(
                    onClick = { onCycleReminder(calendar.id) },
                    modifier = Modifier.testTag("calendar-reminder-${calendar.id}")
                ) {
                    Text(
                        text = reminderChipLabel(calendar.defaultReminderMinutes, arabic),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Switch(
                    checked = calendar.visible,
                    onCheckedChange = { onToggle(calendar.id) },
                    modifier = Modifier.testTag("calendar-switch-${calendar.id}")
                )
            }
        }
        TextButton(onClick = onAdd, modifier = Modifier.testTag("add-calendar")) {
            Text(stringResource(com.shoughi.calendar.R.string.calendar_add))
        }
    }
}

