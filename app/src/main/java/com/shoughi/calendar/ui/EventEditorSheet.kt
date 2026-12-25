package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.R
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.CalendarInfo
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.ui.PrimaryCalendar

import com.shoughi.calendar.domain.Recurrence
import com.shoughi.calendar.domain.RecurrenceBasis
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Everything an event is, in one place.
 *
 * This is the screen an event is created in and the screen it is changed in: the same fields, the
 * same save. Opening it on an existing event fills every field from that event, which is the thing
 * that was missing - tapping an event used to offer nothing but deleting it.
 *
 * The fields are laid out in the order a person thinks about an appointment: what it is, when it is,
 * where, and then the smaller decisions. The buttons are pinned below the scrolling part, because a
 * save that needs a scroll is a save people miss.
 */
internal data class EventDraft(
    val title: String,
    val start: LocalDateTime,
    val durationMinutes: Int,
    val allDay: Boolean,
    val calendarId: Long,
    val recurrence: Recurrence,
    val recurrenceBasis: RecurrenceBasis,
    val reminders: List<Int>,
    val location: String?,
    val note: String?,
    val url: String?,
    val recurrenceInterval: Int = 1,
    val recurrenceCount: Int? = null,
    val recurrenceWeekday: java.time.DayOfWeek? = null,
    val recurrenceWeekOfMonth: Int? = null,
    val until: LocalDate? = null,
    /** The zone the wall time belongs to, or null when the event travels with the phone. */
    val zone: java.time.ZoneId? = null,
    /** How long the journey takes, in minutes. Zero means he has not said. */
    val travelMinutes: Int = 0,
    /** Who is coming, and what each one answered. */
    val attendees: List<com.shoughi.calendar.domain.Attendees.Person> = emptyList()
)

@Composable
internal fun EventEditorSheet(
    arabic: Boolean,
    calendars: List<CalendarInfo>,
    initial: CalendarEvent?,
    startDate: LocalDate,
    /** Where a new event begins, when it was drawn on the grid rather than opened from the button. */
    startTime: LocalTime = LocalTime.of(9, 0),
    /** How long a new event runs before he changes it. */
    initialDuration: Int = 60,
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
    hijriAdjustment: Int = 0,
    firstDayOfWeek: DayOfWeek = DayOfWeek.SATURDAY,
    onSave: (id: Long?, draft: EventDraft) -> Unit,
    onDelete: (() -> Unit)? = null,
    /** Copy an event that already exists, and leave this one alone. */
    onDuplicate: (() -> Unit)? = null,
    /** Send the event as text: its day, its hours, where it is. */
    onShare: (() -> Unit)? = null,
    /** The shapes he has kept, offered at the top so one tap fills the form. */
    templates: List<com.shoughi.calendar.domain.EventTemplate> = emptyList(),
    /** Keeping this form as a shape to make again. */
    onSaveTemplate: ((com.shoughi.calendar.domain.EventTemplate) -> Unit)? = null,
    /** Writing it as a sentence is still the fastest way for a simple event, so it stays one tap away. */
    onQuickAdd: (() -> Unit)? = null,
    onCancel: () -> Unit
) {
    val defaultStart = remember(initial, startDate, startTime) {
        initial?.start ?: LocalDateTime.of(startDate, startTime)
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var allDay by remember { mutableStateOf(initial?.allDay ?: false) }
    var day by remember { mutableStateOf(defaultStart.toLocalDate()) }
    var startHour by remember { mutableStateOf(defaultStart.hour) }
    var startMinute by remember { mutableStateOf(defaultStart.minute) }
    var durationMinutes by remember { mutableStateOf(initial?.durationMinutes ?: initialDuration) }
    var calendarId by remember {
        mutableStateOf(initial?.calendarId ?: calendars.firstOrNull { it.visible }?.id ?: 1L)
    }
    var recurrence by remember { mutableStateOf(initial?.recurrence ?: Recurrence.NONE) }
    var basis by remember { mutableStateOf(initial?.recurrenceBasis ?: RecurrenceBasis.GREGORIAN) }
    var interval by remember { mutableStateOf(initial?.recurrenceInterval ?: 1) }
    var weekday by remember {
        mutableStateOf(initial?.recurrenceWeekday ?: defaultStart.toLocalDate().dayOfWeek)
    }
    var weekOfMonth by remember { mutableStateOf(initial?.recurrenceWeekOfMonth ?: -1) }
    var endMode by remember {
        mutableStateOf(
            when {
                initial?.recurrenceCount != null -> RepeatEnd.COUNT
                initial?.until != null -> RepeatEnd.DATE
                else -> RepeatEnd.NEVER
            }
        )
    }
    var repeatCount by remember { mutableStateOf(initial?.recurrenceCount ?: 10) }
    var repeatUntil by remember { mutableStateOf(initial?.until) }
    var untilPickerOpen by remember { mutableStateOf(false) }
    var eventZone by remember { mutableStateOf(initial?.zone) }
    var zonePickerOpen by remember { mutableStateOf(false) }
    // Several reminders per event: ten minutes before and an hour before are both reasonable for
    // the same appointment, and the app already schedules every one it is given.
    var reminders by remember { mutableStateOf(initial?.reminders?.toSet() ?: emptySet()) }
    var customReminderOpen by remember { mutableStateOf(false) }
    var customReminder by remember { mutableStateOf(initial?.reminders?.maxOrNull() ?: 240) }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    // How long it takes to get there. The phone can then say when to set off, which is the thing a
    // calendar is actually for on the morning of.
    var travelMinutes by remember { mutableStateOf(initial?.travelMinutes ?: 0) }
    // Who is coming. A record he keeps rather than a message that leaves the phone: there is no
    // server here to invite from, and saying so is better than a button that pretends.
    var attendees by remember { mutableStateOf(initial?.attendees ?: emptyList()) }
    var attendeeDraft by remember { mutableStateOf("") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var url by remember { mutableStateOf(initial?.url ?: "") }
    var pickerOpen by remember { mutableStateOf(false) }
    var titleMissing by remember { mutableStateOf(false) }

    val start = LocalDateTime.of(day, LocalTime.of(startHour, startMinute))
    val end = start.plusMinutes(durationMinutes.toLong())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (templates.isNotEmpty() || onSaveTemplate != null) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    templates.forEach { template ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                // The shape, not the day: the day he is already on stays his.
                                title = template.name
                                titleMissing = false
                                durationMinutes = template.durationMinutes
                                allDay = template.allDay
                                calendarId = template.calendarId
                                reminders = template.reminders.toSet()
                                location = template.location.orEmpty()
                                note = template.note.orEmpty()
                                url = template.url.orEmpty()
                            },
                            label = { Text(template.name) },
                            modifier = Modifier.testTag("editor-template-${template.name}")
                        )
                    }
                    if (onSaveTemplate != null) {
                        androidx.compose.material3.AssistChip(
                            onClick = {
                                val name = title.trim().ifBlank { null } ?: return@AssistChip
                                onSaveTemplate(
                                    com.shoughi.calendar.domain.EventTemplate(
                                        name = name,
                                        durationMinutes = durationMinutes,
                                        allDay = allDay,
                                        calendarId = calendarId,
                                        reminders = reminders.sortedDescending(),
                                        location = location.ifBlank { null },
                                        note = note.ifBlank { null },
                                        url = url.ifBlank { null }
                                    )
                                )
                            },
                            label = { Text(stringResource(R.string.editor_save_template)) },
                            modifier = Modifier.testTag("editor-save-template")
                        )
                    }
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; titleMissing = false },
                modifier = Modifier.fillMaxWidth().testTag("editor-title"),
                placeholder = { Text(stringResource(R.string.editor_title_hint)) },
                isError = titleMissing,
                singleLine = true
            )

            // All day takes the clock away rather than leaving two fields that no longer mean
            // anything.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allDayLabel = stringResource(R.string.editor_all_day)
                Text(
                    text = allDayLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = allDay,
                    onCheckedChange = { allDay = it },
                    // A switch beside its own label still has to carry the label: a reader reaches
                    // the switch on its own and would otherwise say only "on" or "off".
                    modifier = Modifier
                        .testTag("editor-all-day")
                        .semantics { contentDescription = allDayLabel }
                )
            }

            val dateLabel = stringResource(R.string.editor_when)
            SectionLabel(dateLabel)
            // The day, the way the quick sheet shows it: both calendars spelled out, and a tap opens
            // a grid instead of asking him to type a date.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { pickerOpen = !pickerOpen }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("editor-date")
                    // The date is drawn as two lines of text inside the row; the row itself is the
                    // button, so it carries the name as well.
                    .semantics { contentDescription = dateLabel },
                verticalAlignment = Alignment.CenterVertically
            ) {
                val hijriShown = HijriConverter.fromGregorian(day, hijriAdjustment)
                val gregorianLine = DateNames.weekday(day.dayOfWeek, arabic) + " " +
                    DateNames.digits(day.dayOfMonth, arabic) + " " +
                    DateNames.gregorianMonth(day.month, arabic) + " " +
                    DateNames.digits(day.year, arabic)
                val hijriLine = DateNames.digits(hijriShown.day, arabic) + " " +
                    DateNames.hijriMonth(hijriShown.month, arabic) + " " +
                    DateNames.digits(hijriShown.year, arabic)
                val first = if (primaryCalendar == PrimaryCalendar.HIJRI) hijriLine else gregorianLine
                val second = if (primaryCalendar == PrimaryCalendar.HIJRI) gregorianLine else hijriLine
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = first, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = second,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (pickerOpen) {
                HijriDayPicker(
                    selected = day,
                    primary = primaryCalendar,
                    hijriAdjustment = hijriAdjustment,
                    firstDayOfWeek = firstDayOfWeek,
                    arabic = arabic,
                    onPick = { day = it; pickerOpen = false },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
            }

            if (!allDay) {
                ClockRow(
                    label = stringResource(R.string.editor_starts),
                    hour = startHour,
                    minute = startMinute,
                    arabic = arabic,
                    tag = "editor-start",
                    // Five minutes a tap: a whole hour a tap was two taps for a small change, and the
                    // four arrows in a row read as two unrelated controls.
                    onStep = { step ->
                        val moved = LocalDateTime.of(day, LocalTime.of(startHour, startMinute))
                            .plusMinutes(step.toLong())
                        startHour = moved.hour
                        startMinute = moved.minute
                    }
                )
                ClockRow(
                    label = stringResource(R.string.editor_ends),
                    hour = end.hour,
                    minute = end.minute,
                    arabic = arabic,
                    tag = "editor-end",
                    onStep = { step -> durationMinutes = shiftedDuration(start, durationMinutes, step) }
                )
            }

            SectionLabel(stringResource(R.string.editor_calendar))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                calendars.forEach { calendar ->
                    val chosen = calendar.id == calendarId
                    FilterChip(
                        selected = chosen,
                        onClick = { calendarId = calendar.id },
                        label = { Text(calendarLabel(calendar, arabic)) },
                        modifier = Modifier.testTag("editor-calendar-${calendar.id}")
                    )
                }
            }

            val zoneLabel = stringResource(R.string.editor_timezone)
            SectionLabel(zoneLabel)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { zonePickerOpen = true }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .testTag("editor-zone")
                    // A row that opens a picker is a button; the value inside it is a child node, so
                    // without this the row itself is announced as nothing.
                    .semantics { contentDescription = zoneLabel },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = eventZone?.id ?: stringResource(R.string.editor_timezone_device),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = java.time.ZoneId.systemDefault().id,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (zonePickerOpen) {
                ZonePicker(
                    arabic = arabic,
                    selected = eventZone,
                    onPick = { eventZone = it; zonePickerOpen = false },
                    onDismiss = { zonePickerOpen = false }
                )
            }

            SectionLabel(stringResource(R.string.editor_repeat))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Recurrence.NONE to stringResource(R.string.repeat_none),
                    Recurrence.DAILY to stringResource(R.string.repeat_daily),
                    Recurrence.WEEKLY to stringResource(R.string.repeat_weekly),
                    Recurrence.MONTHLY to stringResource(R.string.repeat_monthly),
                    Recurrence.MONTHLY_WEEKDAY to stringResource(R.string.editor_repeat_monthly_weekday),
                    Recurrence.YEARLY to stringResource(R.string.repeat_yearly)
                ).forEach { (rule, label) ->
                    FilterChip(
                        selected = recurrence == rule,
                        onClick = { recurrence = rule },
                        label = { Text(label) },
                        modifier = Modifier.testTag("editor-repeat-${rule.name}")
                    )
                }
            }
            if (recurrence == Recurrence.MONTHLY || recurrence == Recurrence.YEARLY) {
                // Which calendar the repeat counts in: a monthly event on the fifth of a Hijri month
                // is a different day every Gregorian month.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = basis == RecurrenceBasis.GREGORIAN,
                        onClick = { basis = RecurrenceBasis.GREGORIAN },
                        label = {
                            Text(
                                stringResource(
                                    if (recurrence == Recurrence.MONTHLY) R.string.repeat_basis_gregorian_month
                                    else R.string.repeat_basis_gregorian_year
                                )
                            )
                        },
                        modifier = Modifier.testTag("editor-basis-gregorian")
                    )
                    FilterChip(
                        selected = basis == RecurrenceBasis.HIJRI,
                        onClick = { basis = RecurrenceBasis.HIJRI },
                        label = {
                            Text(
                                stringResource(
                                    if (recurrence == Recurrence.MONTHLY) R.string.repeat_basis_hijri_month
                                    else R.string.repeat_basis_hijri_year
                                )
                            )
                        },
                        modifier = Modifier.testTag("editor-basis-hijri")
                    )
                }
            }

            if (recurrence != Recurrence.NONE) {
                // How often: "every two weeks" is one tap more than "every week", not a different
                // kind of repeat.
                StepRow(
                    label = stringResource(everyLabel(recurrence)),
                    value = interval,
                    arabic = arabic,
                    tag = "editor-interval",
                    minimum = 1,
                    maximum = 30,
                    onStep = { interval = it }
                )
            }
            if (recurrence == Recurrence.MONTHLY_WEEKDAY) {
                // "The last Thursday": which day, and which of its turns in the month.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = weekday == day,
                            onClick = { weekday = day },
                            label = { Text(DateNames.weekday(day, arabic, short = true)) },
                            modifier = Modifier.testTag("editor-weekday-${day.value}")
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3, 4, -1).forEach { week ->
                        FilterChip(
                            selected = weekOfMonth == week,
                            onClick = { weekOfMonth = week },
                            label = {
                                Text(
                                    stringResource(
                                        when (week) {
                                            1 -> R.string.editor_week_first
                                            2 -> R.string.editor_week_second
                                            3 -> R.string.editor_week_third
                                            4 -> R.string.editor_week_fourth
                                            else -> R.string.editor_week_last
                                        }
                                    )
                                )
                            },
                            modifier = Modifier.testTag("editor-week-$week")
                        )
                    }
                }
            }
            if (recurrence != Recurrence.NONE) {
                SectionLabel(stringResource(R.string.editor_repeat_ends))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = endMode == RepeatEnd.NEVER,
                        onClick = { endMode = RepeatEnd.NEVER },
                        label = { Text(stringResource(R.string.editor_ends_never)) },
                        modifier = Modifier.testTag("editor-ends-never")
                    )
                    FilterChip(
                        selected = endMode == RepeatEnd.COUNT,
                        onClick = { endMode = RepeatEnd.COUNT },
                        label = { Text(stringResource(R.string.editor_ends_count)) },
                        modifier = Modifier.testTag("editor-ends-count")
                    )
                    FilterChip(
                        selected = endMode == RepeatEnd.DATE,
                        onClick = { endMode = RepeatEnd.DATE; untilPickerOpen = true },
                        label = { Text(stringResource(R.string.editor_ends_date)) },
                        modifier = Modifier.testTag("editor-ends-date")
                    )
                }
                if (endMode == RepeatEnd.COUNT) {
                    StepRow(
                        label = stringResource(R.string.editor_repeat_times),
                        value = repeatCount,
                        arabic = arabic,
                        tag = "editor-repeat-count",
                        minimum = 1,
                        maximum = 99,
                        onStep = { repeatCount = it }
                    )
                }
                if (endMode == RepeatEnd.DATE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { untilPickerOpen = !untilPickerOpen }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .testTag("editor-repeat-until"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = repeatUntil?.let {
                                DateNames.weekday(it.dayOfWeek, arabic) + " " +
                                    DateNames.digits(it.dayOfMonth, arabic) + " " +
                                    DateNames.gregorianMonth(it.month, arabic) + " " +
                                    DateNames.digits(it.year, arabic)
                            } ?: stringResource(R.string.editor_ends_pick),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (untilPickerOpen) {
                        HijriDayPicker(
                            selected = repeatUntil ?: day,
                            primary = primaryCalendar,
                            hijriAdjustment = hijriAdjustment,
                            firstDayOfWeek = firstDayOfWeek,
                            arabic = arabic,
                            onPick = { repeatUntil = it; untilPickerOpen = false },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )
                    }
                }
            }

            SectionLabel(stringResource(R.string.editor_reminder))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = reminders.isEmpty(),
                    onClick = { reminders = emptySet() },
                    label = { Text(stringResource(R.string.editor_no_reminder)) },
                    modifier = Modifier.testTag("editor-reminder-none")
                )
                (listOf(0, 10, 30, 60, 120, 1440) + reminders.filter { it !in listOf(0, 10, 30, 60, 120, 1440) })
                    .sortedDescending()
                    .forEach { minutes ->
                        FilterChip(
                            selected = minutes in reminders,
                            // Tapping one that is on takes it off: a chip is a switch, not a choice.
                            onClick = {
                                reminders = if (minutes in reminders) reminders - minutes
                                else reminders + minutes
                            },
                            label = { Text(reminderLabel(minutes, arabic)) },
                            modifier = Modifier.testTag("editor-reminder-$minutes")
                        )
                    }
                FilterChip(
                    selected = customReminderOpen,
                    onClick = { customReminderOpen = !customReminderOpen },
                    label = { Text(stringResource(R.string.editor_reminder_custom)) },
                    modifier = Modifier.testTag("editor-reminder-custom")
                )
            }
            if (customReminderOpen) {
                // Any number of minutes, in the same shape as the clocks: one minus, one plus, and
                // the chips above pick it up so he sees it among the rest.
                StepRow(
                    label = reminderLabel(customReminder, arabic),
                    value = customReminder / 5,
                    arabic = arabic,
                    tag = "editor-reminder-custom-value",
                    minimum = 1,
                    maximum = 2880,
                    onStep = { steps ->
                        val previous = customReminder
                        customReminder = steps * 5
                        reminders = (reminders - previous) + customReminder
                    }
                )
            }

            SectionLabel(stringResource(R.string.editor_where))
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                modifier = Modifier.fillMaxWidth().testTag("editor-location"),
                placeholder = { Text(stringResource(R.string.quick_add_location)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
            // Only worth asking when there is somewhere to go.
            if (location.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.editor_travel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { travelMinutes = com.shoughi.calendar.domain.TravelTime.next(travelMinutes) },
                        modifier = Modifier.testTag("editor-travel")
                    ) {
                        Text(
                            text = travelLabel(travelMinutes, arabic),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth().testTag("editor-note"),
                placeholder = { Text(stringResource(R.string.quick_add_note)) },
                minLines = 2,
                textStyle = MaterialTheme.typography.bodyMedium
            )

            SectionLabel(stringResource(R.string.editor_attendees))
            OutlinedTextField(
                value = attendeeDraft,
                onValueChange = { attendeeDraft = it },
                modifier = Modifier.fillMaxWidth().testTag("editor-attendee-field"),
                placeholder = { Text(stringResource(R.string.editor_attendee_add)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                trailingIcon = {
                    if (attendeeDraft.isNotBlank()) {
                        TextButton(
                            onClick = {
                                val name = attendeeDraft.trim()
                                if (name.isNotEmpty() && attendees.none { it.name == name }) {
                                    attendees = attendees + com.shoughi.calendar.domain.Attendees.Person(
                                        name,
                                        com.shoughi.calendar.domain.AttendeeStatus.INVITED
                                    )
                                }
                                attendeeDraft = ""
                            },
                            modifier = Modifier.testTag("editor-attendee-add")
                        ) { Text(stringResource(R.string.editor_attendee_confirm)) }
                    }
                }
            )
            // One tap walks the answer: invited, coming, maybe, not coming. The colour says which
            // without a word being read.
            attendees.forEach { person ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            attendees = attendees.map {
                                if (it.name == person.name) it.copy(status = it.status.next()) else it
                            }
                        },
                        modifier = Modifier.testTag("editor-attendee-${person.name}")
                    ) {
                        Text(
                            text = attendeeLabel(person.status),
                            style = MaterialTheme.typography.bodyMedium,
                            color = when (person.status) {
                                com.shoughi.calendar.domain.AttendeeStatus.ACCEPTED -> MaterialTheme.colorScheme.primary
                                com.shoughi.calendar.domain.AttendeeStatus.DECLINED -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = { attendees = attendees.filterNot { it.name == person.name } },
                        modifier = Modifier.testTag("editor-attendee-remove-${person.name}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.editor_attendee_remove),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.fillMaxWidth().testTag("editor-url"),
                placeholder = { Text(stringResource(R.string.editor_url)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
            // The last chip row was being cut in half by the sheet's edge; the scroll now ends below
            // it rather than through it.
            Spacer(Modifier.height(20.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onDelete != null) {
                TextButton(onClick = onDelete, modifier = Modifier.testTag("editor-delete")) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (onDuplicate != null) {
                TextButton(onClick = onDuplicate, modifier = Modifier.testTag("editor-duplicate")) {
                    Text(stringResource(R.string.editor_duplicate))
                }
            }
            if (onShare != null) {
                TextButton(onClick = onShare, modifier = Modifier.testTag("editor-share")) {
                    Text(stringResource(R.string.editor_share))
                }
            }
            if (onQuickAdd != null) {
                TextButton(onClick = onQuickAdd, modifier = Modifier.testTag("editor-quick-add")) {
                    Text(stringResource(R.string.editor_quick_add))
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onCancel, modifier = Modifier.testTag("editor-cancel")) {
                Text(stringResource(R.string.close))
            }
            TextButton(
                onClick = {
                    if (title.isBlank()) {
                        titleMissing = true
                    } else {
                        onSave(
                            initial?.id,
                            EventDraft(
                                title = title.trim(),
                                start = start,
                                durationMinutes = durationMinutes,
                                allDay = allDay,
                                calendarId = calendarId,
                                recurrence = recurrence,
                                recurrenceBasis = basis,
                                reminders = reminders.sortedDescending(),
                                location = location.ifBlank { null },
                                note = note.ifBlank { null },
                                url = url.ifBlank { null },
                                recurrenceInterval = interval,
                                recurrenceCount = if (endMode == RepeatEnd.COUNT) repeatCount else null,
                                recurrenceWeekday =
                                    if (recurrence == Recurrence.MONTHLY_WEEKDAY) weekday else null,
                                recurrenceWeekOfMonth =
                                    if (recurrence == Recurrence.MONTHLY_WEEKDAY) weekOfMonth else null,
                                until = if (endMode == RepeatEnd.DATE) repeatUntil else null,
                                zone = eventZone,
                                travelMinutes = travelMinutes,
                                attendees = attendees
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("editor-save")
            ) {
                Text(
                    text = stringResource(R.string.editor_save),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * The end of an event is a clock, but what is stored is how long it lasts. Moving the end clock moves
 * the duration and never the start: an event that begins at nine and ends at ten still begins at
 * nine after he makes it end at eleven.
 */
private fun shiftedDuration(start: LocalDateTime, current: Int, deltaMinutes: Int): Int {
    val end = start.plusMinutes(current.toLong()).plusMinutes(deltaMinutes.toLong())
    val minutes = Duration.between(start, end).toMinutes().toInt()
    return minutes.coerceAtLeast(5)
}

/** How a repeat ends: never, after a number of occurrences, or on a date. */
private enum class RepeatEnd { NEVER, COUNT, DATE }

/** "كل ٢ أسبوع": the unit is the repeat's own, so the sentence stays short. */
private fun everyLabel(recurrence: Recurrence): Int = when (recurrence) {
    Recurrence.DAILY -> R.string.editor_every_day
    Recurrence.WEEKLY -> R.string.editor_every_week
    Recurrence.MONTHLY, Recurrence.MONTHLY_WEEKDAY -> R.string.editor_every_month
    else -> R.string.editor_every_year
}

/** A labelled number with one minus and one plus, the same shape as the two clocks. */
@Composable
private fun StepRow(
    label: String,
    value: Int,
    arabic: Boolean,
    tag: String,
    minimum: Int,
    maximum: Int,
    onStep: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = { onStep((value - 1).coerceAtLeast(minimum)) },
            modifier = Modifier.testTag("$tag-down")
        ) {
            Text("−", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = DateNames.digits(value, arabic),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("$tag-value")
        )
        IconButton(
            onClick = { onStep((value + 1).coerceAtMost(maximum)) },
            modifier = Modifier.testTag("$tag-up")
        ) {
            Text("+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The answer, in one word: invited, coming, maybe, not coming. */
@Composable
internal fun attendeeLabel(status: com.shoughi.calendar.domain.AttendeeStatus): String = when (status) {
    com.shoughi.calendar.domain.AttendeeStatus.INVITED -> stringResource(R.string.attendee_invited)
    com.shoughi.calendar.domain.AttendeeStatus.ACCEPTED -> stringResource(R.string.attendee_accepted)
    com.shoughi.calendar.domain.AttendeeStatus.MAYBE -> stringResource(R.string.attendee_maybe)
    com.shoughi.calendar.domain.AttendeeStatus.DECLINED -> stringResource(R.string.attendee_declined)
}

/** "بدون" or "٣٠ دقيقة": the travel time in the words the row shows. */
@Composable
internal fun travelLabel(minutes: Int, arabic: Boolean): String = when {
    minutes <= 0 -> stringResource(R.string.editor_travel_none)
    else -> stringResource(R.string.editor_travel_minutes, DateNames.digits(minutes, arabic))
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
    )
}

@Composable
private fun ClockRow(
    label: String,
    hour: Int,
    minute: Int,
    arabic: Boolean,
    tag: String,
    onStep: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { onStep(-5) }, modifier = Modifier.testTag("$tag-down")) {
            Text("−", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = DateNames.clockCompact(hour, minute, arabic),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("$tag-time")
        )
        IconButton(onClick = { onStep(5) }, modifier = Modifier.testTag("$tag-up")) {
            Text("+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The name shown for a calendar: the occasions rows read in the app's language, the rest as typed. */
@Composable
private fun calendarLabel(calendar: CalendarInfo, arabic: Boolean): String = when (calendar.name) {
    com.shoughi.calendar.domain.HijriOccasions.CALENDAR_NAME ->
        stringResource(R.string.occasions_calendar)
    com.shoughi.calendar.domain.NationalOccasions.CALENDAR_NAME ->
        stringResource(R.string.occasions_national)
    else -> calendar.name
}

/** "١٠ دقايق قبل", "ساعة قبل", "يوم قبل" - the same words the reminder chips already use. */
@Composable
private fun reminderLabel(minutes: Int, arabic: Boolean): String = when {
    minutes == 0 -> stringResource(R.string.reminder_at_time)
    minutes == 1440 -> stringResource(R.string.reminder_day_one)
    minutes % 1440 == 0 ->
        stringResource(R.string.editor_days_before, DateNames.digits(minutes / 1440, arabic))
    minutes % 60 == 0 ->
        stringResource(R.string.editor_hours_before, DateNames.digits(minutes / 60, arabic))
    else -> stringResource(R.string.editor_minutes_before, DateNames.digits(minutes, arabic))
}

/**
 * Picking the zone an event belongs to. The phone's own zone is the first choice, because most events
 * are where he is; the rest are searchable by city, which is how people know a zone.
 */
@Composable
private fun ZonePicker(
    arabic: Boolean,
    selected: java.time.ZoneId?,
    onPick: (java.time.ZoneId?) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf("") }
    val zones = remember {
        java.time.ZoneId.getAvailableZoneIds()
            .filter { it.contains('/') && !it.startsWith("SystemV") }
            .sorted()
    }
    val shown = remember(filter) {
        val query = filter.trim().replace(' ', '_')
        if (query.isEmpty()) zones else zones.filter { it.contains(query, ignoreCase = true) }
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("zone-cancel")) {
                Text(stringResource(R.string.close))
            }
        },
        title = { Text(stringResource(R.string.editor_timezone)) },
        text = {
            Column {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    modifier = Modifier.fillMaxWidth().testTag("zone-search"),
                    placeholder = { Text(stringResource(R.string.editor_timezone_search)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onPick(null) }
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                        .testTag("zone-device"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.editor_timezone_device),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(280.dp)
                ) {
                    items(shown) { id ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onPick(java.time.ZoneId.of(id)) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("zone-$id"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = id.replace('_', ' '),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (id == selected?.id) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    )
}
