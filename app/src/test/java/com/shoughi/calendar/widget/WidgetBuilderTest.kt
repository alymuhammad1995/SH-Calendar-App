package com.shoughi.calendar.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** What the widget says, decided without a phone. */
class WidgetBuilderTest {

    private val today = LocalDate.of(2026, 12, 18)
    private val now = LocalTime.of(12, 0)

    private fun event(day: LocalDate, hour: Int, title: String, minutes: Int = 60) = WidgetEvent(
        start = LocalDateTime.of(day, LocalTime.of(hour, 0)),
        end = LocalDateTime.of(day, LocalTime.of(hour, 0)).plusMinutes(minutes.toLong()),
        title = title,
        colorArgb = 0xFF0F766E
    )

    @Test
    fun whatIsOverIsLeftOutAndTomorrowIsMarked() {
        val content = WidgetBuilder.build(
            today, now,
            listOf(
                event(today, 9, "انتهى"),
                event(today, 14, "بعد الضهر"),
                event(today.plusDays(1), 9, "بكرة")
            )
        )
        assertEquals(listOf("بعد الضهر", "بكرة"), content.lines.map { it.title })
        assertEquals("", content.lines[0].dayPrefix)
        assertEquals("غداً", content.lines[1].dayPrefix)
    }

    @Test
    fun anEventThatEndsRightNowIsStillAhead() {
        val content = WidgetBuilder.build(today, now, listOf(event(today, 11, "لسه خلص")))
        assertEquals(1, content.lines.size)
    }

    @Test
    fun onlyFourLinesAndTheSoonestOnes() {
        val many = (8..20).map { event(today, it, "حدث $it") }
        val content = WidgetBuilder.build(today, now, many)
        assertEquals(4, content.lines.size)
        // The eleven o'clock event ends exactly now, so it is still ahead.
        assertEquals(listOf("حدث 11", "حدث 12", "حدث 13", "حدث 14"), content.lines.map { it.title })
    }

    @Test
    fun anEmptyDaySaysSo() {
        val content = WidgetBuilder.build(today, now, emptyList())
        assertTrue(content.lines.isEmpty())
        assertEquals("لا مواعيد", content.emptyText)
    }

    @Test
    fun theWidgetReadsTheCalendarHeSetAsPrimary() {
        // Hijri is the shipped default, so the widget leads with the Hijri date and carries the
        // Gregorian one under it.
        val hijriFirst = WidgetBuilder.build(today, now, emptyList())
        assertTrue("header was " + hijriFirst.header, hijriFirst.header.contains("١٤٤٨"))
        assertTrue("second line was " + hijriFirst.hijri, hijriFirst.hijri.contains("ديسمبر"))
        assertTrue("second line was " + hijriFirst.hijri, hijriFirst.hijri.contains("١٨"))

        val gregorianFirst = WidgetBuilder.build(
            today, now, emptyList(),
            primaryCalendar = com.shoughi.calendar.ui.PrimaryCalendar.GREGORIAN
        )
        assertTrue("header was " + gregorianFirst.header, gregorianFirst.header.contains("ديسمبر"))
        assertTrue("header was " + gregorianFirst.header, gregorianFirst.header.contains("١٨"))
        assertTrue("second line was " + gregorianFirst.hijri, gregorianFirst.hijri.contains("١٤٤٨"))
    }
}
