package com.shoughi.calendar.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.CalendarFilter
import com.shoughi.calendar.domain.CalendarInfo
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.ui.theme.ThemeSettings
import com.shoughi.calendar.data.occurrences
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import com.shoughi.calendar.domain.HijriDate

/** Month, week and day in one screen, with the quick-add sheet and the single add button. */
/**
 * The Hijri occasions as events on the grid. They are computed rather than stored, so they follow the
 * sighting shift for free, and their names follow the app's language with everything else.
 */
internal fun hijriOccasionEvents(
    rangeStart: LocalDate,
    rangeEnd: LocalDate,
    row: CalendarInfo?,
    arabic: Boolean,
    hijriAdjustment: Int
): List<CalendarEvent> {
    if (row == null || !row.visible) return emptyList()
    return com.shoughi.calendar.domain.HijriOccasions
        .between(rangeStart, rangeEnd, hijriAdjustment)
        .mapIndexed { index, (occasion, date) ->
            CalendarEvent(
                id = -(index + 1L),
                title = occasion.name(arabic),
                start = date.atStartOfDay(),
                allDay = true,
                reminders = emptyList(),
                calendarId = row.id
            )
        }
}

/**
 * The national occasions as events on the grid, on their own calendar row.
 *
 * They are computed from the Gregorian day, so they need no year table and no sighting adjustment:
 * the twenty-fifth of January is the twenty-fifth of January.
 */
internal fun nationalOccasionEvents(
    rangeStart: LocalDate,
    rangeEnd: LocalDate,
    row: CalendarInfo?,
    arabic: Boolean
): List<CalendarEvent> {
    if (row == null || !row.visible) return emptyList()
    return com.shoughi.calendar.domain.NationalOccasions
        .between(rangeStart, rangeEnd)
        .mapIndexed { index, (occasion, date) ->
            CalendarEvent(
                // A thousand below the Hijri ids, so the two sets can never collide.
                id = -(1000L + index),
                title = occasion.name(arabic),
                start = date.atStartOfDay(),
                allDay = true,
                reminders = emptyList(),
                calendarId = row.id
            )
        }
}

/**
 * Deleting an event asks once, and a repeating event asks which ones. The choices are stacked rather
 * than put in one row: three buttons in a row put the third one off the edge of a 320dp phone, and in
 * English their labels are longer still.
 */
@Composable
internal fun DeleteEventDialog(
    title: String,
    repeating: Boolean,
    onThisOnly: () -> Unit,
    onThisAndFollowing: () -> Unit,
    onAll: () -> Unit,
    onCancel: () -> Unit
) {
    // The words are read here, in the screen's own composition, and handed to the dialog as text:
    // a dialog opens in a window of its own whose context is the activity's, so a string read inside
    // it comes back in the phone's language rather than the app's.
    val question = androidx.compose.ui.res.stringResource(
        if (repeating) com.shoughi.calendar.R.string.delete_repeating_question
        else com.shoughi.calendar.R.string.delete_confirm
    )
    val thisOnlyLabel = androidx.compose.ui.res.stringResource(R.string.delete_this_only)
    val thisAndFollowingLabel = androidx.compose.ui.res.stringResource(R.string.delete_this_and_following)
    val allLabel = androidx.compose.ui.res.stringResource(R.string.delete_all)
    val deleteLabel = androidx.compose.ui.res.stringResource(R.string.delete)
    val cancelLabel = androidx.compose.ui.res.stringResource(R.string.cancel)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column {
                Text(text = question)
                if (repeating) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        TextButton(
                            onClick = onThisOnly,
                            modifier = Modifier.fillMaxWidth().testTag("delete-this-only")
                        ) {
                            Text(thisOnlyLabel)
                        }
                        TextButton(
                            onClick = onThisAndFollowing,
                            modifier = Modifier.fillMaxWidth().testTag("delete-this-and-following")
                        ) {
                            Text(thisAndFollowingLabel)
                        }
                        TextButton(
                            onClick = onAll,
                            modifier = Modifier.fillMaxWidth().testTag("delete-all")
                        ) {
                            Text(allLabel)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (repeating) {
                TextButton(onClick = onCancel) {
                    Text(cancelLabel)
                }
            } else {
                TextButton(onClick = onAll, modifier = Modifier.testTag("delete-one")) {
                    Text(deleteLabel)
                }
            }
        },
        dismissButton = {
            if (repeating) {
                null
            } else {
                TextButton(onClick = onCancel) {
                    Text(cancelLabel)
                }
            }
        }
    )
}

/** Which sheet is showing: one at a time, chosen rather than stacked. */
private enum class CalendarSheet { NONE, EDITOR, QUICK }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: MonthViewModel = viewModel(),
    arabic: Boolean = true
) {
    val context = LocalContext.current
    val events by viewModel.events.collectAsStateWithLifecycle()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    var showCalendars by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showTasks by remember { mutableStateOf(false) }
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val taskLists by viewModel.taskLists.collectAsStateWithLifecycle()
    // Which list the tasks screen is showing: null means all of them.
    var selectedTaskList by remember { mutableStateOf<String?>(null) }
    // The home screen widget shows the same events; it is refreshed whenever they change.
    androidx.compose.runtime.LaunchedEffect(events) {
        com.shoughi.calendar.widget.CalendarWidgets.refreshAll(context)
    }
    // A hidden calendar hides its events everywhere; before the calendars have loaded, everything
    // shows rather than nothing.
    val visibleEvents = remember(events, calendars) {
        if (calendars.isEmpty()) events else events.filter { event ->
            calendars.any { it.id == event.calendarId && it.visible }
        }
    }
    // The screen the app opens on is his to choose; the month is what it opens on until he does.
    var mode by rememberSaveable { mutableIntStateOf(DefaultScreenSetting.get(context)) }
    // One sheet at a time, chosen rather than stacked: two sheets in the same screen are two
    // windows, and handing over from one to the other left the second invisible.
    var sheet by remember { mutableStateOf(CalendarSheet.NONE) }
    // The editor is the way an event is made and the way it is changed: null means a new one, an id
    // means that event, filled in.
    var editorFor by remember { mutableStateOf<Long?>(null) }
    // A new event drawn on the grid: where the drag began and how long it ran.
    var newEventAt by remember { mutableStateOf<Pair<java.time.LocalDateTime, Int>?>(null) }

    // ---- the update check -------------------------------------------------------------------
    // It runs on every open, with no schedule behind it and nothing to press. What it finds is put
    // in front of him in one small window; what it cannot find out is said plainly rather than
    // shown as "you are up to date", which is a claim the app has not earned.
    var updateRelease by remember { mutableStateOf<com.shoughi.calendar.domain.UpdateVersion.Release?>(null) }
    var updateProgress by remember { mutableStateOf<Int?>(null) }
    var updateNotice by remember { mutableStateOf<String?>(null) }
    var updateOpen by remember { mutableStateOf(false) }

    suspend fun offerUpdate() {
        val answer = com.shoughi.calendar.data.UpdateChecker.check(
            com.shoughi.calendar.data.UpdateChecker.versionName(context)
        )
        if (answer.release != null) {
            updateRelease = answer.release
            updateNotice = null
            updateOpen = true
            com.shoughi.calendar.data.UpdateInstaller.notify(
                context,
                answer.release.version,
                context.getString(R.string.update_new_notification)
            ) {}
        } else {
            updateRelease = null
            updateNotice = when (answer.status) {
                com.shoughi.calendar.data.UpdateChecker.RATE_LIMITED -> context.getString(R.string.update_rate_limited)
                com.shoughi.calendar.data.UpdateChecker.UNREACHABLE -> context.getString(R.string.update_unreachable)
                else -> context.getString(R.string.update_latest)
            }
            updateOpen = true
        }
    }

    // Birthdays are read once when the app opens: a birthday added to the phone then shows up here
    // without anyone pressing anything.
    LaunchedEffect(Unit) {
        viewModel.refreshBirthdays()
    }

    // The line in the shade is rewritten whenever the app is opened: an event added since yesterday
    // is in it, and an event that has passed is not.
    LaunchedEffect(Unit) {
        com.shoughi.calendar.alarm.TodayNotification.refresh(context)
    }

    LaunchedEffect(Unit) {
        val answer = com.shoughi.calendar.data.UpdateChecker.onOpen(
            context,
            com.shoughi.calendar.data.UpdateChecker.versionName(context)
        )
        val release = answer.release
        if (release != null) {
            updateRelease = release
            updateNotice = null
            updateOpen = true
            com.shoughi.calendar.data.UpdateInstaller.notify(
                context,
                release.version,
                context.getString(R.string.update_new_notification)
            ) {}
        }
    }
    // Fully expanded from the moment it opens. At half height the sheet grew under the thumb the
    // first time anything scrolled, which moves every button a person is about to press.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // How far ahead the agenda has been asked to reach. It grows as he scrolls, so the list has no
    // end at the year boundary the way a fixed window did.
    var agendaDays by rememberSaveable { mutableIntStateOf(60) }
    val yearStart = viewModel.visibleMonth.atDay(1).withDayOfYear(1)
    val rangeStart = yearStart.minusDays(7)
    val rangeEnd = yearStart.plusYears(1).minusDays(1).plusDays(7)
    // The agenda draws from today forward, so its events have to be expanded that far too.
    val agendaEnd = java.time.LocalDate.now().plusDays(agendaDays.toLong() + 7)
    val expandedEnd = if (mode == 4 && agendaEnd.isAfter(rangeEnd)) agendaEnd else rangeEnd
    // The Hijri occasions are computed, not stored: they are dates the converter knows, so they
    // follow the sighting shift for free. They carry the occasions calendar's own row, which means
    // hiding that calendar hides them like any other event.
    val occasionEvents = remember(rangeStart, rangeEnd, calendars, viewModel.hijriAdjustment, arabic) {
        val row = calendars.firstOrNull { it.name == com.shoughi.calendar.domain.HijriOccasions.CALENDAR_NAME }
        hijriOccasionEvents(rangeStart, rangeEnd, row, arabic, viewModel.hijriAdjustment)
    }
    val nationalEvents = remember(rangeStart, rangeEnd, calendars, arabic) {
        val row = calendars.firstOrNull { it.name == com.shoughi.calendar.domain.NationalOccasions.CALENDAR_NAME }
        nationalOccasionEvents(rangeStart, rangeEnd, row, arabic)
    }
    // The phone's own calendars, read and never written. They are events like any other on screen,
    // with negative ids so nothing can mistake one for a row this app owns.
    val deviceOn = remember { DeviceCalendarSetting.get(context) }
    var deviceEvents by remember { mutableStateOf<List<com.shoughi.calendar.data.CalendarEvent>>(emptyList()) }
    var deviceCalendars by remember { mutableStateOf<List<CalendarInfo>>(emptyList()) }
    // Bumped when he switches one of the phone's calendars, so the events are read again.
    var deviceRevision by remember { mutableIntStateOf(0) }
    // Whether the invitations he said no to are drawn. Shown until he says otherwise.
    var declinedShown by remember { mutableStateOf(DeviceCalendarSetting.declinedShown(context)) }
    LaunchedEffect(deviceOn, deviceRevision) {
        deviceCalendars = if (!deviceOn || !com.shoughi.calendar.data.DeviceCalendarReader.allowed(context)) {
            emptyList()
        } else {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val hiddenCalendars = DeviceCalendarSetting.hidden(context)
                com.shoughi.calendar.data.DeviceCalendarReader.calendars(context).map { device ->
                    CalendarInfo(
                        // Negative, so a phone calendar can never be mistaken for one of his own.
                        id = -device.id,
                        name = device.name,
                        colorArgb = device.colorArgb,
                        visible = device.id !in hiddenCalendars
                    )
                }
            }
        }
    }
    LaunchedEffect(deviceOn, deviceRevision, declinedShown, rangeStart, expandedEnd, viewModel.visibleMonth) {
        deviceEvents = if (!deviceOn || !com.shoughi.calendar.data.DeviceCalendarReader.allowed(context)) {
            emptyList()
        } else {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val hiddenCalendars = DeviceCalendarSetting.hidden(context)
                com.shoughi.calendar.data.DeviceCalendarReader
                    .events(context, rangeStart, expandedEnd)
                    .filter { it.calendarId !in hiddenCalendars }
                    .filter { declinedShown || !it.declined }
                    .map { device ->
                        com.shoughi.calendar.data.CalendarEvent(
                            id = -device.id,
                            title = device.title,
                            start = device.start,
                            durationMinutes = device.durationMinutes,
                            allDay = device.allDay,
                            note = device.note,
                            location = device.location,
                            reminders = emptyList(),
                            calendarId = -device.calendarId,
                            colorArgb = device.colorArgb
                        )
                    }
            }
        }
    }

    val eventsWithOccasions = remember(visibleEvents, occasionEvents, nationalEvents, deviceEvents) {
        val computed = occasionEvents + nationalEvents
        visibleEvents + computed.filter { occasion ->
            visibleEvents.none { it.start.toLocalDate() == occasion.start.toLocalDate() && it.title == occasion.title }
        } + deviceEvents
    }
    val expanded = remember(eventsWithOccasions, rangeStart, expandedEnd) {
        val deviceZone = java.time.ZoneId.systemDefault()
        val adjustment = HijriAdjustmentSetting.get(context)
        eventsWithOccasions.flatMap { event ->
            // An event with its own zone repeats on that zone's clock, not on this one.
            event.occurrences(rangeStart, expandedEnd, deviceZone, adjustment)
                .map { occurrence -> event.copy(start = occurrence) }
        }
    }
    val eventsByDate = remember(expanded) {
        // A whole-day event that runs over several days belongs to every day it covers, not only
        // to the day it began on: a week away is a week on the calendar.
        val map = mutableMapOf<LocalDate, MutableList<com.shoughi.calendar.data.CalendarEvent>>()
        expanded.forEach { event ->
            val first = event.start.toLocalDate()
            val last = com.shoughi.calendar.domain.MonthSpans.lastDay(
                first, event.durationMinutes, event.allDay
            )
            var day = first
            while (!day.isAfter(last)) {
                map.getOrPut(day) { mutableListOf() }.add(event)
                day = day.plusDays(1)
            }
        }
        map
    }
    val calendarInfos = calendars
    val flatEvents = remember(expanded, calendars) {
        expanded.map {
            EventRef(
                id = it.id,
                title = it.title,
                start = it.start,
                durationMinutes = it.durationMinutes,
                allDay = it.allDay,
                location = it.location,
                note = it.note,
                colorArgb = CalendarFilter.colorOf(it, calendars),
                calendarId = it.calendarId,
                zone = it.zone?.id
            )
        }
    }
    val selected = viewModel.selectedDate
    // A tap he can feel: one for kept, a heavier one for gone, a tick for another day.
    val haptics = rememberHaptics()
    var pendingDelete by remember { mutableStateOf<Pair<Long, LocalDate>?>(null) }
    var jumpOpen by remember { mutableStateOf(false) }
    // The shapes he has kept, read once and updated when he saves one.
    var templates by remember {
        mutableStateOf(com.shoughi.calendar.domain.EventTemplates.get(context))
    }
    // Deleting is a tap and a mistake; the event waits in the shade for a few seconds so it can be
    // taken back, which is kinder than asking "are you sure" before every delete.
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val deletedEvent by viewModel.deleted.collectAsStateWithLifecycle()
    val undoWord = stringResource(R.string.undo)
    val deletedWord = stringResource(R.string.delete_done)
    LaunchedEffect(deletedEvent) {
        val gone = deletedEvent ?: return@LaunchedEffect
        val answer = snackbar.showSnackbar(
            message = deletedWord + " " + gone.title,
            actionLabel = undoWord,
            duration = androidx.compose.material3.SnackbarDuration.Short
        )
        if (answer == androidx.compose.material3.SnackbarResult.ActionPerformed) {
            viewModel.undoDelete()
        } else {
            viewModel.clearDeleted()
        }
    }

    Scaffold(
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            // The year page has no add button. A floating button over a twelve month grid covers two
            // or three dates wherever it sits, and "add an event" has no meaning on a page that does
            // not select a day. Every other view keeps it.
            if (mode != 3) {
                FloatingActionButton(
                    onClick = { editorFor = null; sheet = CalendarSheet.EDITOR },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("add-event-fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    ) { padding ->
        CalendarScreenContent(
            mode = mode,
            month = viewModel.visibleMonth,
            selectedDate = selected,
            firstDayOfWeek = viewModel.firstDayOfWeek,
            density = viewModel.monthDensity,
            eventsByDate = eventsByDate,
            tasksByDate = remember(tasks) { tasks.filter { it.dueDate != null }.groupBy { it.dueDate!! } },
            flatEvents = flatEvents,
            today = LocalDate.now(),
            arabic = arabic,
            hijriAdjustment = viewModel.hijriAdjustment,
            primaryCalendar = viewModel.primaryCalendar,
            hijriMonthAnchor = viewModel.visibleHijriMonth,
            onModeChange = { mode = it },
            onOpenCalendars = { showCalendars = true },
            onOpenSearch = { showSearch = true },
            onOpenSettings = { showSettings = true },
            onOpenTasks = { showTasks = true },
            calendars = calendarInfos,
            onPrevious = viewModel::previousMonth,
            onNext = viewModel::nextMonth,
            onToday = viewModel::goToToday,
            onSelect = { if (it != selected) haptics.moved(); viewModel.select(it) },
            onEventClick = { id, _ ->
                // An event read from the phone's own calendar is not ours to edit: it lives in the
                // app that owns it, and opening this editor would offer a save that changes nothing.
                if (id > 0) {
                    editorFor = id
                    sheet = CalendarSheet.EDITOR
                }
            },
            onEventTimeChanged = { id, start, duration -> viewModel.changeEventTime(id, start, duration) },
            showWeekNumbers = WeekNumbersSetting.get(context),
            onPrintMonth = {
                CalendarPrint.printMonth(
                    context = context,
                    month = viewModel.visibleMonth,
                    firstDayOfWeek = viewModel.firstDayOfWeek,
                    eventsByDate = eventsByDate,
                    arabic = arabic,
                    hijriAdjustment = viewModel.hijriAdjustment,
                    primaryCalendar = viewModel.primaryCalendar,
                    jobName = "SH-Calendar"
                )
            },
            onPrintAgenda = {
                CalendarPrint.printAgenda(
                    context = context,
                    events = flatEvents,
                    from = LocalDate.now(),
                    to = LocalDate.now().plusDays(agendaDays.toLong()),
                    arabic = arabic,
                    hijriAdjustment = viewModel.hijriAdjustment,
                    primaryCalendar = viewModel.primaryCalendar,
                    jobName = "SH-Calendar-agenda"
                )
            },
            onJumpToDate = { jumpOpen = true },
            agendaDays = agendaDays,
            onAgendaExtend = { agendaDays += 60 },
            onCreateRange = { start, duration ->
                // Drawing on empty space is the fastest way to a time he already knows: the editor
                // opens on that slot with that length, and he only has to name it.
                newEventAt = start to duration
                editorFor = null
                sheet = CalendarSheet.EDITOR
            },
            onSelectDay = { haptics.moved(); viewModel.select(it); mode = 2 },
            onPreviousWeek = { haptics.moved(); viewModel.shiftWeek(-1) },
            onNextWeek = { haptics.moved(); viewModel.shiftWeek(1) },
            onPreviousDay = { haptics.moved(); viewModel.shiftDay(-1) },
            onNextDay = { haptics.moved(); viewModel.shiftDay(1) },
            hijriYearAnchor = viewModel.visibleHijriYear,
            onPreviousYear = { viewModel.shiftYear(-1) },
            onNextYear = { viewModel.shiftYear(1) },
            onSelectMonth = { viewModel.select(it.atDay(1)); mode = 0 },
            onAdd = { editorFor = null; sheet = CalendarSheet.EDITOR },
            modifier = Modifier.padding(padding)
        )
    }

    if (jumpOpen) {
        JumpToDateDialog(
            hijriPrimary = viewModel.primaryCalendar == PrimaryCalendar.HIJRI,
            hijriAdjustment = viewModel.hijriAdjustment,
            arabic = arabic,
            current = viewModel.visibleMonth,
            onPickGregorian = { month ->
                viewModel.jumpToMonth(month)
                jumpOpen = false
            },
            onPickHijri = { year, month ->
                viewModel.jumpToHijriMonth(year, month)
                jumpOpen = false
            },
            onDismiss = { jumpOpen = false }
        )
    }

    pendingDelete?.let { (id, date) ->
        val event = events.firstOrNull { it.id == id }
        DeleteEventDialog(
            title = event?.title ?: "",
            repeating = event?.recurrence != null &&
                event.recurrence != com.shoughi.calendar.domain.Recurrence.NONE,
            onThisOnly = { viewModel.skipOccurrence(id, date); pendingDelete = null; haptics.deleted() },
            onThisAndFollowing = { viewModel.splitSeries(id, date); pendingDelete = null; haptics.deleted() },
            onAll = { viewModel.deleteSeries(id); pendingDelete = null; haptics.deleted() },
            onCancel = { pendingDelete = null }
        )
    }

    // The restore preview: what the file holds, beside what the phone holds, before anything goes.
    viewModel.pendingRestore?.let { preview ->
        RestorePreviewDialog(
            fileCalendars = preview.backup.calendars.size,
            fileEvents = preview.backup.events.size,
            phoneCalendars = preview.calendars,
            phoneEvents = preview.events,
            arabic = arabic,
            onRestore = { viewModel.confirmRestore(context) },
            onCancel = { viewModel.cancelRestore() }
        )
    }

    // The update window. The check fills the state above; without this it found a release and showed
    // nothing at all, which is the one outcome worse than not checking.
    if (updateOpen) {
        UpdateDialog(
            version = updateRelease?.version.orEmpty(),
            progress = updateProgress,
            notice = updateNotice,
            onUpdateNow = {
                val release = updateRelease
                if (release != null) {
                    scope.launch {
                        updateProgress = 0
                        val apk = com.shoughi.calendar.data.UpdateChecker.download(
                            context,
                            release
                        ) { percent -> updateProgress = percent }
                        updateProgress = null
                        if (apk == null) {
                            updateNotice = context.getString(R.string.update_failed)
                        } else {
                            if (com.shoughi.calendar.data.UpdateInstaller.needsInstallPermission(context)) {
                                runCatching {
                                    context.startActivity(
                                        com.shoughi.calendar.data.UpdateInstaller.permissionIntent(context)
                                    )
                                }
                            }
                            if (!com.shoughi.calendar.data.UpdateInstaller.install(context, apk)) {
                                updateNotice = context.getString(R.string.update_permission)
                            }
                            updateOpen = false
                        }
                    }
                }
            },
            onLater = {
                updateOpen = false
                updateProgress = null
            }
        )
    }

    // Back leaves the screen you are on before it leaves the app.
    androidx.activity.compose.BackHandler(enabled = showTasks || showSearch || showSettings) {
        when {
            showTasks -> showTasks = false
            showSearch -> showSearch = false
            showSettings -> showSettings = false
        }
    }

    if (showTasks) {
        TasksScreen(
            tasks = tasks,
            arabic = arabic,
            lists = taskLists,
            selectedList = selectedTaskList,
            onSelectList = { list -> selectedTaskList = list },
            onAddList = { name -> viewModel.addTaskList(name) },
            onAdd = { title -> viewModel.addTask(title, listName = selectedTaskList ?: ""); haptics.saved() },
            onToggle = { id, done -> viewModel.toggleTask(id, done) },
            onDelete = { id -> viewModel.deleteTask(id); haptics.deleted() },
            onCyclePriority = { id, priority -> viewModel.cycleTaskPriority(id, priority) },
            onCycleRepeat = { id, rule -> viewModel.cycleTaskRepeat(id, rule) },
            onBack = { showTasks = false },
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        )
        return
    }

    if (showSearch) {
        SearchScreen(
            events = flatEvents,
            calendars = calendars,
            arabic = arabic,
            hijriAdjustment = viewModel.hijriAdjustment,
            onBack = { showSearch = false },
            onOpenResult = { result ->
                viewModel.select(result.start.toLocalDate())
                mode = 2
                showSearch = false
            },
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        )
        return
    }

    // The two .ics rows open the system's own file screen: the file goes where he keeps files, and
    // an imported one can come from anywhere he has one - a message, Drive, a download.
    //
    // A launcher needs an activity behind it to hand the answer back to. This screen can also be
    // composed without one - in a preview, or hosted in a plain ComposeView - and there the
    // launcher throws the moment the screen is drawn, which took the instrumented suite down. So it
    // is only made when there is something to answer it, and the two rows simply do nothing without.
    val registryOwner = androidx.activity.compose.LocalActivityResultRegistryOwner.current
    val calendarPermission = if (registryOwner != null) {
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { granted -> DeviceCalendarSetting.set(context, granted) }
    } else null
    val contactsPermission = if (registryOwner != null) {
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { granted ->
            BirthdaysSetting.set(context, granted)
            if (granted) viewModel.refreshBirthdays()
        }
    } else null
    val icsExport = if (registryOwner != null) {
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/calendar")
        ) { uri -> if (uri != null) viewModel.exportIcs(context, uri) }
    } else null
    val icsImport = if (registryOwner != null) {
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
        ) { uri -> if (uri != null) viewModel.importIcs(context, uri) }
    } else null

    if (showSettings) {
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            // Full height: the sheet carries the theme, the week start, the month display and the
            // backup, and at half height its last rows were laid out past the window with nothing to
            // scroll them into view - a setting you could see the top of and never reach.
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            SettingsSheet(
                mode = ThemeSettings.mode,
                onPick = { picked -> ThemeSettings.set(context, picked) },
                weekStart = viewModel.firstDayOfWeek,
                morningSummary = MorningSummarySetting.enabled(context),
                onMorningSummary = { wanted ->
                    MorningSummarySetting.setEnabled(context, wanted)
                    // Armed or taken away at the moment he asks, so the switch means what it says.
                    if (wanted) {
                        com.shoughi.calendar.alarm.MorningSummary.schedule(context)
                    } else {
                        com.shoughi.calendar.alarm.MorningSummary.cancel(context)
                    }
                },
                morningTime = MorningSummarySetting.time(context),
                onMorningTime = { time ->
                    MorningSummarySetting.setTime(context, time)
                    com.shoughi.calendar.alarm.MorningSummary.schedule(context)
                },
                appLock = AppLockSetting.enabled(context),
                onAppLock = { wanted ->
                    // Turning it on without a phone lock to ask with would lock him out of his own
                    // calendar, so the switch stays off and nothing is asked.
                    if (wanted && !AppLockSetting.available(context)) {
                        AppLockSetting.set(context, false)
                    } else {
                        AppLockSetting.set(context, wanted)
                    }
                },
                deviceCalendars = DeviceCalendarSetting.get(context),
                declinedShown = declinedShown,
                onDeclinedShown = { shown ->
                    declinedShown = shown
                    DeviceCalendarSetting.setDeclinedShown(context, shown)
                },
                onDeviceCalendars = { wanted ->
                    if (!wanted) {
                        DeviceCalendarSetting.set(context, false)
                        deviceEvents = emptyList()
                    } else if (com.shoughi.calendar.data.DeviceCalendarReader.allowed(context)) {
                        DeviceCalendarSetting.set(context, true)
                    } else if (calendarPermission != null) {
                        calendarPermission.launch(android.Manifest.permission.READ_CALENDAR)
                    }
                },
                birthdays = BirthdaysSetting.get(context),
                onBirthdays = { wanted ->
                    if (!wanted) {
                        BirthdaysSetting.set(context, false)
                    } else if (com.shoughi.calendar.data.BirthdayReader.allowed(context)) {
                        BirthdaysSetting.set(context, true)
                        viewModel.refreshBirthdays()
                    } else if (contactsPermission != null) {
                        // The permission is asked the moment he asks for birthdays, and never before.
                        contactsPermission.launch(android.Manifest.permission.READ_CONTACTS)
                    }
                },
                weekNumbers = WeekNumbersSetting.get(context),
                onWeekNumbers = { shown -> WeekNumbersSetting.set(context, shown) },
                haptics = HapticsSetting.enabled(context),
                onHaptics = { on -> HapticsSetting.setEnabled(context, on) },
                defaultDuration = EventDefaultsSetting.get(context),
                onDefaultDuration = { minutes -> EventDefaultsSetting.set(context, minutes) },
                defaultScreen = DefaultScreenSetting.get(context),
                onDefaultScreen = { screen -> DefaultScreenSetting.set(context, screen) },
                onWeekStart = { viewModel.changeWeekStart(it) },
                // Without these two the sheet drew the density rows and every tap on one went
                // nowhere: the picker was rendered but never connected to the view model.
                monthDensity = viewModel.monthDensity,
                onMonthDensity = viewModel::changeMonthDensity,
                hijriAdjustment = viewModel.hijriAdjustment,
                onHijriAdjustment = viewModel::changeHijriAdjustment,
                primaryCalendar = viewModel.primaryCalendar,
                onPrimaryCalendar = viewModel::changePrimaryCalendar,
                language = com.shoughi.calendar.LanguageSetting.current,
                onLanguage = { com.shoughi.calendar.LanguageSetting.set(context, it) },
                digits = com.shoughi.calendar.DigitsSetting.current,
                onDigits = { com.shoughi.calendar.DigitsSetting.set(context, it) },
                font = com.shoughi.calendar.FontSetting.current,
                onFont = { com.shoughi.calendar.FontSetting.set(context, it) },
                backupStatus = viewModel.backupStatus,
                syncStatus = viewModel.syncStatus,
                onSyncNow = { viewModel.syncNow(context) },
                onBackup = { viewModel.writeBackup(context) },
                iconMode = com.shoughi.calendar.IconSetting.mode(context),
                onIconMode = { mode ->
                    com.shoughi.calendar.IconSetting.set(context, mode)
                    // Recorded now and applied when he has left the screen: disabling the alias a
                    // running task came from finishes that task, which is how the published app used
                    // to drop people back to the launcher.
                    com.shoughi.calendar.IconSwitcher.sync(context)
                },
                todayNotification = com.shoughi.calendar.domain.TodayNotificationSetting.enabled(context),
                onTodayNotification = { on ->
                    com.shoughi.calendar.domain.TodayNotificationSetting.setEnabled(context, on)
                    scope.launch { com.shoughi.calendar.alarm.TodayNotification.refresh(context) }
                },
                lockScreen = com.shoughi.calendar.domain.TodayNotificationSetting.onLockScreen(context),
                onLockScreen = { on ->
                    com.shoughi.calendar.domain.TodayNotificationSetting.setOnLockScreen(context, on)
                    // Posted again straight away, because the visibility is fixed when it is built.
                    scope.launch { com.shoughi.calendar.alarm.TodayNotification.refresh(context) }
                },
                autoBackup = com.shoughi.calendar.domain.AutoBackupSetting.enabled(context),
                onAutoBackup = { on ->
                    com.shoughi.calendar.domain.AutoBackupSetting.setEnabled(context, on)
                    if (on) {
                        // Booked the moment he asks, so the row means what it says from tonight.
                        com.shoughi.calendar.alarm.AutoBackup.schedule(context)
                    } else {
                        com.shoughi.calendar.alarm.AutoBackup.cancel(context)
                    }
                },
                onRestore = { viewModel.restoreBackup(context) },
                onExportIcs = { icsExport?.launch("SH-Calendar.ics") },
                onImportIcs = {
                    icsImport?.launch(arrayOf("text/calendar", "text/x-vcalendar", "text/plain", "*/*"))
                },
                version = com.shoughi.calendar.BuildConfig.VERSION_NAME,
                onCheckForUpdate = { scope.launch { offerUpdate() } }
            )
        }
    }

    if (showCalendars) {
        ModalBottomSheet(
            onDismissRequest = { showCalendars = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            CalendarSwitcher(
                calendars = calendars,
                arabic = arabic,
                onToggle = viewModel::toggleCalendar,
                onCycleColor = viewModel::cycleCalendarColor,
                onCycleReminder = viewModel::cycleCalendarReminder,
                onSetSound = viewModel::setCalendarSound,
                onAdd = viewModel::addCalendar,
                deviceCalendars = deviceCalendars,
                onToggleDevice = { id, visible ->
                    // The switch writes the phone calendar's own hidden list and reads the events
                    // again, because the row he just turned off must leave the grid at once.
                    DeviceCalendarSetting.setHidden(context, -id, !visible)
                    deviceRevision++
                }
            )
        }
    }

    if (sheet != CalendarSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { sheet = CalendarSheet.NONE },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            when (sheet) {
                CalendarSheet.EDITOR -> {
                    val editing = editorFor?.let { id -> events.firstOrNull { it.id == id } }
                    EventEditorSheet(
                        arabic = arabic,
                        calendars = calendarInfos,
                        initial = editing,
                        startDate = newEventAt?.first?.toLocalDate() ?: selected,
                        startTime = newEventAt?.first?.toLocalTime() ?: java.time.LocalTime.of(9, 0),
                        initialDuration = newEventAt?.second ?: EventDefaultsSetting.get(context),
                        primaryCalendar = viewModel.primaryCalendar,
                        hijriAdjustment = viewModel.hijriAdjustment,
                        firstDayOfWeek = viewModel.firstDayOfWeek,
                        onSave = { id, draft ->
                            viewModel.saveEvent(
                                id = id,
                                title = draft.title,
                                start = draft.start,
                                durationMinutes = draft.durationMinutes,
                                allDay = draft.allDay,
                                calendarId = draft.calendarId,
                                recurrence = draft.recurrence,
                                recurrenceBasis = draft.recurrenceBasis,
                                reminders = draft.reminders,
                                location = draft.location,
                                note = draft.note,
                                url = draft.url,
                                recurrenceInterval = draft.recurrenceInterval,
                                recurrenceCount = draft.recurrenceCount,
                                recurrenceWeekday = draft.recurrenceWeekday,
                                recurrenceWeekOfMonth = draft.recurrenceWeekOfMonth,
                                until = draft.until,
                                zone = draft.zone,
                                travelMinutes = draft.travelMinutes,
                                attendees = draft.attendees
                            )
                            haptics.saved()
                            sheet = CalendarSheet.NONE
                        },
                        onDuplicate = editing?.let { event ->
                            {
                                viewModel.duplicateEvent(event.id)
                                haptics.saved()
                                sheet = CalendarSheet.NONE
                            }
                        },
                        templates = templates,
                        onSaveTemplate = { template ->
                            templates = com.shoughi.calendar.domain.EventTemplates.add(context, template)
                        },
                        onShare = editing?.let { event ->
                            {
                                val text = com.shoughi.calendar.domain.EventShare.text(
                                    title = event.title,
                                    start = event.start,
                                    durationMinutes = event.durationMinutes,
                                    allDay = event.allDay,
                                    location = event.location,
                                    note = event.note,
                                    url = event.url,
                                    arabic = arabic,
                                    hijriAdjustment = viewModel.hijriAdjustment
                                )
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, text)
                                    putExtra(android.content.Intent.EXTRA_SUBJECT, event.title)
                                }
                                context.startActivity(
                                    android.content.Intent.createChooser(
                                        send,
                                        context.getString(R.string.editor_share)
                                    )
                                )
                            }
                        },
                        onDelete = editing?.let { event ->
                            {
                                // A repeating event asks which occurrences he means; a single one goes.
                                if (event.recurrence != com.shoughi.calendar.domain.Recurrence.NONE) {
                                    pendingDelete = event.id to selected
                                } else {
                                    viewModel.deleteSeries(event.id)
                                    haptics.deleted()
                                }
                                sheet = CalendarSheet.NONE
                            }
                        },
                        // The same sheet, showing the sentence box: no second window to get lost behind.
                        onQuickAdd = { editorFor = null; sheet = CalendarSheet.QUICK },
                        onCancel = { sheet = CalendarSheet.NONE }
                    )
                }
                CalendarSheet.QUICK -> QuickAddSheet(
                    arabic = arabic,
                    primaryCalendar = viewModel.primaryCalendar,
                    hijriAdjustment = viewModel.hijriAdjustment,
                    firstDayOfWeek = viewModel.firstDayOfWeek,
                    onSave = { text, recurrence, reminders, location, note, basis, pickedDate, colorArgb ->
                        val ok = viewModel.addQuickEvent(
                            text, recurrence, reminders, location = location, note = note,
                            recurrenceBasis = basis, pickedDate = pickedDate, colorArgb = colorArgb
                        )
                        if (ok) {
                            haptics.saved()
                            sheet = CalendarSheet.NONE
                        }
                        ok
                    },
                    onCancel = { sheet = CalendarSheet.NONE }
                )
                CalendarSheet.NONE -> Unit
            }
        }
    }
}

@Composable
fun CalendarScreenContent(
    mode: Int,
    month: java.time.YearMonth,
    selectedDate: LocalDate,
    firstDayOfWeek: DayOfWeek,
    /** How much of each day the month grid shows: one indicator, one per event, or the titles. */
    density: MonthDensity = MonthDensity.COMPACT,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    tasksByDate: Map<LocalDate, List<com.shoughi.calendar.domain.Task>> = emptyMap(),
    flatEvents: List<EventRef>,
    today: LocalDate,
    arabic: Boolean = true,
    hijriAdjustment: Int = 0,
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
    hijriMonthAnchor: HijriDate? = null,
    calendars: List<CalendarInfo> = emptyList(),
    onOpenCalendars: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenTasks: () -> Unit = {},
    onModeChange: (Int) -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onToday: () -> Unit = {},
    onSelect: (LocalDate) -> Unit = {},
    onSelectDay: (LocalDate) -> Unit = {},
    onAdd: () -> Unit = {},
    onEventClick: (Long, LocalDate) -> Unit = { _, _ -> },
    onEventTimeChanged: (Long, java.time.LocalDateTime, Int) -> Unit = { _, _, _ -> },
    /** Print the week number in the month's margin. */
    showWeekNumbers: Boolean = false,
    /** Opening the phone's own print screen, with the month and with the agenda. */
    onPrintMonth: () -> Unit = {},
    onPrintAgenda: () -> Unit = {},
    onJumpToDate: () -> Unit = {},
    /** How far ahead the agenda reaches, and how to ask for more. */
    agendaDays: Int = 60,
    onAgendaExtend: () -> Unit = {},
    /** A hold and drag on empty space in the week or day grid: where it began and how long it ran. */
    onCreateRange: (java.time.LocalDateTime, Int) -> Unit = { _, _ -> },
    onPreviousWeek: () -> Unit = {},
    onNextWeek: () -> Unit = {},
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    hijriYearAnchor: Int? = null,
    onPreviousYear: () -> Unit = {},
    onNextYear: () -> Unit = {},
    onSelectMonth: (java.time.YearMonth) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val weekStart = selectedDate.minusDays(
        ((selectedDate.dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7).toLong()
    )
    val periodKey = when (mode) {
        0 -> "month-$month"
        1 -> "week-$weekStart"
        2 -> "day-$selectedDate"
        3 -> "year-${month.year}"
        else -> "agenda-$selectedDate"
    }
    val noSwipe: () -> Unit = {}
    Column(modifier = modifier.fillMaxSize()) {
        ViewModeTabs(
            mode = mode,
            onSelect = onModeChange,
            onOpenCalendars = onOpenCalendars,
            onOpenSearch = onOpenSearch,
            onOpenSettings = onOpenSettings,
            onOpenTasks = onOpenTasks
        )
        SwipeablePeriod(
            periodKey = periodKey,
            onForward = when (mode) {
                0 -> onNext
                1 -> onNextWeek
                2 -> onNextDay
                3 -> onNextYear
                else -> noSwipe
            },
            onBackward = when (mode) {
                0 -> onPrevious
                1 -> onPreviousWeek
                2 -> onPreviousDay
                3 -> onPreviousYear
                else -> noSwipe
            },
            modifier = Modifier.weight(1f)
        ) {
        // Moving between the five views is a move sideways, in the direction of the tabs: the screen
        // he is going to comes in from the side the tab sits on, and the one he left goes the other
        // way. In Arabic the tabs run right to left, so the sides swap.
        val rightToLeft = LocalLayoutDirection.current ==
            LayoutDirection.Rtl
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                val forward = targetState > initialState
                val from = if (forward == rightToLeft) -1 else 1
                (
                    slideInHorizontally(
                        animationSpec = tween(190)
                    ) { width -> from * width / 3 } +
                        fadeIn(
                            tween(190)
                        )
                    ) togetherWith (
                    slideOutHorizontally(
                        animationSpec = tween(150)
                    ) { width -> -from * width / 3 } +
                        fadeOut(
                            tween(150)
                        )
                    )
            },
            label = "view"
        ) { shown ->
        when (shown) {
            0 -> MonthScreenContent(
                month = month,
                selectedDate = selectedDate,
                firstDayOfWeek = firstDayOfWeek,
                // The grid was never told which density to draw: it fell back to the default, so the
                // setting looked dead however the picker was tapped.
                density = density,
                showWeekNumbers = showWeekNumbers,
                onJumpToDate = onJumpToDate,
                eventsByDate = eventsByDate,
                tasksByDate = tasksByDate,
                arabic = arabic,
                hijriAdjustment = hijriAdjustment,
                primaryCalendar = primaryCalendar,
                hijriMonthAnchor = hijriMonthAnchor,
                calendars = calendars,
                today = today,
                onPrevious = onPrevious,
                onNext = onNext,
                onToday = onToday,
                onSelect = onSelect,
                onAdd = onAdd,
                onPrint = onPrintMonth,
                onEventClick = onEventClick
            )
            1 -> {
                WeekScreenContent(
                    weekStart = weekStart,
                    today = today,
                    selectedDate = selectedDate,
                    events = flatEvents,
                    arabic = arabic,
                    hijriAdjustment = hijriAdjustment,
                    onSelectDay = onSelectDay,
                    onEventClick = onEventClick,
                    // Without these two the grid drew its blocks and nothing moved: the gesture
                    // existed and the week screen was never told who to hand it to.
                    onEventTimeChanged = onEventTimeChanged,
                    onCreateRange = onCreateRange,
                    onPreviousWeek = onPreviousWeek,
                    onNextWeek = onNextWeek,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
            2 -> DayScreenContent(
                date = selectedDate,
                events = flatEvents,
                arabic = arabic,
                hijriAdjustment = hijriAdjustment,
                onEventClick = onEventClick,
                onEventTimeChanged = onEventTimeChanged,
                onCreateRange = onCreateRange,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            3 -> YearScreenContent(
                year = month.year,
                firstDayOfWeek = firstDayOfWeek,
                eventsByDate = eventsByDate,
                today = today,
                arabic = arabic,
                hijriAdjustment = hijriAdjustment,
                primaryCalendar = primaryCalendar,
                hijriYearAnchor = hijriYearAnchor,
                onPreviousYear = onPreviousYear,
                onNextYear = onNextYear,
                onSelectMonth = onSelectMonth
            )
            else -> AgendaScreenContent(
                anchor = today,
                events = flatEvents,
                arabic = arabic,
                hijriAdjustment = hijriAdjustment,
                daysAhead = agendaDays.toLong(),
                onExtend = onAgendaExtend,
                onPrint = onPrintAgenda,
                onEventClick = onEventClick
            )
        }
        }
        }
    }
}

@Composable
internal fun ViewModeTabs(
    mode: Int,
    onSelect: (Int) -> Unit,
    onOpenCalendars: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenTasks: () -> Unit = {}
) {
    // Finest granularity first, then widening: اليوم، الأسبوع، الشهر، السنة، الأجندة. The mode
    // constants stay as they are; only the order on screen changes, and the tag carries the mode so
    // the tests keep pointing at the same views.
    val order = listOf(2, 1, 0, 3, 4)
    // The five views and the four actions are words like any other: they come from the table, so the
    // navigation bar is written in the app's language and not only in Arabic.
    val labels = mapOf(
        0 to stringResource(R.string.view_month),
        1 to stringResource(R.string.view_week),
        2 to stringResource(R.string.view_day),
        3 to stringResource(R.string.view_year),
        4 to stringResource(R.string.view_agenda)
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        // The actions get their own row. With three icons and five pills in one row on a 320dp
        // phone, the last view was pushed out of reach and nothing on screen said so.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            TabAction(
                icon = Icons.Filled.Layers,
                label = stringResource(R.string.calendars),
                tag = "open-calendars",
                onClick = onOpenCalendars
            )
            TabAction(
                icon = Icons.Filled.Search,
                label = stringResource(R.string.tab_search),
                tag = "open-search",
                onClick = onOpenSearch
            )
            TabAction(
                icon = Icons.Filled.Checklist,
                label = stringResource(R.string.tab_tasks),
                tag = "open-tasks",
                onClick = onOpenTasks
            )
            TabAction(
                icon = Icons.Filled.Settings,
                label = stringResource(R.string.tab_settings),
                tag = "open-settings",
                onClick = onOpenSettings
            )
        }
        // The five pills share the width instead of keeping their natural one: a scrolling row cut
        // "Agenda" and "الأجندة" off at the right edge on a 320dp phone, and a label you cannot see
        // is a view he cannot reach. Sharing the width, every label is on screen at any width, and
        // the text is centred in its own pill rather than clipped by the next one.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            order.forEach { viewMode ->
                val selected = viewMode == mode
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).testTag("view-tab-$viewMode"),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { onSelect(viewMode) }
                ) {
                    Text(
                        text = labels.getValue(viewMode),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TabAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    androidx.compose.material3.IconButton(onClick = onClick, modifier = Modifier.testTag(tag)) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
