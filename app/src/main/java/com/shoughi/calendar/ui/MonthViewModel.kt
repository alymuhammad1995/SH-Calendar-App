package com.shoughi.calendar.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shoughi.calendar.alarm.ReminderScheduler
import com.shoughi.calendar.data.CalendarDatabase
import com.shoughi.calendar.data.CalendarEntity
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.QuickEvent
import com.shoughi.calendar.data.replaceAll
import com.shoughi.calendar.data.EventEntity
import com.shoughi.calendar.data.EventRepository
import com.shoughi.calendar.domain.QuickAddParser
import com.shoughi.calendar.domain.Recurrence
import com.shoughi.calendar.domain.RecurrenceBasis
import com.shoughi.calendar.data.TaskEntity
import com.shoughi.calendar.domain.CalendarBackup
import com.shoughi.calendar.domain.CalendarReminders
import com.shoughi.calendar.domain.CalendarInfo
import com.shoughi.calendar.domain.CalendarPalette
import com.shoughi.calendar.domain.Reminders
import com.shoughi.calendar.domain.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate

class MonthViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CalendarDatabase.get(application)
    private val repository = EventRepository(database.eventDao())
    private val calendarDao = database.calendarDao()
    private val taskDao = database.taskDao()
    private val taskListDao = database.taskListDao()
    private val scheduler = ReminderScheduler(application)

    init {
        // A fresh install creates the tables empty: the default calendar is seeded by the migration
        // for an upgrade, and by this for the first launch, so the app never starts with none.
        viewModelScope.launch { com.shoughi.calendar.data.CalendarSeed.ensure(calendarDao, getApplication()) }
    }

    var visibleMonth by mutableStateOf(YearMonth.now())
        private set
    var selectedDate by mutableStateOf(LocalDate.now())
        private set
    var firstDayOfWeek by mutableStateOf(WeekStartSetting.get(application))
        private set
    /** How much of each day the month grid shows: one indicator, one per event, or the titles. */
    var monthDensity by mutableStateOf(MonthDensitySetting.get(application))
        private set
    /** Which calendar he reads first: the grid, the header and the arrows follow this. */
    var primaryCalendar by mutableStateOf(PrimaryCalendarSetting.get(application))
        private set
    /** The Hijri month the grid draws when Hijri is primary, so the arrows step Hijri months. */
    var visibleHijriMonth by mutableStateOf(
        HijriConverter.fromGregorian(LocalDate.now(), HijriAdjustmentSetting.get(application))
            .let { HijriDate(it.year, it.month, 1) }
    )
        private set
    /** Umm al-Qura is the default; this shifts the Hijri date by a day or two for local sighting. */
    var hijriAdjustment by mutableStateOf(HijriAdjustmentSetting.get(application))
        private set

    val events: StateFlow<List<CalendarEvent>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The calendars themselves, so a screen can colour an event and hide a whole calendar. */
    val calendars: StateFlow<List<CalendarInfo>> = calendarDao.observeAll()
        .map { rows ->
            rows.map { CalendarInfo(it.id, it.name, it.colorArgb, it.visible, it.defaultReminderMinutes, it.soundUri) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** What the settings sheet says about the last backup or restore. */
    var backupStatus by mutableStateOf<String?>(null)

    /**
     * A backup file that has been read and is waiting for his yes.
     *
     * Restoring replaces everything on the phone, so the file is read first and its contents put in
     * front of him beside what the phone holds now. A restore he cannot see beforehand is a restore
     * he finds out about afterwards.
     */
    var pendingRestore by mutableStateOf<RestorePreview?>(null)

    /** The file that was read, beside the count of what is on the phone right now. */
    data class RestorePreview(val backup: CalendarBackup.Backup, val calendars: Int, val events: Int)

    /** What the last sync did, or why it did not run. Null before the first attempt. */
    var syncStatus by mutableStateOf<String?>(null)

    /**
     * Syncs every calendar linked to Google, and says what happened.
     *
     * The pass itself is SyncRunner's: this finds the links, hands it the account's token, and turns
     * the outcome into the one line the settings page shows.
     */
    fun syncNow(context: android.content.Context) {
        val words = com.shoughi.calendar.LocaleSupport.wrap(context)
        val token = com.shoughi.calendar.google.GoogleAuth.token()
        if (token == null) {
            syncStatus = words.getString(com.shoughi.calendar.R.string.google_sync_signed_out)
            return
        }
        syncStatus = words.getString(com.shoughi.calendar.R.string.google_sync_running)
        viewModelScope.launch {
            val links = calendarDao.all().mapNotNull { calendar ->
                calendar.googleCalendarId?.let {
                    com.shoughi.calendar.google.SyncRunner.Link(calendar.id, it)
                }
            }
            if (links.isEmpty()) {
                syncStatus = words.getString(com.shoughi.calendar.R.string.google_sync_unlinked)
                return@launch
            }
            syncStatus = runCatching {
                val runner = com.shoughi.calendar.google.SyncRunner(
                    service = com.shoughi.calendar.google.HttpGoogleCalendarService(),
                    store = com.shoughi.calendar.data.RoomSyncStore(database.eventDao()),
                    marks = com.shoughi.calendar.data.PreferencesSyncMarks(context.applicationContext)
                )
                val outcome = runner.run(token, links)
                words.getString(
                    com.shoughi.calendar.R.string.google_sync_done,
                    outcome.report.pushed,
                    outcome.report.pulled,
                    outcome.report.deletedHere + outcome.report.deletedThere
                )
            }.getOrElse { failure ->
                words.getString(
                    com.shoughi.calendar.R.string.google_sync_failed,
                    failure.message ?: ""
                )
            }
        }
    }


    fun writeBackup(context: android.content.Context) {
        viewModelScope.launch {
            // The same writer the nightly job uses: a backup taken by hand and one taken at three in
            // the morning hold exactly the same thing.
            val path = com.shoughi.calendar.data.BackupFile
                .write(context, database, hijriAdjustment)
                ?.absolutePath
            val words = com.shoughi.calendar.LocaleSupport.wrap(context)
            backupStatus = if (path != null) words.getString(com.shoughi.calendar.R.string.backup_saved, path)
            else words.getString(com.shoughi.calendar.R.string.backup_save_failed)
        }
    }

    /**
     * Replaces everything on the phone with the backup file. Replacing cannot duplicate an event and
     * cannot half-restore: the database does the whole swap in one transaction. A file that is
     * missing or not readable leaves the phone untouched and says so.
     */
    fun restoreBackup(context: android.content.Context) {
        viewModelScope.launch {
            val text = runCatching { backupFile(context).readText() }.getOrNull()
            val backup = text?.let { CalendarBackup.decode(it) }
            if (backup == null) {
                backupStatus = com.shoughi.calendar.LocaleSupport.wrap(context)
                    .getString(com.shoughi.calendar.R.string.backup_missing, backupFile(context).absolutePath)
                return@launch
            }
            // Read, not applied: the window asks first, and the answer comes back as confirmRestore.
            // The phone's own counts are taken here, in the same pass, so the two sides of the
            // comparison are read at the same moment.
            pendingRestore = RestorePreview(
                backup = backup,
                calendars = calendarDao.all().size,
                events = database.eventDao().all().size
            )
        }
    }

    /** His yes on the preview: the file replaces what is on the phone. */
    fun confirmRestore(context: android.content.Context) {
        val backup = pendingRestore?.backup ?: return
        pendingRestore = null
        viewModelScope.launch {
            database.replaceAll(
                calendars = backup.calendars.map {
                    CalendarEntity(
                        id = it.id,
                        name = it.name,
                        colorArgb = it.colorArgb,
                        visible = it.visible,
                        defaultReminderMinutes = it.defaultReminderMinutes
                    )
                },
                events = backup.events.map { repository.entityOf(it) }
            )
            // The sighting shift travels with the file: a restore that dropped it would move every
            // Hijri date he has by a day or two.
            changeHijriAdjustment(backup.hijriAdjustment)
            // The alarms the phone was holding belong to events that no longer exist.
            backup.events.forEach { event ->
                scheduler.cancelAll(event.id)
                if (event.reminders.isNotEmpty()) armReminders(event)
            }
            backupStatus = com.shoughi.calendar.LocaleSupport.wrap(context)
                .getString(com.shoughi.calendar.R.string.backup_restored, backup.events.size)
        }
    }

    /** His no on the preview: nothing is touched. */
    fun cancelRestore() {
        pendingRestore = null
    }

    /**
     * Writes every event into the file the system picker chose, as an .ics any calendar can read.
     * The count comes back to him, so he can see the file carried what he expected.
     */
    fun exportIcs(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            val words = com.shoughi.calendar.LocaleSupport.wrap(context)
            val count = runCatching {
                val events = database.eventDao().all()
                val text = com.shoughi.calendar.domain.Ics.write(
                    events.map { com.shoughi.calendar.data.IcsMapping.toIcs(it) }
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray(Charsets.UTF_8))
                } ?: error("the file could not be opened for writing")
                events.size
            }.getOrNull()
            backupStatus = if (count != null) {
                words.getString(com.shoughi.calendar.R.string.ics_exported, count)
            } else {
                words.getString(com.shoughi.calendar.R.string.ics_failed)
            }
        }
    }

    /**
     * Reads an .ics file into the first calendar. A file the app cannot read changes nothing and
     * says so; the events it does read arrive with their reminders armed, not silent.
     */
    fun importIcs(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            val words = com.shoughi.calendar.LocaleSupport.wrap(context)
            val count = runCatching {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() }
                    ?: error("the file could not be opened for reading")
                val incoming = com.shoughi.calendar.domain.Ics.read(text)
                val target = calendarDao.all().firstOrNull()?.id ?: 1L
                val rows = incoming.map { com.shoughi.calendar.data.IcsMapping.toEntity(it, target) }
                if (rows.isNotEmpty()) database.eventDao().insertAll(rows)
                rows.forEach { row ->
                    val stored = repository.domainOf(row)
                    if (stored.reminders.isNotEmpty()) armReminders(stored)
                }
                rows.size
            }.getOrNull()
            backupStatus = if (count != null) {
                words.getString(com.shoughi.calendar.R.string.ics_imported, count)
            } else {
                words.getString(com.shoughi.calendar.R.string.ics_failed)
            }
        }
    }

    /**
     * One sync of the first calendar with Google's primary calendar, with the token the sign-in
     * already holds. A sync that cannot start says why instead of doing nothing quietly.
     */
    fun syncGoogle(context: android.content.Context) {
        val words = com.shoughi.calendar.LocaleSupport.wrap(context)
        val token = com.shoughi.calendar.google.GoogleAuth.token()
        if (token == null) {
            syncStatus = words.getString(com.shoughi.calendar.R.string.google_sign_in_first)
            return
        }
        viewModelScope.launch {
            syncStatus = words.getString(com.shoughi.calendar.R.string.google_syncing)
            val prefs = context.getSharedPreferences("sh-calendar-google", android.content.Context.MODE_PRIVATE)
            val lastSync = prefs.getLong("last-sync", 0L)
            val syncToken = prefs.getString("sync-token", null)
            val calendarId = calendars.value.firstOrNull()?.id ?: 1L
            val engine = com.shoughi.calendar.google.SyncEngine(
                com.shoughi.calendar.google.HttpGoogleCalendarService(),
                com.shoughi.calendar.data.RoomSyncStore(database.eventDao())
            )
            val outcome = runCatching {
                engine.sync(token, "primary", calendarId, lastSync, syncToken)
            }.getOrNull()
            if (outcome == null) {
                syncStatus = words.getString(com.shoughi.calendar.R.string.google_sync_failed)
                return@launch
            }
            val (report, nextToken) = outcome
            prefs.edit()
                .putLong("last-sync", System.currentTimeMillis())
                .putString("sync-token", nextToken)
                .apply()
            syncStatus = words.getString(
                com.shoughi.calendar.R.string.google_synced, report.pushed, report.pulled
            )
        }
    }

    private fun backupFile(context: android.content.Context) =
        java.io.File(context.getExternalFilesDir(null) ?: context.filesDir, CalendarBackup.FILE_NAME)

    /** The task list, ordered the way it is read. */
    val tasks: StateFlow<List<Task>> = taskDao.observeAll()
        .map { rows ->
            rows.map { row ->
                Task(
                    id = row.id,
                    title = row.title,
                    dueDate = row.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                    done = row.done,
                    priority = row.priority,
                    listName = row.listName,
                    repeat = com.shoughi.calendar.domain.Recurrence.fromStorage(row.repeatRule),
                    repeatInterval = row.repeatInterval
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addTask(title: String, dueDate: LocalDate? = LocalDate.now(), listName: String = "") {
        if (title.isBlank()) return
        viewModelScope.launch {
            taskDao.insert(
                TaskEntity(title = title.trim(), dueDate = dueDate?.toString(), listName = listName)
            )
        }
    }

    /** The lists he has made, in the order he made them. */
    val taskLists: StateFlow<List<String>> = taskListDao.observeAll()
        .map { rows -> rows.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addTaskList(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { taskListDao.insert(com.shoughi.calendar.data.TaskListEntity(name = clean)) }
    }

    fun removeTaskList(id: Long) {
        viewModelScope.launch { taskListDao.delete(id) }
    }

    /**
     * Ticking a task off finishes it, unless it repeats: then it moves to its next day and stays
     * open, which is what a task that comes back means.
     */
    fun toggleTask(id: Long, done: Boolean) {
        viewModelScope.launch {
            val task = taskDao.byId(id) ?: return@launch
            val rule = com.shoughi.calendar.domain.Recurrence.fromStorage(task.repeatRule)
            val due = task.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (done && rule != com.shoughi.calendar.domain.Recurrence.NONE && due != null) {
                val next = com.shoughi.calendar.domain.TaskRepeat.next(
                    due = due,
                    recurrence = rule,
                    interval = task.repeatInterval,
                    today = LocalDate.now()
                )
                taskDao.setDoneAndDue(id, false, next.toString())
            } else {
                taskDao.setDone(id, done)
            }
        }
    }

    /** None, daily, weekly, monthly, and round again. */
    fun cycleTaskRepeat(id: Long, current: com.shoughi.calendar.domain.Recurrence) {
        viewModelScope.launch {
            val order = listOf(
                com.shoughi.calendar.domain.Recurrence.NONE,
                com.shoughi.calendar.domain.Recurrence.DAILY,
                com.shoughi.calendar.domain.Recurrence.WEEKLY,
                com.shoughi.calendar.domain.Recurrence.MONTHLY
            )
            val index = order.indexOf(current).takeIf { it >= 0 } ?: 0
            val next = order[(index + 1) % order.size]
            taskDao.setRepeat(id, next.name, 1)
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { taskDao.delete(id) }
    }

    /**
     * Reads the birthdays out of the contacts and keeps them in their own calendar, whole-day and
     * repeating every year. Called when the app opens, so a birthday added to the phone shows up
     * without anyone pressing anything.
     */
    fun refreshBirthdays() {
        if (!BirthdaysSetting.get(getApplication())) return
        if (!com.shoughi.calendar.data.BirthdayReader.allowed(getApplication())) return
        viewModelScope.launch {
            val birthdays = com.shoughi.calendar.data.BirthdayReader.read(getApplication())
            val row = calendarDao.all().firstOrNull {
                it.name == com.shoughi.calendar.domain.Birthdays.CALENDAR_NAME
            } ?: run {
                val id = calendarDao.insert(
                    com.shoughi.calendar.data.CalendarEntity(
                        name = com.shoughi.calendar.domain.Birthdays.CALENDAR_NAME,
                        colorArgb = com.shoughi.calendar.domain.CalendarPalette.colorFor(2),
                        defaultReminderMinutes = null
                    )
                )
                calendarDao.byId(id)
            } ?: return@launch
            // Rebuilt rather than merged: the contacts are the source of truth, and a birthday
            // removed from the phone should leave the calendar.
            database.eventDao().deleteByCalendar(row.id)
            val zone = ZoneId.systemDefault()
            birthdays.forEach { birthday ->
                val start = birthday.date.atTime(9, 0)
                repository.add(
                    com.shoughi.calendar.domain.QuickEvent(
                        title = com.shoughi.calendar.domain.Birthdays.title(birthday.name),
                        start = start,
                        durationMinutes = 1440,
                        allDay = true
                    ),
                    recurrence = Recurrence.YEARLY,
                    reminders = emptyList(),
                    calendarId = row.id
                )
            }
        }
    }

    /** Ordinary, important, urgent, and round again. */
    fun cycleTaskPriority(id: Long, current: Int) {
        viewModelScope.launch { taskDao.setPriority(id, (current + 1) % 3) }
    }

    /** Walks a calendar's default reminder through the offsets people actually use. */
    fun cycleCalendarReminder(id: Long) {
        val current = calendars.value.firstOrNull { it.id == id }?.defaultReminderMinutes
        val next = CalendarReminders.next(current)
        viewModelScope.launch { calendarDao.setDefaultReminder(id, next) }
    }

    /** The sound this calendar's reminders make: a ringtone uri, SILENT, or null for the default. */
    fun setCalendarSound(id: Long, sound: String?) {
        viewModelScope.launch { calendarDao.setSound(id, sound) }
    }

    /** The default reminder for a calendar: minutes before, or null for none. */
    fun setCalendarDefaultReminder(id: Long, minutes: Int?) {
        viewModelScope.launch { calendarDao.setDefaultReminder(id, minutes) }
    }

    fun toggleCalendar(id: Long) {
        viewModelScope.launch {
            val calendar = calendarDao.all().firstOrNull { it.id == id } ?: return@launch
            calendarDao.setVisible(id, !calendar.visible)
        }
    }

    /** A new calendar takes the next name and the next colour in the palette, and starts showing. */
    fun addCalendar() {
        viewModelScope.launch {
            val existing = calendarDao.all()
            calendarDao.insert(
                CalendarEntity(
                    name = com.shoughi.calendar.data.CalendarNaming.defaultName(getApplication(), existing.size),
                    colorArgb = CalendarPalette.colorFor(existing.size)
                )
            )
        }
    }

    /** Tapping a calendar's dot walks it through the palette; a picker can come with the settings. */
    fun cycleCalendarColor(id: Long) {
        viewModelScope.launch {
            val calendar = calendarDao.all().firstOrNull { it.id == id } ?: return@launch
            val index = CalendarPalette.colors.indexOf(calendar.colorArgb)
            val next = CalendarPalette.colors[(index + 1).mod(CalendarPalette.colors.size)]
            calendarDao.setColor(id, next)
        }
    }

    fun previousMonth() = stepMonth(-1)

    fun shiftWeek(weeks: Long) {
        selectedDate = selectedDate.plusWeeks(weeks)
        visibleMonth = YearMonth.from(selectedDate)
    }

    fun nextMonth() = stepMonth(1)

    /**
     * One month back or forward in whichever calendar is primary. A Hijri month is 29 or 30 days and
     * does not line up with a Gregorian one, so the arrows step Hijri months when Hijri is primary
     * and the Gregorian month underneath follows to the day that month starts on.
     */
    private fun stepMonth(direction: Int) {
        if (primaryCalendar == PrimaryCalendar.HIJRI) {
            val anchor = com.shoughi.calendar.domain.HijriMonthStepper.step(visibleHijriMonth, direction)
            visibleHijriMonth = anchor
            visibleMonth = YearMonth.from(HijriConverter.toGregorian(anchor, hijriAdjustment))
        } else {
            visibleMonth = visibleMonth.plusMonths(direction.toLong())
            visibleHijriMonth = HijriConverter.fromGregorian(visibleMonth.atDay(1), hijriAdjustment)
                .let { HijriDate(it.year, it.month, 1) }
        }
    }

    /** Straight to a Gregorian month, without paging through the ones in between. */
    fun jumpToMonth(month: java.time.YearMonth) {
        visibleMonth = month
        visibleHijriMonth = com.shoughi.calendar.domain.DateJump.hijriMonthFor(month, hijriAdjustment)
        if (java.time.YearMonth.from(selectedDate) != month) selectedDate = month.atDay(1)
    }

    /** Straight to a Hijri month: the grid then shows the Gregorian month its first day falls in. */
    fun jumpToHijriMonth(year: Int, month: Int) {
        visibleHijriMonth = HijriDate(year, month, 1)
        jumpToMonth(
            com.shoughi.calendar.domain.DateJump.gregorianMonthFor(year, month, hijriAdjustment)
        )
        visibleHijriMonth = HijriDate(year, month, 1)
    }

    /** Swaps which calendar is primary, and remembers it. */
    fun changePrimaryCalendar(calendar: PrimaryCalendar) {
        primaryCalendar = calendar
        PrimaryCalendarSetting.set(getApplication(), calendar)
        visibleHijriMonth = HijriConverter.fromGregorian(visibleMonth.atDay(1), hijriAdjustment)
            .let { HijriDate(it.year, it.month, 1) }
    }

    /** Day-by-day navigation for the day view, arrows and swipe alike. */
    fun shiftDay(days: Long) {
        selectedDate = selectedDate.plusDays(days)
        visibleMonth = YearMonth.from(selectedDate)
    }

    /** The year the page draws: the Hijri one when Hijri is primary, so the arrows step Hijri years. */
    var visibleHijriYear by mutableStateOf(
        HijriConverter.fromGregorian(LocalDate.now(), HijriAdjustmentSetting.get(application)).year
    )
        private set

    fun shiftYear(years: Long) {
        if (primaryCalendar == PrimaryCalendar.HIJRI) {
            visibleHijriYear += years.toInt()
            visibleMonth = YearMonth.from(
                HijriConverter.toGregorian(HijriDate(visibleHijriYear, 1, 1), hijriAdjustment)
            )
        } else {
            visibleMonth = visibleMonth.plusYears(years)
            visibleHijriYear = HijriConverter.fromGregorian(visibleMonth.atDay(1), hijriAdjustment).year
        }
    }

    fun goToToday() {
        val today = LocalDate.now()
        visibleMonth = YearMonth.from(today)
        visibleHijriMonth = HijriConverter.fromGregorian(today, hijriAdjustment)
            .let { HijriDate(it.year, it.month, 1) }
        selectedDate = today
    }

    fun select(date: LocalDate) {
        selectedDate = date
        if (YearMonth.from(date) != visibleMonth) visibleMonth = YearMonth.from(date)
    }

    fun changeWeekStart(day: DayOfWeek) {
        firstDayOfWeek = day
        WeekStartSetting.set(getApplication(), day)
    }

    fun changeMonthDensity(density: MonthDensity) {
        monthDensity = density
        MonthDensitySetting.set(getApplication(), density)
    }

    /** Moves the Hijri date a day or two for local sighting, and remembers the choice. */
    fun changeHijriAdjustment(days: Int) {
        val clamped = days.coerceIn(HijriAdjustmentSetting.MIN, HijriAdjustmentSetting.MAX)
        hijriAdjustment = clamped
        HijriAdjustmentSetting.set(getApplication(), clamped)
    }

    /** Parses Arabic quick input, stores the event and arms its reminder. Returns false if nothing was understood. */
    fun addQuickEvent(
        text: String,
        recurrence: Recurrence = Recurrence.NONE,
        reminders: List<Int> = Reminders.DEFAULT,
        calendarId: Long = calendars.value.firstOrNull { it.visible }?.id ?: 1,
        location: String? = null,
        note: String? = null,
        recurrenceBasis: RecurrenceBasis = RecurrenceBasis.GREGORIAN,
        pickedDate: java.time.LocalDate? = null,
        colorArgb: Long? = null
    ): Boolean {
        // A new event reminds the way its calendar says, unless the sheet was told otherwise.
        val calendarDefault = calendars.value.firstOrNull { it.id == calendarId }?.defaultReminderMinutes
        val remindersToUse = if (reminders == Reminders.DEFAULT) {
            listOfNotNull(calendarDefault)
        } else {
            reminders
        }
        val parsed = QuickAddParser.parse(text, LocalDate.now(), hijriAdjustment = hijriAdjustment)?.let {
            // A day picked from the grid is the day, whatever the sentence said.
            val day = pickedDate?.let { picked ->
                it.copy(start = java.time.LocalDateTime.of(picked, it.start.toLocalTime()))
            } ?: it
            day.copy(location = location ?: it.location, note = note ?: it.note)
        } ?: return false
        viewModelScope.launch {
            val id = repository.add(parsed, recurrence, remindersToUse, calendarId, recurrenceBasis, colorArgb)
            val zone = ZoneId.systemDefault()
            val startAt = parsed.start.atZone(zone).toInstant().toEpochMilli()
            // One alarm per reminder, in the sorted order the scheduler indexes by, and only for the
            // ones still in the future: a reminder set for ten minutes before an event that starts in
            // five minutes must not fire immediately.
            val sound = calendarDao.byId(calendarId)?.soundUri
            remindersToUse.sorted().forEachIndexed { index, minutes ->
                val trigger = parsed.start.minusMinutes(minutes.toLong())
                    .atZone(zone).toInstant().toEpochMilli()
                if (trigger > System.currentTimeMillis()) {
                    scheduler.schedule(
                        id, index, parsed.title, startAt, trigger, calendarId, sound
                    )
                }
            }
        }
        selectedDate = parsed.start.toLocalDate()
        visibleMonth = YearMonth.from(parsed.start)
        return true
    }

    /** The event the editor is opened on, or null when the editor is creating one. */
    suspend fun eventById(id: Long): CalendarEvent? = repository.byId(id)

    /**
     * The editor saving. A null [id] creates the event, anything else writes over the one he opened.
     * Reminders are re-armed either way: an alarm left on the old time would announce a time the
     * event no longer has.
     */
    fun saveEvent(
        id: Long?,
        title: String,
        start: java.time.LocalDateTime,
        durationMinutes: Int,
        allDay: Boolean,
        calendarId: Long,
        recurrence: Recurrence,
        recurrenceBasis: RecurrenceBasis,
        reminders: List<Int>,
        location: String?,
        note: String?,
        url: String?,
        recurrenceInterval: Int = 1,
        recurrenceCount: Int? = null,
        recurrenceWeekday: java.time.DayOfWeek? = null,
        recurrenceWeekOfMonth: Int? = null,
        until: java.time.LocalDate? = null,
        zone: java.time.ZoneId? = null,
        travelMinutes: Int = 0,
        attendees: List<com.shoughi.calendar.domain.Attendees.Person> = emptyList()
    ) {
        viewModelScope.launch {
            if (id == null) {
                val saved = repository.add(
                    QuickEvent(
                        title = title,
                        start = start,
                        durationMinutes = durationMinutes,
                        allDay = allDay,
                        note = note,
                        location = location,
                        url = url
                    ),
                    recurrence = recurrence,
                    reminders = reminders,
                    calendarId = calendarId,
                    recurrenceBasis = recurrenceBasis,
                    recurrenceInterval = recurrenceInterval,
                    recurrenceCount = recurrenceCount,
                    recurrenceWeekday = recurrenceWeekday,
                    recurrenceWeekOfMonth = recurrenceWeekOfMonth,
                    zone = zone
                )
                if (until != null) repository.setUntil(saved, until)
                database.eventDao().setTravel(saved, travelMinutes)
                database.eventDao().setAttendees(saved, com.shoughi.calendar.domain.Attendees.encode(attendees))
                // A new event's reminders are armed here too. They were not: only an edit re-armed
                // them, so an event made in the editor stayed silent until the next reboot.
                repository.byId(saved)?.let { armReminders(it) }
            } else {
                repository.update(
                    id = id,
                    title = title,
                    start = start,
                    durationMinutes = durationMinutes,
                    allDay = allDay,
                    calendarId = calendarId,
                    recurrence = recurrence,
                    recurrenceBasis = recurrenceBasis,
                    reminders = reminders,
                    location = location,
                    note = note,
                    url = url
                )
                database.eventDao().setTravel(id, travelMinutes)
                database.eventDao().setAttendees(id, com.shoughi.calendar.domain.Attendees.encode(attendees))
                scheduler.cancelAll(id)
                repository.byId(id)?.let { armReminders(it) }
            }
            selectedDate = start.toLocalDate()
            visibleMonth = YearMonth.from(start)
        }
    }

    /**
     * A drag or a resize landed: the event takes its new time and its reminders move with it. An
     * alarm left pointing at the old time would announce an event that has already started.
     */
    fun changeEventTime(id: Long, start: java.time.LocalDateTime, durationMinutes: Int) {
        viewModelScope.launch {
            repository.moveTo(id, start, durationMinutes)
            val event = repository.byId(id) ?: return@launch
            scheduler.cancelAll(id)
            armReminders(event)
        }
    }

    private suspend fun armReminders(event: CalendarEvent) {
        val zone = ZoneId.systemDefault()
        val startAt = event.start.atZone(zone).toInstant().toEpochMilli()
        val sound = calendarDao.byId(event.calendarId)?.soundUri
        event.reminders.sorted().forEachIndexed { index, minutes ->
            val trigger = event.start.minusMinutes(minutes.toLong()).atZone(zone).toInstant().toEpochMilli()
            if (trigger > System.currentTimeMillis()) {
                scheduler.schedule(
                    event.id, index, event.title, startAt, trigger, event.calendarId, sound
                )
            }
        }
        // And when to set off, if he has said how long the journey takes.
        val leaveAtMoment = com.shoughi.calendar.domain.TravelTime.leaveAt(event.start, event.travelMinutes)
        if (leaveAtMoment != null) {
            val leaveAt = leaveAtMoment.atZone(zone).toInstant().toEpochMilli()
            if (leaveAt > System.currentTimeMillis()) {
                scheduler.scheduleLeave(event.id, event.title, startAt, leaveAt, event.calendarId, sound)
            }
        }
    }

    /** Removes one occurrence from a repeating event; the rest of the series stays. */
    fun skipOccurrence(eventId: Long, date: LocalDate) {
        viewModelScope.launch { repository.skipOccurrence(eventId, date) }
    }

    /** "This and all following": splits the series at this occurrence. */
    fun splitSeries(eventId: Long, date: LocalDate) {
        viewModelScope.launch { repository.splitSeries(eventId, date) }
    }

    /** Removes the whole series, every occurrence. */
    /** An event that was just deleted, kept for as long as the undo is on screen. */
    data class DeletedEvent(val id: Long, val title: String, val entity: EventEntity)

    private val _deleted = kotlinx.coroutines.flow.MutableStateFlow<DeletedEvent?>(null)
    val deleted: kotlinx.coroutines.flow.StateFlow<DeletedEvent?> = _deleted

    fun deleteSeries(eventId: Long) {
        viewModelScope.launch {
            // Taken before the delete, because after it there is nothing left to put back.
            val snapshot = repository.snapshot(eventId)
            scheduler.cancelAll(eventId)
            repository.delete(eventId)
            if (snapshot != null) {
                _deleted.value = DeletedEvent(eventId, snapshot.title, snapshot)
            }
        }
    }

    /** Copies an event and arms the copy's reminders, since a copy is a new thing to be reminded of. */
    fun duplicateEvent(eventId: Long) {
        viewModelScope.launch {
            val copyId = repository.duplicate(eventId) ?: return@launch
            repository.byId(copyId)?.let { copy ->
                if (copy.reminders.isNotEmpty()) armReminders(copy)
            }
        }
    }

    /** Puts the last deleted event back, with its id, its reminders and its series intact. */
    fun undoDelete() {
        val last = _deleted.value ?: return
        _deleted.value = null
        viewModelScope.launch {
            repository.restore(last.entity)
            repository.byId(last.id)?.let { restored ->
                if (restored.reminders.isNotEmpty()) armReminders(restored)
            }
        }
    }

    /** The undo was left alone, or the app moved on: forget the event. */
    fun clearDeleted() {
        _deleted.value = null
    }

    fun eventsOn(date: LocalDate): List<CalendarEvent> =
        events.value.filter { it.start.toLocalDate() == date }.sortedWith(compareBy({ it.start }, { it.id }))
}
