package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Searching a Hijri calendar by its own dates: "رمضان", "١٠ رجب", "رجب ١٤٤٨". */
class EventSearchHijriTest {

    private val firstOfRamadan = HijriConverter.toGregorian(HijriDate(1448, 9, 1))
    private val tenthOfRajab = HijriConverter.toGregorian(HijriDate(1448, 7, 10))
    private val eleventhOfRajab = HijriConverter.toGregorian(HijriDate(1448, 7, 11))

    private fun event(id: Long, title: String, date: LocalDate) =
        CalendarEvent(id = id, title = title, start = LocalDateTime.of(date, java.time.LocalTime.of(9, 0)))

    private val events = listOf(
        event(1, "إفطار", firstOfRamadan),
        event(2, "اجتماع", tenthOfRajab),
        event(3, "دكتور", eleventhOfRajab)
    )

    @Test
    fun aHijriMonthFindsEveryEventInIt() {
        val found = EventSearch.search(events, "رمضان")
        assertEquals(listOf(1L), found.map { it.id })
    }

    @Test
    fun aHijriDayAndMonthFindThatDayOnly() {
        val found = EventSearch.search(events, "١٠ رجب")
        assertEquals(listOf(2L), found.map { it.id })
    }

    @Test
    fun aMonthAndAYearFindThatYearsMonth() {
        val found = EventSearch.search(events, "رجب ١٤٤٨")
        assertEquals(listOf(2L, 3L), found.map { it.id })
        val nextYear = EventSearch.search(events, "رجب ١٤٤٩")
        assertTrue("a year with nothing in it finds nothing: $nextYear", nextYear.isEmpty())
    }

    @Test
    fun theSightingShiftMovesWhatAHijriQueryFinds() {
        // With the calendar a day later, the day the table calls 10 Rajab is 11 Rajab, so a search
        // for the eleventh finds it and a search for the tenth no longer does.
        assertEquals(listOf(2L), EventSearch.search(events, "١١ رجب", hijriAdjustment = 1).map { it.id })
        assertTrue(
            "the tenth has moved on: " + EventSearch.search(events, "١٠ رجب", hijriAdjustment = 1),
            EventSearch.search(events, "١٠ رجب", hijriAdjustment = 1).isEmpty()
        )
    }

    @Test
    fun aTitleQueryStillWorksTheSameWay() {
        assertEquals(listOf(2L), EventSearch.search(events, "اجتماع").map { it.id })
        assertTrue(EventSearch.search(events, "لا شيء").isEmpty())
        assertTrue(EventSearch.search(events, "  ").isEmpty())
    }
}
