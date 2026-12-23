package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** A file the app writes has to be a file the app, and any other calendar, can read back. */
class IcsTest {

    private val zone = ZoneId.of("Africa/Cairo")
    private val event = IcsEvent(
        uid = "sh-1",
        title = "اجتماع; مع الفريق, صباحا",
        start = LocalDateTime.of(2026, 12, 24, 9, 30),
        durationMinutes = 90,
        allDay = false,
        note = "سطر أول\nسطر ثانٍ",
        location = "المكتب",
        recurrence = "WEEKLY",
        until = LocalDate.of(2027, 3, 1),
        exceptions = listOf(LocalDate.of(2027, 1, 7))
    )

    @Test
    fun aWrittenFileReadsBackAsTheSameEvent() {
        val text = Ics.write(listOf(event))
        val read = Ics.read(text, zone)
        assertEquals(1, read.size)
        val back = read.first()
        assertEquals(event.title, back.title)
        assertEquals(event.start, back.start)
        assertEquals(event.durationMinutes, back.durationMinutes)
        assertEquals(event.note, back.note)
        assertEquals(event.location, back.location)
        assertEquals("WEEKLY", back.recurrence)
        assertEquals(event.until, back.until)
        assertEquals(event.exceptions, back.exceptions)
    }

    @Test
    fun aFileIsAVCalendarWithOneEvent() {
        val text = Ics.write(listOf(event))
        assertTrue(text.startsWith("BEGIN:VCALENDAR"))
        assertTrue(text.trimEnd().endsWith("END:VCALENDAR"))
        assertEquals(1, Regex("BEGIN:VEVENT").findAll(text).count())
        assertTrue("timed events are stamped in UTC", text.contains("DTSTART:20261224T073000Z"))
    }

    @Test
    fun anAllDayEventIsADateAndNotAnHour() {
        val allDay = event.copy(start = LocalDateTime.of(2026, 12, 31, 0, 0), allDay = true)
        val text = Ics.write(listOf(allDay))
        assertTrue(text.contains("DTSTART;VALUE=DATE:20261231"))
        val back = Ics.read(text, zone).first()
        assertEquals(LocalDate.of(2026, 12, 31), back.start.toLocalDate())
        assertTrue(back.allDay)
    }

    @Test
    fun aGoogleFileWithFoldedLinesAndFloatingTimesReads() {
        val google = listOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "BEGIN:VEVENT",
            "UID:abc@google.com",
            "DTSTART:20270105T140000",
            "DTEND:20270105T150000",
            "SUMMARY:موعد طبيب الأسنان الذي كتبه جوجل",
            "  في ملف طويل",
            "LOCATION:عيادة",
            "END:VEVENT",
            "END:VCALENDAR"
        ).joinToString("\r\n")
        val read = Ics.read(google, zone)
        assertEquals(1, read.size)
        assertEquals("موعد طبيب الأسنان الذي كتبه جوجل في ملف طويل", read[0].title)
        assertEquals(LocalDateTime.of(2027, 1, 5, 14, 0), read[0].start)
        assertEquals(60, read[0].durationMinutes)
        assertEquals("عيادة", read[0].location)
    }

    @Test
    fun aUtcStampIsReadInThePhonesOwnZone() {
        val text = "BEGIN:VCALENDAR\r\nBEGIN:VEVENT\r\nDTSTART:20261224T073000Z\r\nSUMMARY:x\r\nEND:VEVENT\r\nEND:VCALENDAR\r\n"
        assertEquals(LocalDateTime.of(2026, 12, 24, 9, 30), Ics.read(text, zone).first().start)
    }

    @Test
    fun anEventWithNoSummaryIsStillAnEvent() {
        val text = "BEGIN:VCALENDAR\r\nBEGIN:VEVENT\r\nDTSTART;VALUE=DATE:20261225\r\nEND:VEVENT\r\nEND:VCALENDAR\r\n"
        val read = Ics.read(text, zone)
        assertEquals(1, read.size)
        assertEquals("", read[0].title)
        assertTrue(read[0].allDay)
    }
}
