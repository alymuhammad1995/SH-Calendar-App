package com.shoughi.calendar.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.shoughi.calendar.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.CalendarFilter
import com.shoughi.calendar.domain.CalendarInfo
import com.shoughi.calendar.domain.CalendarMath
import com.shoughi.calendar.domain.HijriMonthStepper
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate
import com.shoughi.calendar.domain.QuickAddParser
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** The margin column a week number sits in: narrow enough not to steal a day's width. */
private val WeekNumberWidth: androidx.compose.ui.unit.Dp = 18.dp

@Composable
fun MonthScreenContent(
    month: YearMonth,
    selectedDate: LocalDate,
    firstDayOfWeek: DayOfWeek,
    /** How much of each day the grid shows: one indicator, one per event, or the titles. */
    density: MonthDensity = MonthDensity.COMPACT,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    /** Tasks due on each day, so a day that holds only things to do is not drawn as an empty day. */
    tasksByDate: Map<LocalDate, List<com.shoughi.calendar.domain.Task>> = emptyMap(),
    arabic: Boolean = true,
    hijriAdjustment: Int = 0,
    /** Which calendar the grid is built from, and which number is the large one in each cell. */
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
    /** The Hijri month the grid shows when Hijri is primary. Null means derive it from [month]. */
    hijriMonthAnchor: HijriDate? = null,
    calendars: List<CalendarInfo> = emptyList(),
    today: LocalDate = LocalDate.now(),
    /** Print the week number in the margin, when he has asked for it. */
    showWeekNumbers: Boolean = false,
    /** Tapping the month's name asks to jump somewhere else. */
    onJumpToDate: () -> Unit = {},
    modifier: Modifier = Modifier,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onToday: () -> Unit = {},
    onSelect: (LocalDate) -> Unit = {},
    onAdd: () -> Unit = {},
    /** Opens the phone's print screen with this month on it. */
    onPrint: () -> Unit = {},
    onEventClick: (Long, LocalDate) -> Unit = { _, _ -> }
) {
    val hijriPrimary = primaryCalendar == PrimaryCalendar.HIJRI
    val anchor = hijriMonthAnchor ?: HijriConverter.fromGregorian(month.atDay(1), hijriAdjustment).let {
        HijriDate(it.year, it.month, 1)
    }
    // A Hijri month is 29 or 30 days and starts on its own weekday, so when it is the primary
    // calendar the grid is built from it rather than from a Gregorian month.
    val grid = remember(month, firstDayOfWeek, hijriPrimary, anchor, hijriAdjustment) {
        if (hijriPrimary) {
            CalendarMath.hijriMonthGrid(anchor.year, anchor.month, firstDayOfWeek, hijriAdjustment)
        } else {
            CalendarMath.monthGrid(month, firstDayOfWeek)
        }
    }
    val hijriFirst = remember(month, hijriAdjustment) { HijriConverter.fromGregorian(month.atDay(1), hijriAdjustment) }
    val hijriLast = remember(month, hijriAdjustment) { HijriConverter.fromGregorian(month.atEndOfMonth(), hijriAdjustment) }
    val hijriLabel = if (hijriFirst.month == hijriLast.month) {
        DateNames.hijriMonth(hijriFirst.month, arabic) + " " + DateNames.digits(hijriFirst.year, arabic)
    } else {
        DateNames.hijriMonth(hijriFirst.month, arabic) + " – " + DateNames.hijriMonth(hijriLast.month, arabic) +
            " " + DateNames.digits(hijriLast.year, arabic)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .testTag("month-screen")
    ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.testTag("month-previous")) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.month_previous))
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val hijriMonthFirst = HijriConverter.toGregorian(HijriDate(anchor.year, anchor.month, 1), hijriAdjustment)
                    val hijriMonthLast = HijriConverter.toGregorian(
                        HijriDate(anchor.year, anchor.month, CalendarMath.hijriMonthLength(anchor.year, anchor.month)),
                        hijriAdjustment
                    )
                    val gregorianRange = DateNames.gregorianMonth(hijriMonthFirst.month, arabic) +
                        " – " + DateNames.gregorianMonth(hijriMonthLast.month, arabic) + " " +
                        DateNames.digits(hijriMonthLast.year, arabic)
                    Text(
                        text = if (hijriPrimary) {
                            DateNames.hijriMonth(anchor.month, arabic) + " " + DateNames.digits(anchor.year, arabic)
                        } else {
                            DateNames.gregorianMonth(month.month, arabic) + " " + DateNames.digits(month.year, arabic)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onJumpToDate() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("month-title")
                            .periodAnchor(
                            (if (hijriPrimary) hijriMonthFirst else month.atDay(1)).toString()
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (hijriPrimary) gregorianRange else hijriLabel,
                        modifier = Modifier.testTag("month-subtitle"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("month-next")) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.month_next))
                }
                IconButton(onClick = onPrint, modifier = Modifier.testTag("month-print")) {
                    Icon(Icons.Filled.Print, contentDescription = stringResource(R.string.print_month))
                }
            }

            // Above a tablet's width the month grid and the day he picked sit side by side, the
            // way a paper diary does: the whole month in front of him and the day open beside it.
            // On a phone there is no room for two columns, so the day stays under the grid.
            val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
            val gridBlock: @androidx.compose.runtime.Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth().testTag("month-grid-column")) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    if (showWeekNumbers) {
                        // The margin column, so the letters stay over their own days.
                        androidx.compose.foundation.layout.Spacer(Modifier.width(WeekNumberWidth))
                    }
                    CalendarMath.weekdayOrder(firstDayOfWeek).forEachIndexed { index, day ->
                        Text(
                            text = DateNames.weekday(day, arabic, short = true),
                            modifier = Modifier.weight(1f).testTag("weekday-header-$index"),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                grid.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (showWeekNumbers) {
                            Text(
                                text = com.shoughi.calendar.domain.WeekNumbers.forRow(week)
                                    ?.let { DateNames.digits(it, arabic) } ?: "",
                                modifier = Modifier
                                    .width(WeekNumberWidth)
                                    .testTag("week-number"),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        week.forEach { date ->
                            DayCell(
                                date = date,
                                inMonth = if (hijriPrimary) {
                                    HijriConverter.fromGregorian(date, hijriAdjustment).let {
                                        it.month == anchor.month && it.year == anchor.year
                                    }
                                } else {
                                    YearMonth.from(date) == month
                                },
                                primaryCalendar = primaryCalendar,
                                isToday = date == today,
                                isSelected = date == selectedDate,
                                density = density,
                                eventColors = eventsByDate[date]?.map { Color(CalendarFilter.colorOf(it, calendars)) } ?: emptyList(),
                                eventTitles = eventsByDate[date].orEmpty()
                                    .sortedWith(compareBy({ it.start }, { it.id }))
                                    .map { event ->
                                        // A span says at each end whether it carries on.
                                        val first = event.start.toLocalDate()
                                        val last = com.shoughi.calendar.domain.MonthSpans.lastDay(
                                            first, event.durationMinutes, event.allDay
                                        )
                                        com.shoughi.calendar.domain.MonthSpans.label(
                                            event.title,
                                            com.shoughi.calendar.domain.MonthSpans.position(first, last, date)
                                        )
                                    },
                                hasTasks = tasksByDate[date].orEmpty().any { !it.done },
                                hijriAdjustment = hijriAdjustment,
                                arabic = arabic,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelect(date) }
                            )
                        }
                    }
                }
                }
            }
            val dayBlock: @androidx.compose.runtime.Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth().testTag("selected-day-column")) {

                val selectedEvents = eventsByDate[selectedDate].orEmpty()
                    .sortedWith(compareBy({ it.start }, { it.id }))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).testTag("selected-date-$selectedDate")) {
                        // The day header follows the same rule as the grid: the primary calendar is the
                        // big line and the other one is the small line under it.
                        val gregorianDay = DateNames.digits(selectedDate.dayOfMonth, arabic) + " " +
                            DateNames.gregorianMonth(selectedDate.month, arabic)
                        val hijriDay = runCatching { HijriConverter.fromGregorian(selectedDate, hijriAdjustment) }
                            .map { "${DateNames.digits(it.day, arabic)} ${DateNames.hijriMonth(it.month, arabic)} ${DateNames.digits(it.year, arabic)}" }
                            .getOrDefault("")
                        Text(
                            text = DateNames.weekday(selectedDate.dayOfWeek, arabic) + " " +
                                (if (hijriPrimary) hijriDay else gregorianDay),
                            modifier = Modifier.testTag("selected-day-title"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (hijriPrimary) gregorianDay else hijriDay,
                            modifier = Modifier.testTag("selected-day-subtitle"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectedDate != today) {
                        TextButton(onClick = onToday) { Text(stringResource(R.string.date_today)) }
                    }
                }

                val selectedTasks = tasksByDate[selectedDate].orEmpty()
                    .sortedWith(compareBy({ it.done }, { it.title }))
                // The viewport stops above the add button rather than scrolling under it: a day with two
                // events is too short to scroll, so an inset at the end of the list would leave the second
                // card sitting under the button with no way to move it.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 76.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (selectedEvents.isEmpty() && selectedTasks.isEmpty()) {
                        EmptyState(
                            icon = Icons.Outlined.EventAvailable,
                            title = stringResource(R.string.month_no_events),
                            hint = stringResource(R.string.empty_day_hint),
                            tag = "month-day-empty",
                            fill = false,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    } else {
                        selectedEvents.forEach { event ->
                            EventRow(event = event, arabic = arabic, onClick = { onEventClick(event.id, selectedDate) })
                        }
                    }
                    selectedTasks.forEach { task -> TaskRow(task = task, arabic = arabic) }
                }
            }
            }
            if (wide) {
                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(modifier = Modifier.weight(1.15f).padding(end = 10.dp)) { gridBlock() }
                    // Down by the height of the weekday letters, so the day's own header sits level
                    // with the first week of the grid rather than above it.
                    Column(modifier = Modifier.weight(0.85f).padding(top = 30.dp)) { dayBlock() }
                }
            } else {
                gridBlock()
                Spacer(Modifier.height(8.dp))
                dayBlock()
            }
        }
}

/**
 * The wash behind a day cell. Today is already marked by its filled circle, so it takes no wash of
 * its own: painting one as well gave the selected day two competing highlights, a grey block with a
 * teal circle inside it. Any other selected day gets a light tint of the primary colour.
 */
internal fun dayCellBackground(
    isSelected: Boolean,
    isToday: Boolean,
    selection: androidx.compose.ui.graphics.Color
): androidx.compose.ui.graphics.Color = when {
    isSelected && !isToday -> selection
    else -> androidx.compose.ui.graphics.Color.Transparent
}

/** "الأربعاء ٢٣ ديسمبر ٢٠٢٦، ١٤ رجب ١٤٤٨، النهارده، موعدين" - what the reader says for a day. */
private fun spokenDay(
    date: LocalDate,
    gregorian: String,
    hijri: String?,
    isToday: Boolean,
    events: Int,
    tasks: Boolean,
    arabic: Boolean
): String {
    val parts = mutableListOf(gregorian)
    hijri?.let { parts += it }
    if (isToday) parts += if (arabic) "النهارده" else "today"
    if (events > 0) parts += if (arabic) "$events مواعيد" else "$events events"
    if (tasks) parts += if (arabic) "فيه مهام" else "has tasks"
    return parts.joinToString("، ")
}

private fun gregorianLabel(date: LocalDate, arabic: Boolean): String =
    DateNames.weekday(date.dayOfWeek, arabic) + " " +
        DateNames.digits(date.dayOfMonth, arabic) + " " +
        DateNames.gregorianMonth(date.month, arabic) + " " + DateNames.digits(date.year, arabic)

private fun hijriLabel(hijri: com.shoughi.calendar.domain.HijriDate, arabic: Boolean): String =
    DateNames.digits(hijri.day, arabic) + " " + DateNames.hijriMonth(hijri.month, arabic) + " " +
        DateNames.digits(hijri.year, arabic) + (if (arabic) " ه" else " AH")

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    density: MonthDensity = MonthDensity.COMPACT,
    eventColors: List<androidx.compose.ui.graphics.Color>,
    eventTitles: List<String> = emptyList(),
    hasTasks: Boolean = false,
    arabic: Boolean,
    hijriAdjustment: Int = 0,
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val hijri = remember(date, hijriAdjustment) {
        runCatching { HijriConverter.fromGregorian(date, hijriAdjustment) }.getOrNull()
    }
    val background = dayCellBackground(
        isSelected = isSelected,
        isToday = isToday,
        selection = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    )
    Column(
        modifier = modifier
            .padding(2.dp)
            // Tall enough for two stacked numbers and the dot row, and no taller: at 0.64 the six
            // weeks took more of the page than Apple's do. This is the tightest that still keeps the
            // two numbers crisp and apart at 320dp; the tests that render a 29 day month, a month
            // that starts mid-week and a day with a marker all fail if it goes past that.
            // Details prints event names under the numbers, so it keeps the taller cell it needs.
            .aspectRatio(if (density == MonthDensity.DETAILS) 0.56f else 0.72f)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable { onClick() }
            // Read out as a date and not as two bare numbers: the reader says which day, in both
            // calendars, whether it is today, and what is on it.
            .semantics {
                contentDescription = spokenDay(
                    date = date,
                    gregorian = gregorianLabel(date, arabic),
                    hijri = hijri?.let { hijriLabel(it, arabic) },
                    isToday = isToday,
                    events = eventTitles.size,
                    tasks = hasTasks,
                    arabic = arabic
                )
            }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // One date written twice, one number per line. Side by side the two numbers ran into each
        // other at 320dp - "١٨ ٩" read as a single number - so they are stacked with a line between
        // them, same size, same ink, and the today pill wraps both.
        val ink = when {
            isToday -> MaterialTheme.colorScheme.onPrimary
            inMonth -> MaterialTheme.colorScheme.onBackground
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        }
        val primaryDay = if (primaryCalendar == PrimaryCalendar.HIJRI) {
            DateNames.digits(hijri?.day ?: date.dayOfMonth, arabic)
        } else {
            DateNames.digits(date.dayOfMonth, arabic)
        }
        val secondaryDay = if (primaryCalendar == PrimaryCalendar.HIJRI) {
            DateNames.digits(date.dayOfMonth, arabic)
        } else {
            hijri?.let { DateNames.digits(it.day, arabic) } ?: ""
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(if (isToday) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                .padding(horizontal = if (isToday) 5.dp else 0.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = primaryDay,
                    modifier = Modifier.testTag("day-primary"),
                    style = MaterialTheme.typography.titleSmall.copy(
                        lineHeight = 17.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    fontWeight = FontWeight.Medium,
                    color = ink
                )
                Text(
                    text = secondaryDay,
                    modifier = Modifier.testTag("day-secondary"),
                    style = MaterialTheme.typography.titleSmall.copy(
                        lineHeight = 17.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    fontWeight = FontWeight.Medium,
                    color = ink
                )
            }
        }
        when (density) {
            // One indicator for the day however many events it holds, which is Apple's Compact.
            MonthDensity.COMPACT -> Row(
                modifier = Modifier.height(7.dp).padding(top = 1.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (eventColors.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(eventColors.first())
                            .testTag("day-marker")
                    )
                }
                MoreCount(eventTitles.size - 1, arabic)
                TaskRing(hasTasks)
            }
            // One bar for each event, which is Apple's Stacked.
            MonthDensity.STACKED -> Row(
                modifier = Modifier.height(7.dp).padding(top = 1.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                eventColors.take(3).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(color)
                            .testTag("day-bar")
                    )
                }
                MoreCount(eventTitles.size - 3, arabic)
                TaskRing(hasTasks)
            }
            // The events by name, which is Apple's Details. Two lines is what a cell holds without
            // shrinking the letters past reading: this app does not print type too small to read.
            MonthDensity.DETAILS -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    eventTitles.take(2).forEach { title ->
                        Text(
                            text = title,
                            modifier = Modifier.testTag("day-title"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (inMonth) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MoreCount(eventTitles.size - 2, arabic)
                    if (hasTasks) TaskRing(true)
                }
            }
        }
    }
}

/**
 * How many more events the day holds than the cell could show: «+٢» rather than a fourth dot that
 * says nothing. Nothing at all when the cell already shows everything.
 */
@Composable
private fun MoreCount(more: Int, arabic: Boolean) {
    if (more <= 0) return
    Text(
        text = "+" + com.shoughi.calendar.domain.DateNames.digits(more, arabic),
        modifier = Modifier.testTag("day-more"),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
    )
}

/** A task is something to do rather than something to attend, so it is a ring where an event is a dot. */
@Composable
private fun TaskRing(hasTasks: Boolean) {
    if (!hasTasks) return
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
            .testTag("task-marker")
    )
}

/**
 * A task on the day it is due. It reads as a thing to do rather than a thing to attend: a ring where
 * an event has a bar, and a line through it once it is done.
 */
@Composable
private fun TaskRow(task: com.shoughi.calendar.domain.Task, arabic: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("month-task-${task.title}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .padding(end = 10.dp)
                .size(12.dp)
                .clip(CircleShape)
                .background(
                    if (task.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                )
                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
        )
        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (task.done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
            color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EventRow(event: CalendarEvent, arabic: Boolean, onClick: () -> Unit = {}) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f), RoundedCornerShape(14.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    // A whole-day event has no time of day to print.
                    text = if (event.allDay) stringResource(R.string.event_all_day)
                    // The list row is a label, not a sentence: ١٠ ص on the hour, ١٠:٣٠ ص otherwise.
                    // The full clock is still what the screen reader and the event's own page say.
                    else DateNames.clockCompact(event.start.hour, event.start.minute, arabic),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * A month grid he can tap a day on, drawn in whichever calendar is the primary one: a Hijri month
 * when the app is Hijri, a Gregorian month otherwise. It is the picker the quick-add sheet needs,
 * because typing a date is not the only way anyone wants to say one.
 */
@Composable
internal fun HijriDayPicker(
    selected: LocalDate,
    primary: PrimaryCalendar,
    hijriAdjustment: Int,
    firstDayOfWeek: DayOfWeek,
    arabic: Boolean,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var hijriAnchor by remember(selected, primary, hijriAdjustment) {
        mutableStateOf(HijriConverter.fromGregorian(selected, hijriAdjustment))
    }
    var gregorianAnchor by remember(selected) { mutableStateOf(YearMonth.from(selected)) }

    val days: List<LocalDate>
    val title: String
    if (primary == PrimaryCalendar.HIJRI) {
        days = CalendarMath.hijriMonthGrid(
            hijriAnchor.year, hijriAnchor.month, firstDayOfWeek, hijriAdjustment
        )
        title = DateNames.hijriMonth(hijriAnchor.month, arabic) + " " +
            DateNames.digits(hijriAnchor.year, arabic)
    } else {
        days = CalendarMath.monthGrid(gregorianAnchor, firstDayOfWeek)
        title = DateNames.gregorianMonth(gregorianAnchor.month, arabic) + " " +
            DateNames.digits(gregorianAnchor.year, arabic)
    }

    fun step(months: Long) {
        if (primary == PrimaryCalendar.HIJRI) {
            hijriAnchor = HijriMonthStepper.addMonths(hijriAnchor, months.toInt())
        } else {
            gregorianAnchor = gregorianAnchor.plusMonths(months)
        }
    }

    Column(modifier = modifier.testTag("day-picker")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "‹",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { step(-1) }
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .testTag("picker-previous")
            )
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "›",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { step(1) }
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .testTag("picker-next")
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            (0 until 7).forEach { index ->
                val day = firstDayOfWeek.plus(index.toLong())
                Text(
                    text = DateNames.weekday(day, arabic, short = true),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        days.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    val inMonth = if (primary == PrimaryCalendar.HIJRI) {
                        val h = HijriConverter.fromGregorian(date, hijriAdjustment)
                        h.year == hijriAnchor.year && h.month == hijriAnchor.month
                    } else {
                        YearMonth.from(date) == gregorianAnchor
                    }
                    val isChosen = date == selected
                    val shown = if (primary == PrimaryCalendar.HIJRI) {
                        HijriConverter.fromGregorian(date, hijriAdjustment).day
                    } else {
                        date.dayOfMonth
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(1.dp)
                            .clip(CircleShape)
                            .background(
                                if (isChosen) MaterialTheme.colorScheme.primary
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable { onPick(date) }
                            .padding(vertical = 6.dp)
                            .testTag("picker-day-${date}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = DateNames.digits(shown, arabic),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                isChosen -> MaterialTheme.colorScheme.onPrimary
                                inMonth -> MaterialTheme.colorScheme.onBackground
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * What a reminder chip says: "١٠ دقايق", "ساعة", "يوم", and the same words in English. The wording
 * lives in the string table so the chips follow the app's language with everything else.
 */
@Composable
internal fun reminderChipLabel(minutes: Int?, arabic: Boolean): String = when {
    // A calendar that reminds about nothing says so, in the same words the chips use.
    minutes == null -> stringResource(R.string.reminder_none)
    minutes == 0 -> stringResource(R.string.reminder_at_time)
    minutes % 1440 == 0 -> {
        val days = minutes / 1440
        when (days) {
            1 -> stringResource(R.string.reminder_day_one)
            2 -> stringResource(R.string.reminder_day_two)
            else -> stringResource(R.string.reminder_days_many, DateNames.digits(days, arabic))
        }
    }
    minutes % 60 == 0 -> {
        val hours = minutes / 60
        when (hours) {
            1 -> stringResource(R.string.reminder_hour_one)
            2 -> stringResource(R.string.reminder_hour_two)
            else -> stringResource(R.string.reminder_hours_many, DateNames.digits(hours, arabic))
        }
    }
    minutes == 5 -> stringResource(R.string.reminder_min_5)
    minutes == 10 -> stringResource(R.string.reminder_min_10)
    minutes == 15 -> stringResource(R.string.reminder_min_15)
    minutes == 30 -> stringResource(R.string.reminder_min_30)
    else -> stringResource(R.string.reminder_minutes_many, DateNames.digits(minutes, arabic))
}

@OptIn(ExperimentalLayoutApi::class)
/** What the reader calls each circle in the colour row: the calendar's own colour, then the eight. */
@Composable
private fun colourName(index: Int): String = stringResource(
    when (index) {
        1 -> R.string.colour_teal
        2 -> R.string.colour_blue
        3 -> R.string.colour_purple
        4 -> R.string.colour_sand
        5 -> R.string.colour_red
        6 -> R.string.colour_green
        7 -> R.string.colour_deep_teal
        8 -> R.string.colour_slate
        else -> R.string.colour_calendar
    }
)

@Composable
internal fun QuickAddSheet(
    arabic: Boolean,
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
    hijriAdjustment: Int = 0,
    firstDayOfWeek: DayOfWeek = DayOfWeek.SATURDAY,
    onSave: (String, com.shoughi.calendar.domain.Recurrence, List<Int>, String?, String?, com.shoughi.calendar.domain.RecurrenceBasis, java.time.LocalDate?, Long?) -> Boolean,
    onCancel: () -> Unit
) {
    var text by remember { mutableStateOf("") }
    var recurrence by remember { mutableStateOf(com.shoughi.calendar.domain.Recurrence.NONE) }
    var basis by remember { mutableStateOf(com.shoughi.calendar.domain.RecurrenceBasis.GREGORIAN) }
    // A day picked from the grid wins over the one the sentence says, because he chose it.
    var pickedDate by remember { mutableStateOf<java.time.LocalDate?>(null) }
    var pickerOpen by remember { mutableStateOf(false) }
    var reminders by remember { mutableStateOf(com.shoughi.calendar.domain.Reminders.DEFAULT) }
    // Null means the event wears its calendar's colour, which is what most events want.
    var colorArgb by remember { mutableStateOf<Long?>(null) }
    // The preview reads the sentence the same way the save will, adjustment included, so the date
    // shown under the field is the date that gets stored.
    val preview = remember(text, hijriAdjustment) {
        if (text.isBlank()) null else QuickAddParser.parse(text, LocalDate.now(), hijriAdjustment = hijriAdjustment)
    }
    var error by remember { mutableStateOf(false) }
    // "every Monday" said in the sentence sets the chip, until he picks one himself.
    LaunchedEffect(preview?.recurrence) {
        val said = preview?.recurrence
        if (said != null && said != com.shoughi.calendar.domain.Recurrence.NONE) recurrence = said
    }
    // A place and a note are what the sentence cannot always say, so they get their own fields.
    var location by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    // The sheet's content sits above the keyboard rather than behind it, everything that can grow
    // scrolls, and the buttons are pinned below the scrolling part. A save that needs a scroll is a
    // save people miss: before this the place and note fields made the sheet taller than its own
    // surface, the save button fell past the edge, and a tap aimed at it landed on the scrim and
    // threw the sentence away.
    // No manual lift: the sheet's own window already ends where the keyboard begins, so a measured
    // keyboard height added here would be counted twice and would squeeze the fields into a sliver.
    // What matters is that the content scrolls and the buttons are pinned below it.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; error = false },
            modifier = Modifier.fillMaxWidth().testTag("quick-add-field"),
            placeholder = { Text(stringResource(R.string.quick_add_hint)) },
            singleLine = true
        )
        Spacer(Modifier.height(6.dp))
        // The place and the note sit side by side: two full-width fields under the sentence pushed the
        // buttons off the sheet on a phone with the keyboard up.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                modifier = Modifier.weight(1f).testTag("quick-add-location"),
                placeholder = { Text(stringResource(R.string.quick_add_location)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.weight(1f).testTag("quick-add-note"),
                placeholder = { Text(stringResource(R.string.quick_add_note)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = preview?.let {
                "${DateNames.weekday(it.start.dayOfWeek, arabic)} ${DateNames.digits(it.start.dayOfMonth, arabic)} — " +
                    // The app's own clock, so the line follows the language and the digit setting:
                    // a fixed "%02d:%02d" printed Arabic-Indic digits in the English sheet.
                    DateNames.clockCompact(it.start.hour, it.start.minute, arabic) + " · " + it.title
            } ?: " ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // The day, as a row he can tap: it shows what the sentence means right now, and opening it
        // gives a grid to pick from rather than another thing to type.
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { pickerOpen = !pickerOpen }
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("quick-add-date"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.quick_add_date),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            val shownDate = pickedDate ?: preview?.start?.toLocalDate() ?: LocalDate.now()
            val hijriShown = HijriConverter.fromGregorian(shownDate, hijriAdjustment)
            // Two lines with both years spelled out. One line had no year at all and a dot between
            // the day and the month, and at 320dp the dot after "٢٠" read as another zero: the date
            // looked like a clipped "٢٠٠" instead of the twentieth of December.
            // Two lines with both years spelled out, the primary calendar first. A middle dot
            // between a number and a month read as another digit, so there are no dots here.
            val gregorianLine = DateNames.weekday(shownDate.dayOfWeek, arabic) + " " +
                DateNames.digits(shownDate.dayOfMonth, arabic) + " " +
                DateNames.gregorianMonth(shownDate.month, arabic) + " " +
                DateNames.digits(shownDate.year, arabic)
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
                selected = pickedDate ?: preview?.start?.toLocalDate() ?: LocalDate.now(),
                primary = primaryCalendar,
                hijriAdjustment = hijriAdjustment,
                firstDayOfWeek = firstDayOfWeek,
                arabic = arabic,
                onPick = { pickedDate = it; pickerOpen = false },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        // Wrapped, not one row: in English the five labels are wider than the sheet at 320dp and the
        // last chip ran off the edge where nothing could reach it.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                com.shoughi.calendar.domain.Recurrence.NONE to stringResource(R.string.repeat_none),
                com.shoughi.calendar.domain.Recurrence.DAILY to stringResource(R.string.repeat_daily),
                com.shoughi.calendar.domain.Recurrence.WEEKLY to stringResource(R.string.repeat_weekly),
                com.shoughi.calendar.domain.Recurrence.MONTHLY to stringResource(R.string.repeat_monthly),
                com.shoughi.calendar.domain.Recurrence.YEARLY to stringResource(R.string.repeat_yearly)
            ).forEach { (rule, label) ->
                val chosen = rule == recurrence
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { recurrence = rule },
                    // A chosen chip says so, so a screen reader and a test can both tell which one is on.
                    modifier = Modifier.testTag("repeat-${rule.name}").semantics { selected = chosen }
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        // Which calendar the repeat counts in. Only a month or a year can differ between the two:
        // a day and a week are the same length in both, so the row is hidden for them and the sheet
        // stays short for the everyday event.
        if (recurrence == com.shoughi.calendar.domain.Recurrence.MONTHLY ||
            recurrence == com.shoughi.calendar.domain.Recurrence.YEARLY
        ) {
            val monthly = recurrence == com.shoughi.calendar.domain.Recurrence.MONTHLY
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    com.shoughi.calendar.domain.RecurrenceBasis.GREGORIAN to
                        stringResource(
                            if (monthly) R.string.repeat_basis_gregorian_month
                            else R.string.repeat_basis_gregorian_year
                        ),
                    com.shoughi.calendar.domain.RecurrenceBasis.HIJRI to
                        stringResource(
                            if (monthly) R.string.repeat_basis_hijri_month
                            else R.string.repeat_basis_hijri_year
                        )
                ).forEach { (which, label) ->
                    val chosen = which == basis
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        onClick = { basis = which },
                        modifier = Modifier.testTag("basis-${which.key}").semantics { selected = chosen }
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // The colour row: the calendar's own colour first, then the palette. One tap picks it, and
        // the tick says which one this event wears.
        Row(
            // All nine fit one row at the narrowest phone this app supports: nine circles of 24dp
            // and eight gaps of 6dp is 264dp inside a sheet that is 288dp wide there. Nothing is
            // cut off at the edge, so the row reads as a finished row and not as a scroll.
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val swatches = listOf<Long?>(null) + com.shoughi.calendar.domain.CalendarPalette.colors
            @Suppress("NAME_SHADOWING")
            swatches.forEachIndexed { index, value ->
                val chosen = value == colorArgb
                val fill = if (value == null) MaterialTheme.colorScheme.surfaceVariant
                else androidx.compose.ui.graphics.Color(value)
                // Read outside the semantics block: a composable cannot be called from inside it.
                val name = colourName(index)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(fill)
                        .clickable { colorArgb = value }
                        .testTag(if (value == null) "color-calendar" else "color-" + index)
                        .semantics {
                            selected = chosen
                            // A colour circle has nothing to read: the reader needs its name, or the
                            // row is nine buttons that all say "button".
                            contentDescription = name
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (value == null) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (chosen) Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = if (value == null) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        if (error) {
            Text(
                text = stringResource(R.string.not_understood),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(8.dp))
        }
        // The reminder chips are pinned with the buttons, not left at the end of the scroll. With the
        // keyboard up the sheet's visible area is short, and a row that sat at the bottom of the
        // scrolling part was below the fold: on Android 14 it measured 0.0px, and on the levels where
        // the measurement happened before the keyboard had shrunk the sheet, the same row was still
        // out of reach of anyone who did not think to scroll for it. One line of chips, the way Apple
        // keeps its month controls on one line; the line scrolls sideways rather than squeezing its
        // labels, and more than one reminder per event is allowed, so the chips toggle.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0, 10, 30, 60, 1440).forEach { minutes ->
                val chosen = minutes in reminders
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    onClick = {
                        reminders = if (chosen) reminders - minutes else (reminders + minutes).sorted()
                    },
                    modifier = Modifier.testTag("reminder-$minutes").semantics { selected = chosen }
                ) {
                    Text(
                        text = reminderChipLabel(minutes, arabic),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        // Pinned below the scrolling part, so the keyboard can never hide it and no scroll can
        // carry it out of reach.
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (!onSave(text, recurrence, reminders, location.ifBlank { null }, note.ifBlank { null }, basis, pickedDate, colorArgb)) error = true
                },
                modifier = Modifier.weight(1f).testTag("save-event")
            ) { Text(stringResource(R.string.save)) }
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.cancel))
            }
        }
    }
}
