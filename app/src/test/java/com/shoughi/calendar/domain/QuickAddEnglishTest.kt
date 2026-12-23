package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * The quick-add sentence is read in both languages, because the app is written in both: the English
 * sheet must never ask him to type Arabic, and the Arabic one must not lose what it already read.
 */
class QuickAddEnglishTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 22) // a Tuesday
    private val now: LocalTime = LocalTime.of(9, 0)

    private fun parse(text: String): QuickEvent? = QuickAddParser.parse(text, today, now)

    @Test
    fun tomorrowAtFiveInTheEvening() {
        val event = parse("tomorrow 5pm dentist")
        assertNotNull("English has to parse: $event", event)
        assertEquals(LocalDate.of(2026, 12, 23), event!!.start.toLocalDate())
        assertEquals(LocalTime.of(17, 0), event.start.toLocalTime())
        assertEquals("dentist", event.title)
    }

    @Test
    fun theSameSentenceWithASpaceBeforePm() {
        val event = parse("tomorrow 5 pm dentist")
        assertEquals(LocalTime.of(17, 0), event!!.start.toLocalTime())
        assertEquals("dentist", event.title)
    }

    @Test
    fun aTwentyFourHourClockNeedsNoSuffix() {
        val event = parse("tomorrow 17:30 dentist")
        assertEquals(LocalTime.of(17, 30), event!!.start.toLocalTime())
        assertEquals("dentist", event.title)
    }

    @Test
    fun aMorningHourWithAm() {
        val event = parse("tomorrow 9am standup")
        assertEquals(LocalTime.of(9, 0), event!!.start.toLocalTime())
        assertEquals("standup", event.title)
    }

    @Test
    fun aDateWrittenWithASlash() {
        val event = parse("25/12 17:00 dinner")
        assertEquals(LocalDate.of(2026, 12, 25), event!!.start.toLocalDate())
        assertEquals(LocalTime.of(17, 0), event.start.toLocalTime())
        assertEquals("dinner", event.title)
    }

    @Test
    fun aDateWrittenWithTheMonthName() {
        val dayFirst = parse("25 December 7pm dinner")
        assertEquals(LocalDate.of(2026, 12, 25), dayFirst!!.start.toLocalDate())
        assertEquals(LocalTime.of(19, 0), dayFirst.start.toLocalTime())
        assertEquals("dinner", dayFirst.title)

        val monthFirst = parse("December 25 at 7 pm dinner")
        assertEquals(LocalDate.of(2026, 12, 25), monthFirst!!.start.toLocalDate())
        assertEquals(LocalTime.of(19, 0), monthFirst.start.toLocalTime())
        assertEquals("dinner", monthFirst.title)
    }

    @Test
    fun aWeekdayNameFindsTheNextOne() {
        val event = parse("Thursday 9am gym")
        assertEquals(DayOfWeek.THURSDAY, event!!.start.dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 24), event.start.toLocalDate())
        assertEquals("gym", event.title)
    }

    @Test
    fun tonightIsThisEvening() {
        val event = parse("tonight dinner with Sara")
        assertEquals(today, event!!.start.toLocalDate())
        assertEquals(20, event.start.hour)
        assertEquals("dinner with Sara", event.title)
    }

    @Test
    fun everyMondayIsAWeeklyRepeat() {
        val event = parse("every monday 6pm gym")
        assertEquals(Recurrence.WEEKLY, event!!.recurrence)
        assertEquals(DayOfWeek.MONDAY, event.start.dayOfWeek)
        assertEquals(LocalTime.of(18, 0), event.start.toLocalTime())
        assertEquals("gym", event.title)
    }

    @Test
    fun everyDayIsADailyRepeat() {
        assertEquals(Recurrence.DAILY, parse("every day 8am walk")!!.recurrence)
        assertEquals(Recurrence.MONTHLY, parse("monthly 8am rent")!!.recurrence)
        assertEquals(Recurrence.YEARLY, parse("yearly 8am renewal")!!.recurrence)
    }

    @Test
    fun theArabicSentenceStillReadsTheSameWay() {
        val event = QuickAddParser.parse("بكرة ٥ العصر دكتور", today, now)
        assertEquals(LocalDate.of(2026, 12, 23), event!!.start.toLocalDate())
        assertEquals(LocalTime.of(17, 0), event.start.toLocalTime())
        assertEquals("دكتور", event.title)
    }

    @Test
    fun everyMondayInArabicToo() {
        val event = QuickAddParser.parse("كل اتنين ٦ المغرب جيم", today, now)
        assertEquals(Recurrence.WEEKLY, event!!.recurrence)
        assertEquals(DayOfWeek.MONDAY, event.start.dayOfWeek)
        assertEquals("جيم", event.title)
    }

    @Test
    fun allDayInArabicIsStillAllDayAndNotADailyRepeat() {
        val event = QuickAddParser.parse("كل اليوم مؤتمر", today, now)
        assertEquals(true, event!!.allDay)
        assertEquals(Recurrence.NONE, event.recurrence)
    }
}
