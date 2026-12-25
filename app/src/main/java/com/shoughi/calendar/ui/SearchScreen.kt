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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.CalendarInfo
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.EventSearch
import com.shoughi.calendar.domain.SearchRecents

/**
 * Search across every event by its title, in Arabic or English, with the Arabic letters folded so a
 * title typed with أ is found by a query typed with ا. Tapping a result opens that day.
 *
 * Before a letter is typed the screen is not empty: it shows the last few searches, and for someone
 * who has never searched, what is coming up. That is what the iPhone's Calendar does, and an empty
 * page with a cursor in it is the one state that gives a reader nothing to act on.
 */
@Composable
fun SearchScreen(
    events: List<EventRef>,
    calendars: List<CalendarInfo> = emptyList(),
    arabic: Boolean = true,
    hijriAdjustment: Int = 0,
    onBack: () -> Unit = {},
    onOpenResult: (EventRef) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    // The narrowing: which calendars, how far back and forward, and where.
    var calendarsChosen by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var range by remember { mutableStateOf<RangePreset>(RangePreset.ANY) }
    var place by remember { mutableStateOf("") }
    var filtersOpen by remember { mutableStateOf(false) }
    val today = java.time.LocalDate.now()
    val filters = remember(calendarsChosen, range, place) {
        val base = when (range) {
            RangePreset.ANY -> com.shoughi.calendar.domain.SearchFilters(calendarIds = calendarsChosen, place = place)
            RangePreset.MONTH -> com.shoughi.calendar.domain.SearchFilters.thisMonth(today)
                .copy(calendarIds = calendarsChosen, place = place)
            RangePreset.YEAR -> com.shoughi.calendar.domain.SearchFilters.thisYear(today)
                .copy(calendarIds = calendarsChosen, place = place)
        }
        base
    }
    val context = LocalContext.current
    var recents by remember { mutableStateOf(SearchRecents.get(context)) }
    val upcoming = remember(events) {
        val now = java.time.LocalDateTime.now()
        events.filter { it.start.isAfter(now.minusHours(1)) }.sortedBy { it.start }.take(6)
    }
    // The field takes focus as the screen opens, so the keyboard is up and typing lands in it
    // without a second tap. Without this the field was never focused and text input went nowhere.
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val results = remember(query, events, hijriAdjustment, filters) {
        val matching = EventSearch.search(
            events.map { event ->
                com.shoughi.calendar.data.CalendarEvent(
                    id = event.id,
                    title = event.title,
                    start = event.start,
                    durationMinutes = event.durationMinutes,
                    // The place and the note travel with the event: searching the place is the whole
                    // reason they are here, and dropping them at this hand-off made that search find
                    // nothing while the domain search looked right on its own.
                    note = event.note,
                    location = event.location,
                    reminders = emptyList(),
                    calendarId = event.calendarId
                )
            },
            query,
            hijriAdjustment = hijriAdjustment,
            filters = filters
        ).map { it.id }
        events.filter { it.id in matching }.sortedWith(compareBy({ it.start }, { it.id }))
    }

    Column(modifier = modifier.fillMaxSize().testTag("search-screen")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("search-back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .testTag("search-field"),
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
            )
        }
        // The filters sit under the field, in one line until he opens them: a search screen that
        // opens on a wall of controls is a search screen nobody types into.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            androidx.compose.material3.FilterChip(
                selected = filtersOpen || !filters.isEmpty,
                onClick = { filtersOpen = !filtersOpen },
                label = { Text(stringResource(R.string.search_filters)) },
                modifier = Modifier.testTag("search-filters")
            )
            if (!filters.isEmpty) {
                Text(
                    text = stringResource(R.string.search_filters_on),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (filtersOpen) {
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                calendars.forEach { calendar ->
                    androidx.compose.material3.FilterChip(
                        selected = calendar.id in calendarsChosen,
                        onClick = {
                            calendarsChosen = if (calendar.id in calendarsChosen) {
                                calendarsChosen - calendar.id
                            } else {
                                calendarsChosen + calendar.id
                            }
                        },
                        label = { Text(calendar.name) },
                        modifier = Modifier.testTag("search-calendar-${calendar.id}")
                    )
                }
            }
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RangePreset.entries.forEach { preset ->
                    androidx.compose.material3.FilterChip(
                        selected = range == preset,
                        onClick = { range = preset },
                        label = {
                            Text(
                                stringResource(
                                    when (preset) {
                                        RangePreset.ANY -> R.string.search_range_any
                                        RangePreset.MONTH -> R.string.search_range_month
                                        RangePreset.YEAR -> R.string.search_range_year
                                    }
                                )
                            )
                        },
                        modifier = Modifier.testTag("search-range-${preset.name}")
                    )
                }
            }
            OutlinedTextField(
                value = place,
                onValueChange = { place = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("search-place"),
                placeholder = { Text(stringResource(R.string.search_place)) },
                singleLine = true
            )
        }
        when {
            query.isBlank() && recents.isNotEmpty() -> {
                SearchSectionHeader(text = stringResource(R.string.search_recent), tag = "search-recent-header")
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("search-recents"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(recents, key = { it }) { recent ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { query = recent }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("search-recent"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = recent,
                                modifier = Modifier.padding(start = 10.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            query.isBlank() -> {
                // Never searched: what is coming up is the useful thing to show.
                SearchSectionHeader(text = stringResource(R.string.agenda_title), tag = "search-upcoming-header")
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("search-upcoming"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(upcoming, key = { "${it.id}-${it.start}" }) { event ->
                        SearchResultRow(event = event, arabic = arabic, onClick = { onOpenResult(event) })
                    }
                }
            }
            results.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.search_no_results),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("search-empty")
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("search-results"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(results, key = { "${it.id}-${it.start}" }) { event ->
                        SearchResultRow(
                            event = event,
                            arabic = arabic,
                            onClick = {
                                // A search that was acted on is a search worth remembering.
                                recents = SearchRecents.add(context, query)
                                onOpenResult(event)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(text: String, tag: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 4.dp)
            .testTag(tag),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** One event in a list: its colour, its name, and the day and time it falls on. */
@Composable
private fun SearchResultRow(event: EventRef, arabic: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag("search-result"),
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
                    .background(Color(event.colorArgb), RoundedCornerShape(2.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    modifier = Modifier.testTag("search-result-title"),
                    fontSize = AgendaMetrics.titleSize,
                    lineHeight = AgendaMetrics.titleLineHeight,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateNames.weekday(event.start.dayOfWeek, arabic) + " " +
                        DateNames.digits(event.start.dayOfMonth, arabic) + " " +
                        DateNames.gregorianMonth(event.start.month, arabic) + " · " +
                        DateNames.clockCompact(event.start.hour, event.start.minute, arabic),
                    fontSize = AgendaMetrics.timeSize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** How far back and forward the search looks, offered as three chips rather than two date fields. */
private enum class RangePreset { ANY, MONTH, YEAR }
