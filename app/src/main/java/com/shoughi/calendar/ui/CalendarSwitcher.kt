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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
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
    onSetSound: (Long, String?) -> Unit = { _, _ -> },
    onAdd: () -> Unit = {},
    /**
     * The calendars on the phone itself. They are shown and switched on and off here, but they are
     * not this app's rows: their colour is the phone's and they cannot be deleted from here.
     */
    deviceCalendars: List<CalendarInfo> = emptyList(),
    onToggleDevice: (Long, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(
            text = stringResource(com.shoughi.calendar.R.string.calendars),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        val tones = rememberCalendarTones()
        calendars.forEach { calendar ->
            // The row's own name, and what its dot does, said once so both controls carry it.
            val shownName = when (calendar.name) {
                com.shoughi.calendar.domain.HijriOccasions.CALENDAR_NAME ->
                    stringResource(com.shoughi.calendar.R.string.occasions_calendar)
                com.shoughi.calendar.domain.NationalOccasions.CALENDAR_NAME ->
                    stringResource(com.shoughi.calendar.R.string.occasions_national)
                else -> calendar.name
            }
            val colourLabel = stringResource(com.shoughi.calendar.R.string.calendar_color) + " " + shownName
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
                        // The dot is a button, so it has to say what pressing it does: a reader
                        // otherwise announces a small empty circle.
                        .semantics {
                            contentDescription = colourLabel
                        }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        // The occasions calendar is stored under its Arabic name, which is the row's
                        // identity; what it says on screen follows the app's language.
                        text = shownName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        // And what it sounds like when it does: the next tone in the phone's list.
                        val tone = tones.firstOrNull { it.uri == calendar.soundUri } ?: tones.first()
                        TextButton(
                            onClick = {
                                val index = tones.indexOfFirst { it.uri == calendar.soundUri }
                                onSetSound(calendar.id, tones[(index + 1) % tones.size].uri)
                            },
                            modifier = Modifier.testTag("calendar-sound-${calendar.id}")
                        ) {
                            Text(
                                text = tone.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Switch(
                    checked = calendar.visible,
                    onCheckedChange = { onToggle(calendar.id) },
                    modifier = Modifier
                        .testTag("calendar-switch-${calendar.id}")
                        // A switch with no name is announced as "switch, on", with nothing saying
                        // which calendar it belongs to.
                        .semantics { contentDescription = shownName }
                )
            }
        }
        if (deviceCalendars.isNotEmpty()) {
            Text(
                text = stringResource(com.shoughi.calendar.R.string.calendars_on_phone),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp)
            )
            deviceCalendars.forEach { calendar ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("device-calendar-row-${calendar.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // The colour is the phone's own, so it is shown and not cycled.
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(calendar.colorArgb))
                    )
                    Text(
                        text = calendar.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = calendar.visible,
                        onCheckedChange = { onToggleDevice(calendar.id, it) },
                        modifier = Modifier
                            .testTag("device-calendar-switch-${calendar.id}")
                            .semantics { contentDescription = calendar.name }
                    )
                }
            }
        }
        TextButton(onClick = onAdd, modifier = Modifier.testTag("add-calendar")) {
            Text(stringResource(com.shoughi.calendar.R.string.calendar_add))
        }
    }
}

/** One choice in the ringtone list: a uri, or null for the phone's own notification sound. */
internal data class CalendarTone(val uri: String?, val title: String)

/**
 * Every tone a calendar can be given: the phone's default, silence, and the notification sounds
 * already on the phone. Cycling rather than a picker dialog keeps it to one tap, and the phone's own
 * list means he hears the same tones everywhere else too.
 */
@Composable
internal fun rememberCalendarTones(): List<CalendarTone> {
    val context = LocalContext.current
    val systemLabel = stringResource(com.shoughi.calendar.R.string.calendar_sound_default)
    val silentLabel = stringResource(com.shoughi.calendar.R.string.calendar_sound_silent)
    return androidx.compose.runtime.remember(context, systemLabel, silentLabel) {
        val tones = mutableListOf(
            CalendarTone(null, systemLabel),
            CalendarTone(com.shoughi.calendar.alarm.ReminderChannels.SILENT, silentLabel)
        )
        // A phone can have no tones, and a cursor can fail; either way the two choices above stand.
        runCatching {
            val manager = android.media.RingtoneManager(context)
            manager.getCursor()?.use { cursor ->
                while (cursor.moveToNext()) {
                    val uri = manager.getRingtoneUri(cursor.position)?.toString() ?: continue
                    val title = cursor.getString(android.media.RingtoneManager.TITLE_COLUMN_INDEX) ?: continue
                    tones.add(CalendarTone(uri, title))
                }
            }
        }
        tones
    }
}
