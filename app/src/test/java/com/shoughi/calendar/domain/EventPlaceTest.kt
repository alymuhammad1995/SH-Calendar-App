package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** The place and the note on an event: taken from the sentence, found by search, kept by a backup. */
class EventPlaceTest {

    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun aPlaceIsTakenOutOfTheSentence() {
        val event = QuickAddParser.parse("بكرة ٩ الصبح تمرين في الجيم", today, LocalTime.of(7, 0))!!
        assertEquals("تمرين", event.title)
        assertEquals("الجيم", event.location)
    }

    @Test
    fun aPlaceWithTwoWordsIsKeptTogether() {
        val event = QuickAddParser.parse("بكرة ٥ العصر دكتور في عيادة النور", today, LocalTime.of(7, 0))!!
        assertEquals("دكتور", event.title)
        assertEquals("عيادة النور", event.location)
    }

    @Test
    fun aSentenceWithoutAPlaceHasNone() {
        val event = QuickAddParser.parse("بكرة ٩ الصبح تمرين", today, LocalTime.of(7, 0))!!
        assertNull(event.location)
    }

    @Test
    fun searchFindsAnEventByItsPlace() {
        val event = CalendarEvent(
            id = 1, title = "تمرين", start = today.atTime(9, 0), location = "الجيم"
        )
        val other = CalendarEvent(id = 2, title = "دكتور", start = today.atTime(17, 0))
        assertEquals(listOf(1L), EventSearch.search(listOf(event, other), "الجيم").map { it.id })
    }

    @Test
    fun searchFindsAnEventByItsNote() {
        val event = CalendarEvent(
            id = 1, title = "اجتماع", start = today.atTime(9, 0), note = "أحضر الملفات"
        )
        assertEquals(listOf(1L), EventSearch.search(listOf(event), "الملفات").map { it.id })
    }

    @Test
    fun searchStillFindsByTitle() {
        val event = CalendarEvent(id = 1, title = "تمرين", start = today.atTime(9, 0), location = "الجيم")
        assertEquals(listOf(1L), EventSearch.search(listOf(event), "تمرين").map { it.id })
    }

    @Test
    fun aBackupKeepsThePlaceAndTheNote() {
        val event = CalendarEvent(
            id = 4,
            title = "دكتور",
            start = LocalDateTime.of(2026, 12, 19, 17, 0),
            note = "أحضر التحاليل",
            location = "عيادة النور"
        )
        val restored = CalendarBackup.decode(
            CalendarBackup.encode(listOf(CalendarInfo(1, "التقويم", 0xFF0E7C74, true)), listOf(event))
        )!!.events.single()
        assertEquals("عيادة النور", restored.location)
        assertEquals("أحضر التحاليل", restored.note)
    }

    @Test
    fun anEventWithoutAPlaceComesBackWithoutOne() {
        val event = CalendarEvent(id = 5, title = "تمرين", start = LocalDateTime.of(2026, 12, 19, 9, 0))
        val restored = CalendarBackup.decode(
            CalendarBackup.encode(listOf(CalendarInfo(1, "التقويم", 0xFF0E7C74, true)), listOf(event))
        )!!.events.single()
        assertNull(restored.location)
        assertNull(restored.note)
        assertTrue(restored.title.isNotBlank())
    }
}
