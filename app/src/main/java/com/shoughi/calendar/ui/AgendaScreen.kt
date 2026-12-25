package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.HijriConverter
import java.time.LocalDate

/**
 * The sizes the agenda draws at, named and public so [YearMetricsTest] can hold them: the title is
 * the line that carries the row and the time is the line under it.
 */
object AgendaMetrics {
    val titleSize = 15.sp
    val titleLineHeight = 20.sp
    val timeSize = 11.sp
    val dayHeaderSize = 13.sp
    val colorBarWidth = 3.dp
    val colorBarHeight = 34.dp
    /** Room under the last row so the add button never sits on top of an event. */
    val listBottomPadding = 96.dp
}

/**
 * Everything coming up in one list, day by day, from the anchor date forward. The month and week
 * views answer "what does this period look like"; this one answers "what is next".
 */
@Composable
fun AgendaScreenContent(
    anchor: LocalDate,
    events: List<EventRef>,
    arabic: Boolean = true,
    hijriAdjustment: Int = 0,
    daysAhead: Long = 60,
    /** Called when the list is close to its end: the agenda goes on as far as he scrolls. */
    onExtend: () -> Unit = {},
    onEventClick: (Long, LocalDate) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val end = anchor.plusDays(daysAhead)
    val upcoming = events
        .filter { it.start.toLocalDate() >= anchor && it.start.toLocalDate() <= end }
        .sortedWith(compareBy({ it.start }, { it.id }))
    val grouped = upcoming.groupBy { it.start.toLocalDate() }

    Column(modifier = modifier.fillMaxSize().testTag("agenda-screen")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.agenda_title),
                modifier = Modifier.testTag("agenda-title"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (grouped.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.agenda_count, DateNames.digits(upcoming.size, arabic)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (grouped.isEmpty()) {
            EmptyAgenda(modifier = Modifier.fillMaxSize().testTag("agenda-empty"))
        } else {
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            // Nothing after the last day is a wall; the agenda asks for another stretch of days
            // when he gets near the end, so it never stops at a month or a year.
            androidx.compose.runtime.LaunchedEffect(listState, grouped.size, upcoming.size) {
                androidx.compose.runtime.snapshotFlow {
                    val info = listState.layoutInfo
                    val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                    info.totalItemsCount > 0 && last >= info.totalItemsCount - 6
                }.collect { nearEnd -> if (nearEnd) onExtend() }
            }
            LazyColumn(
                state = listState,
                // The list ends above the add button: a row drawn under it reads as a clipped row.
                modifier = Modifier.fillMaxSize().padding(bottom = 76.dp).testTag("agenda-list"),
                contentPadding = PaddingValues(
                    start = 10.dp,
                    end = 10.dp,
                    bottom = AgendaMetrics.listBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                grouped.forEach { (date, dayEvents) ->
                    item(key = "day-$date") {
                        AgendaDayHeader(
                            date = date,
                            today = anchor,
                            arabic = arabic,
                            hijriAdjustment = hijriAdjustment
                        )
                    }
                    items(dayEvents, key = { "${it.id}-${it.start}" }) { entry ->
                        AgendaRow(
                            entry = entry,
                            arabic = arabic,
                            onEventClick = onEventClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAgenda(modifier: Modifier = Modifier) {
    Box(modifier = modifier.padding(bottom = 80.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.EventAvailable,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Text(
                text = stringResource(R.string.agenda_empty),
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.agenda_empty_hint),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AgendaDayHeader(
    date: LocalDate,
    today: LocalDate,
    arabic: Boolean,
    hijriAdjustment: Int,
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN
) {
    val hijri = runCatching { HijriConverter.fromGregorian(date, hijriAdjustment) }.getOrNull()
    // Today and tomorrow say so in words; a date the reader has to work out is a date they misread.
    val lead = when (date) {
        today -> stringResource(R.string.date_today)
        today.plusDays(1) -> stringResource(R.string.date_tomorrow)
        else -> DateNames.weekday(date.dayOfWeek, arabic)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp, start = 4.dp, end = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val gregorianDay = DateNames.digits(date.dayOfMonth, arabic) + " " +
                DateNames.gregorianMonth(date.month, arabic)
            val hijriDay = hijri?.let { DateNames.digits(it.day, arabic) + " " + DateNames.hijriMonth(it.month, arabic) } ?: ""
            Text(
                text = lead + " " + if (primaryCalendar == PrimaryCalendar.HIJRI) hijriDay else gregorianDay,
                style = MaterialTheme.typography.labelLarge,
                fontSize = AgendaMetrics.dayHeaderSize,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("agenda-day-$date")
            )
            if (hijri != null) {
                Text(
                    text = "  ·  " + if (primaryCalendar == PrimaryCalendar.HIJRI) gregorianDay else hijriDay,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AgendaRow(
    entry: EventRef,
    arabic: Boolean,
    onEventClick: (Long, LocalDate) -> Unit
) {
    val date = entry.start.toLocalDate()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onEventClick(entry.id, date) }
            .testTag("agenda-row-${entry.id}-${entry.start}"),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .padding(end = 10.dp)
                    .width(AgendaMetrics.colorBarWidth)
                    .height(AgendaMetrics.colorBarHeight)
                    .background(
                        Color(entry.colorArgb),
                        RoundedCornerShape(2.dp)
                    )
            )
            // The title takes the width it needs and the time sits under it: the row belongs to the
            // event, not to the clock.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    modifier = Modifier.testTag("agenda-event-title"),
                    fontSize = AgendaMetrics.titleSize,
                    lineHeight = AgendaMetrics.titleLineHeight,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                entry.location?.takeIf { it.isNotBlank() }?.let { place ->
                    Text(
                        text = place,
                        modifier = Modifier.padding(top = 1.dp).testTag("agenda-event-location"),
                        fontSize = AgendaMetrics.timeSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (entry.allDay) {
                    // A whole-day event says so instead of printing a time it does not have.
                    val allDayWords = stringResource(R.string.event_all_day)
                    Text(
                        text = allDayWords,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .testTag("agenda-event-time")
                            .semantics { contentDescription = allDayWords },
                        fontSize = AgendaMetrics.timeSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .testTag("agenda-event-time")
                            .semantics {
                                contentDescription = DateNames.clockRange(
                                    startHour = entry.start.hour,
                                    startMinute = entry.start.minute,
                                    endHour = entry.end.hour,
                                    endMinute = entry.end.minute,
                                    arabic = arabic
                                )
                            }
                    ) {
                        Text(
                            // ١٠ ص rather than ١٠:٠٠ ص: two Arabic-Indic zeros at this size read as
                            // an ellipsis, and the row said "١٠:.. ص".
                            text = DateNames.clockCompact(entry.start.hour, entry.start.minute, arabic),
                            fontSize = AgendaMetrics.timeSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = " – ",
                            fontSize = AgendaMetrics.timeSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = DateNames.clockCompact(entry.end.hour, entry.end.minute, arabic),
                            fontSize = AgendaMetrics.timeSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        // An event that keeps its own clock says which one, but only when it is not
                        // the clock in his hand: a Cairo event in Cairo needs no explanation.
                        entry.zone?.takeIf { it != java.time.ZoneId.systemDefault().id }?.let { id ->
                            Text(
                                text = " · " + id.substringAfterLast('/').replace('_', ' '),
                                fontSize = AgendaMetrics.timeSize,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
