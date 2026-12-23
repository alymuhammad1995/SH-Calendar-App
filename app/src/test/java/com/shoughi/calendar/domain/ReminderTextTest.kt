package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** A reminder says the Hijri day as well as the clock, and says it with a comma, not a dot. */
class ReminderTextTest {

    @Test
    fun theHijriDayComesFirstThenTheClock() {
        val date = HijriConverter.toGregorian(HijriDate(1448, 7, 10))
        val text = ReminderText.body(date, LocalTime.of(19, 0))
        assertTrue("the Hijri day: $text", text.startsWith("١٠ رجب"))
        assertTrue("and the clock after it: $text", text.contains("٧:٠٠ م"))
        assertTrue("separated by a comma rather than a dot: $text", text.contains("، "))
        assertTrue("no middle dot anywhere: $text", !text.contains("·"))
    }

    @Test
    fun theSightingShiftMovesTheDayInTheReminder() {
        val date = HijriConverter.toGregorian(HijriDate(1448, 7, 10))
        assertEquals("١١ رجب، ٧:٠٠ م", ReminderText.body(date, LocalTime.of(19, 0), hijriAdjustment = 1))
    }

    /**
     * The other direction: an English reminder is written in English, with Western digits and a
     * plain comma, so the notification never arrives half in Arabic.
     */
    @Test
    fun aReminderInEnglishIsWrittenInEnglish() {
        val date = HijriConverter.toGregorian(HijriDate(1448, 7, 10))
        val text = ReminderText.body(date, LocalTime.of(19, 0), arabic = false)
        assertTrue("English digits: $text", text.contains("10"))
        assertTrue("the month's English name: $text", text.contains("Rajab"))
        assertTrue("a plain comma: $text", text.contains(", "))
        assertTrue("no Arabic comma left in it: $text", !text.contains("،"))
        assertTrue("no Arabic-Indic digits: $text", !Regex("[٠-٩]").containsMatchIn(text))
    }

    @Test
    fun anAllDayReminderHasNoClock() {
        val date = LocalDate.of(2027, 2, 8)
        val text = ReminderText.body(date, null)
        assertEquals("١ رمضان", text)
    }
}
