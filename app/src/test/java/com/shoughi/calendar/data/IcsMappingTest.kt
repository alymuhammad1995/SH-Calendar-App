package com.shoughi.calendar.data

import com.shoughi.calendar.domain.Ics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** An event goes out to a file and comes back as the same event on the calendar. */
class IcsMappingTest {

    private val zone = ZoneId.of("Africa/Cairo")

    private val row = EventEntity(
        id = 7,
        title = "عشاء مع العائلة",
        startAt = LocalDateTime.of(2026, 12, 24, 20, 0).atZone(zone).toInstant().toEpochMilli(),
        durationMinutes = 120,
        calendarId = 2,
        note = "مطعم",
        location = "الزمالك",
        recurrence = "MONTHLY",
        until = "2027-06-30",
        exceptions = "2027-02-24,2027-04-24"
    )

    @Test
    fun aRowBecomesAnEventInThePhonesOwnClock() {
        val ics = IcsMapping.toIcs(row, zone)
        assertEquals("عشاء مع العائلة", ics.title)
        assertEquals(LocalDateTime.of(2026, 12, 24, 20, 0), ics.start)
        assertEquals(120, ics.durationMinutes)
        assertEquals("MONTHLY", ics.recurrence)
        assertEquals(LocalDate.of(2027, 6, 30), ics.until)
        assertEquals(listOf(LocalDate.of(2027, 2, 24), LocalDate.of(2027, 4, 24)), ics.exceptions)
    }

    @Test
    fun aFileBecomesARowInTheCalendarItWasImportedInto() {
        val ics = IcsMapping.toIcs(row, zone)
        val text = Ics.write(listOf(ics))
        val back = IcsMapping.toEntity(Ics.read(text, zone).first(), calendarId = 5, zone = zone)
        assertEquals(row.title, back.title)
        assertEquals(row.startAt, back.startAt)
        assertEquals(row.durationMinutes, back.durationMinutes)
        assertEquals(5L, back.calendarId)
        assertEquals("MONTHLY", back.recurrence)
        assertEquals("2027-06-30", back.until)
        assertEquals("2027-02-24,2027-04-24", back.exceptions)
    }

    @Test
    fun anAllDayEventKeepsItsDay() {
        val allDay = row.copy(allDay = true, startAt = LocalDateTime.of(2027, 1, 1, 0, 0)
            .atZone(zone).toInstant().toEpochMilli())
        val back = IcsMapping.toEntity(IcsMapping.toIcs(allDay, zone), calendarId = 1, zone = zone)
        assertTrue(back.allDay)
        assertEquals(allDay.startAt, back.startAt)
    }
}
