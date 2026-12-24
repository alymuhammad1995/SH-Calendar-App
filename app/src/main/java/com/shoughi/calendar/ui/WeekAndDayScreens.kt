package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.EventLayout
import com.shoughi.calendar.domain.WeekBars
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.HijriConverter
import java.time.LocalDate
import java.time.LocalDateTime

/** Seven day columns with an hour grid, the whole week at a glance. */
@Composable
fun WeekScreenContent(
    weekStart: LocalDate,
    today: LocalDate,
    events: List<EventRef>,
    selectedDate: LocalDate? = null,
    arabic: Boolean = true,
    hijriAdjustment: Int = 0,
    onSelectDay: (LocalDate) -> Unit = {},
    onEventClick: (Long, LocalDate) -> Unit = { _, _ -> },
    onEventTimeChanged: (Long, java.time.LocalDateTime, Int) -> Unit = { _, _, _ -> },
    /** A hold and drag on empty space asks for an event at that time. */
    onCreateRange: (java.time.LocalDateTime, Int) -> Unit = { _, _ -> },
    onPreviousWeek: () -> Unit = {},
    onNextWeek: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val days = (0..6).map { weekStart.plusDays(it.toLong()) }
    val weekEvents = events.filter { it.start.toLocalDate() in days }
    Column(modifier = modifier.fillMaxSize().testTag("week-screen")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            androidx.compose.material3.IconButton(
                onClick = onPreviousWeek,
                modifier = Modifier.testTag("week-previous")
            ) {
                // Auto-mirrored: in Arabic this draws a right-pointing arrow on the right edge,
                // because the previous week lives to the right when the calendar runs right to left.
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.week_previous)
                )
            }
            Text(
                text = DateNames.digits(weekStart.dayOfMonth, arabic) + " – " +
                    DateNames.digits(weekStart.plusDays(6).dayOfMonth, arabic) + " " +
                    DateNames.gregorianMonth(weekStart.plusDays(6).month, arabic),
                modifier = Modifier.testTag("week-range").periodAnchor(weekStart.toString()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            androidx.compose.material3.IconButton(
                onClick = onNextWeek,
                modifier = Modifier.testTag("week-next")
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.week_next)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            // Same gutter and the same 1dp separators as the grid below: one width calculation for
            // both rows, so a letter always sits over its own column.
            Box(modifier = Modifier.width(HourGutterWidth))
            days.forEachIndexed { dayIndex, day ->
                val isToday = day == today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("day-label-$dayIndex")
                        .clickable { onSelectDay(day) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // The letter carries the day, so it is sized to be read and the row takes the
                    // height it needs: 16sp is where ت and ث stop looking alike on a 320dp phone.
                    Text(
                        text = DateNames.weekday(day.dayOfWeek, arabic, short = true),
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    // Hijri first: this is a Hijri-first app, and the Gregorian dates are already in
                    // the range line above the header.
                    val hijriDay = runCatching { HijriConverter.fromGregorian(day, hijriAdjustment) }.getOrNull()?.day
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isToday) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = hijriDay?.let { DateNames.digits(it, arabic) } ?: "",
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (dayIndex < 6) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    )
                }
            }
        }
        // Whole-day events get their own band above the hours, the way both Google and Apple draw
        // them: an event without a time has no business on an hour grid. One event is one bar across
        // the columns it covers, so a trip from Tuesday to Thursday reads as one thing.
        val bars = remember(events, days) { WeekBars.layout(events, days) }
        val hiddenBars = remember(events, days) { WeekBars.hidden(events, days) }
        if (bars.isNotEmpty() || hiddenBars > 0) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .testTag("all-day-row")
            ) {
                val slot = maxWidth / 7
                val laneHeight = 22.dp
                val lanes = (bars.maxOfOrNull { it.lane } ?: 0) + 1 + if (hiddenBars > 0) 1 else 0
                Box(modifier = Modifier.fillMaxWidth().height(laneHeight * lanes)) {
                    bars.forEach { bar ->
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .offset(x = slot * bar.startIndex, y = laneHeight * bar.lane)
                                .width(slot * bar.span)
                                .height(laneHeight)
                                .padding(horizontal = 1.dp, vertical = 1.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    androidx.compose.ui.graphics.Color(bar.event.colorArgb).copy(alpha = 0.28f)
                                )
                                .clickable { onEventClick(bar.event.id, days[bar.startIndex]) }
                                .testTag("week-bar-${bar.event.id}")
                        ) {
                            Text(
                                text = bar.event.title,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (hiddenBars > 0) {
                        Text(
                            text = "+" + DateNames.digits(hiddenBars, arabic),
                            modifier = Modifier
                                .offset(y = laneHeight * (lanes - 1))
                                .padding(start = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        // The grid ends above the add button rather than running under it: an hour at the bottom of
        // the screen was drawn beneath the button, and no amount of scrolling moved it, because the
        // block sat in the middle of the day rather than at the end of the scroll.
        Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = FabClearance)) {
        Row(modifier = Modifier.fillMaxWidth().fillMaxSize()) {
            HourGutter(arabic = arabic)
            days.forEachIndexed { index, day ->
                DayColumn(
                    events = EventLayout.forDay(events, day),
                    arabic = arabic,
                    showHourLabels = false,
                    date = day,
                    onEventClick = { id -> onEventClick(id, day) },
                    onEventTimeChanged = onEventTimeChanged,
                    onCreateRange = { start, length -> onCreateRange(start, length) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("day-column-$index")
                        .background(
                            if (day == selectedDate) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            else androidx.compose.ui.graphics.Color.Transparent
                        )
                )
                if (index < 6) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    )
                }
            }
        }
        if (weekEvents.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.week_no_events),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        }
    }
}

/** One day, full width, hour by hour. */
@Composable
fun DayScreenContent(
    date: LocalDate,
    events: List<EventRef>,
    arabic: Boolean = true,
    hijriAdjustment: Int = 0,
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
    onEventClick: (Long, LocalDate) -> Unit = { _, _ -> },
    onEventTimeChanged: (Long, java.time.LocalDateTime, Int) -> Unit = { _, _, _ -> },
    /** A hold and drag on empty space asks for an event at that time. */
    onCreateRange: (java.time.LocalDateTime, Int) -> Unit = { _, _ -> },
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val hijri = runCatching { HijriConverter.fromGregorian(date, hijriAdjustment) }.getOrNull()
    Column(modifier = modifier.fillMaxSize().testTag("day-screen")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            androidx.compose.material3.IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.testTag("day-previous")
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.day_previous)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Same rule as the month page: the primary calendar is the big line.
                val gregorianDay = DateNames.digits(date.dayOfMonth, arabic) + " " +
                    DateNames.gregorianMonth(date.month, arabic)
                val hijriDay = hijri?.let {
                    DateNames.digits(it.day, arabic) + " " + DateNames.hijriMonth(it.month, arabic) + " " +
                        DateNames.digits(it.year, arabic)
                } ?: ""
                val hijriPrimary = primaryCalendar == PrimaryCalendar.HIJRI
                Text(
                    text = DateNames.weekday(date.dayOfWeek, arabic) + " " +
                        (if (hijriPrimary) hijriDay else gregorianDay),
                    modifier = Modifier.testTag("day-date").periodAnchor(date.toString()),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (hijriPrimary) gregorianDay else hijriDay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.IconButton(
                onClick = onNextDay,
                modifier = Modifier.testTag("day-next")
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.day_next)
                )
            }
        }
        val allDayToday = remember(events, date) { EventLayout.allDayFor(events, date) }
        if (allDayToday.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("all-day-row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allDayToday.take(3).forEach { event ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onEventClick(event.id, date) }
                            .testTag("all-day-chip-${event.id}-$date"),
                        color = androidx.compose.ui.graphics.Color(event.colorArgb).copy(alpha = 0.28f)
                    ) {
                        Text(
                            text = event.title,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                // The same room as the week grid: the last hour of the day is not drawn under the
                // add button.
                .padding(bottom = FabClearance)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
        ) {
            if (events.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.month_no_events),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            DayColumn(
                events = EventLayout.forDay(events, date),
                arabic = arabic,
                showHourLabels = true,
                date = date,
                onEventClick = { id -> onEventClick(id, date) },
                onEventTimeChanged = onEventTimeChanged,
                onCreateRange = { start, length -> onCreateRange(start, length) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
