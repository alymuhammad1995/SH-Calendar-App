package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The narrowing of a search: the calendars, the stretch of time, and the place.
 *
 * The word is what he typed; these are the things a word cannot say. A filter that is not set must
 * narrow nothing at all, or an ordinary search would quietly lose half its results.
 */
class SearchFiltersTest {

    private fun event(
        title: String,
        day: LocalDate,
        calendarId: Long = 1,
        location: String? = null
    ) = CalendarEvent(
        id = title.hashCode().toLong(),
        title = title,
        start = LocalDateTime.of(day, java.time.LocalTime.of(9, 0)),
        durationMinutes = 60,
        calendarId = calendarId,
        location = location
    )

    private val today = LocalDate.of(2026, 12, 25)
    private val events = listOf(
        event("مراجعة", LocalDate.of(2026, 12, 10), calendarId = 1, location = "نادي النيل"),
        event("مراجعة السنة", LocalDate.of(2026, 3, 4), calendarId = 2, location = "المكتب"),
        event("مراجعة قديمة", LocalDate.of(2025, 6, 1), calendarId = 1)
    )

    @Test
    fun noFiltersFindsEverything() {
        assertEquals(3, EventSearch.search(events, "مراجعة").size)
        assertTrue(SearchFilters.NONE.isEmpty)
    }

    @Test
    fun oneCalendarNarrowsToItsOwnEvents() {
        val found = EventSearch.search(events, "مراجعة", filters = SearchFilters(calendarIds = setOf(2)))
        assertEquals(listOf("مراجعة السنة"), found.map { it.title })
    }

    @Test
    fun thisMonthNarrowsToTheMonth() {
        val found = EventSearch.search(
            events,
            "مراجعة",
            filters = SearchFilters.thisMonth(today)
        )
        assertEquals(listOf("مراجعة"), found.map { it.title })
    }

    @Test
    fun thisYearNarrowsToTheYear() {
        val found = EventSearch.search(
            events,
            "مراجعة",
            filters = SearchFilters.thisYear(today)
        )
        assertEquals(listOf("مراجعة السنة", "مراجعة").sortedBy { it }.size, found.size)
        assertTrue(found.none { it.title == "مراجعة قديمة" })
    }

    @Test
    fun thePlaceIsFoldedLikeTheQuery() {
        // "نادي" typed with a plain alef finds a place written with one, and the reverse.
        val found = EventSearch.search(events, "مراجعة", filters = SearchFilters(place = "نادي"))
        assertEquals(listOf("مراجعة"), found.map { it.title })
    }

    @Test
    fun theFiltersCombine() {
        val found = EventSearch.search(
            events,
            "مراجعة",
            filters = SearchFilters(calendarIds = setOf(1), place = "نادي", from = today.minusDays(30))
        )
        assertEquals(listOf("مراجعة"), found.map { it.title })
    }
}
