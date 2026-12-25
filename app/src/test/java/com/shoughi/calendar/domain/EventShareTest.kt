package com.shoughi.calendar.domain

import java.time.LocalDateTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** An event as text to send: what it is, when it is in both calendars, and where. */
class EventShareTest {

    private val start = LocalDateTime.of(2026, 12, 24, 9, 0)

    private fun text(
        allDay: Boolean = false,
        location: String? = "نادي النيل",
        note: String? = "مع أحمد",
        url: String? = null,
        arabic: Boolean = true
    ) = EventShare.text(
        title = "مراجعة",
        start = start,
        durationMinutes = 60,
        allDay = allDay,
        location = location,
        note = note,
        url = url,
        arabic = arabic
    )

    @Test
    fun theTitleComesFirst() {
        assertTrue(text().startsWith("مراجعة"))
    }

    @Test
    fun theDayIsInBothCalendars() {
        val shared = text()
        assertTrue(shared.contains("ديسمبر"))
        assertTrue(shared.contains("·"))
    }

    @Test
    fun theHoursAreWritten() {
        val shared = text()
        assertTrue(shared.contains("–"))
    }

    @Test
    fun aWholeDayEventSaysSoInsteadOfHours() {
        val shared = text(allDay = true)
        assertTrue(shared.contains("يوم كامل"))
        assertFalse(shared.contains("–"))
    }

    @Test
    fun aFieldTheEventDoesNotHaveIsNotWritten() {
        val bare = text(location = null, note = null, url = null)
        assertFalse(bare.contains("نادي النيل"))
        assertFalse(bare.contains("مع أحمد"))
    }

    @Test
    fun aLinkIsCarried() {
        assertTrue(text(url = "https://example.com/x").contains("https://example.com/x"))
    }

    @Test
    fun anEnglishAppWritesEnglish() {
        val shared = text(arabic = false)
        assertTrue(shared.contains("December"))
        assertFalse(shared.contains("يوم كامل"))
    }
}
