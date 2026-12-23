package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** A backup has to come back exactly as it went in, or it is not a backup. */
class CalendarBackupTest {

    private val calendars = listOf(
        CalendarInfo(1, "التقويم", 0xFF0E7C74, visible = true),
        CalendarInfo(2, "شغل", 0xFF2F6FED, visible = false)
    )

    private val events = listOf(
        CalendarEvent(
            id = 7,
            title = "اجتماع الفريق — الربع الرابع",
            start = LocalDateTime.of(2026, 12, 21, 9, 30),
            durationMinutes = 90,
            reminders = listOf(10, 60),
            calendarId = 2,
            recurrence = Recurrence.WEEKLY,
            exceptions = setOf(LocalDate.of(2026, 12, 28)),
            until = LocalDate.of(2027, 3, 1)
        ),
        CalendarEvent(
            id = 8,
            title = "دكتور",
            start = LocalDateTime.of(2026, 12, 19, 17, 0),
            durationMinutes = 45,
            reminders = emptyList(),
            calendarId = 1
        )
    )

    @Test
    fun aWholeDayEventComesBackAsAWholeDayEvent() {
        val trip = CalendarEvent(
            id = 9,
            title = "سفر",
            start = LocalDateTime.of(2026, 12, 20, 0, 0),
            durationMinutes = 1440 * 3,
            allDay = true,
            reminders = emptyList(),
            calendarId = 1
        )
        val restored = CalendarBackup.decode(CalendarBackup.encode(calendars, listOf(trip)))!!.events.single()
        assertTrue("a whole-day event must not come back timed", restored.allDay)
        assertEquals(1440 * 3, restored.durationMinutes)
        assertEquals(trip.start, restored.start)
    }

    @Test
    fun aRoundTripKeepsEveryEventAndEveryField() {
        val restored = CalendarBackup.decode(CalendarBackup.encode(calendars, events))
        assertEquals(CalendarBackup.FORMAT_VERSION, restored?.version)
        assertEquals(calendars, restored?.calendars)
        assertEquals(events.size, restored?.events?.size)
        assertEquals(events[0].title, restored?.events?.get(0)?.title)
        assertEquals(events[0].start, restored?.events?.get(0)?.start)
        assertEquals(90, restored?.events?.get(0)?.durationMinutes)
        assertEquals(listOf(10, 60), restored?.events?.get(0)?.reminders)
        assertEquals(2L, restored?.events?.get(0)?.calendarId)
        assertEquals(Recurrence.WEEKLY, restored?.events?.get(0)?.recurrence)
        assertEquals(setOf(LocalDate.of(2026, 12, 28)), restored?.events?.get(0)?.exceptions)
        assertEquals(LocalDate.of(2027, 3, 1), restored?.events?.get(0)?.until)
        assertEquals(events[1], restored?.events?.get(1))
    }

    @Test
    fun theHijriShiftTravelsWithTheFile() {
        val shifted = CalendarBackup.encode(calendars, events, hijriAdjustment = 2)
        assertEquals(2, CalendarBackup.decode(shifted)?.hijriAdjustment)
        val unshifted = CalendarBackup.encode(calendars, events)
        assertEquals("a file with no shift in it restores as unshifted", 0, CalendarBackup.decode(unshifted)?.hijriAdjustment)
    }

    @Test
    fun anEmptyBackupRoundTrips() {
        val restored = CalendarBackup.decode(CalendarBackup.encode(emptyList(), emptyList()))
        assertTrue(restored!!.calendars.isEmpty())
        assertTrue(restored.events.isEmpty())
    }

    @Test
    fun aFileFromAnotherVersionIsRefusedRatherThanMisread() {
        val future = CalendarBackup.encode(calendars, events).replace("\"version\": 1", "\"version\": 99")
        assertNull(CalendarBackup.decode(future))
    }

    @Test
    fun junkIsRefused() {
        assertNull(CalendarBackup.decode("not json at all"))
        assertNull(CalendarBackup.decode(""))
        assertNull(CalendarBackup.decode("{\"app\":\"SH-Calendar\"}"))
    }

    @Test
    fun theFileSaysWhatItIs() {
        val text = CalendarBackup.encode(calendars, events)
        assertTrue(text.contains("\"app\": \"SH-Calendar\""))
        assertTrue(text.contains("\"version\": ${CalendarBackup.FORMAT_VERSION}"))
        assertTrue("Arabic has to survive as itself", text.contains("اجتماع الفريق"))
    }
}
