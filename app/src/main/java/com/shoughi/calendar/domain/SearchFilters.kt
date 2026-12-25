package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import java.time.LocalDate

/**
 * The narrowing of a search: which calendars, how far back and forward, and where.
 *
 * The word is the query; these are the things a word cannot say. A filter that is not set narrows
 * nothing, so an unfiltered search behaves exactly as it did.
 */
data class SearchFilters(
    /** The calendars to look in, or empty for all of them. */
    val calendarIds: Set<Long> = emptySet(),
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    /** A word the place must contain, folded the same way the query is. */
    val place: String = ""
) {
    val isEmpty: Boolean
        get() = calendarIds.isEmpty() && from == null && to == null && place.isBlank()

    fun matches(event: CalendarEvent): Boolean {
        if (calendarIds.isNotEmpty() && event.calendarId !in calendarIds) return false
        val day = event.start.toLocalDate()
        if (from != null && day.isBefore(from)) return false
        if (to != null && day.isAfter(to)) return false
        if (place.isNotBlank()) {
            val wanted = EventSearch.normalize(place)
            val where = event.location?.let { EventSearch.normalize(it) }.orEmpty()
            if (!where.contains(wanted)) return false
        }
        return true
    }

    companion object {
        val NONE = SearchFilters()

        /** The date presets offered as chips, so the arithmetic lives in one place. */
        fun thisMonth(today: LocalDate): SearchFilters = SearchFilters(
            from = today.withDayOfMonth(1),
            to = today.withDayOfMonth(today.lengthOfMonth())
        )

        fun thisYear(today: LocalDate): SearchFilters = SearchFilters(
            from = today.withDayOfYear(1),
            to = today.withDayOfYear(today.lengthOfYear())
        )
    }
}
