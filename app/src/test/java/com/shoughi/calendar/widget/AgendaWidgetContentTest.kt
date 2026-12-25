package com.shoughi.calendar.widget

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The agenda widget's lines: the first thing of each day carries the day, the rest carry the hour.
 *
 * A column where the date repeats on every row is a column of wasted words, and a widget has five
 * rows to spend.
 */
class AgendaWidgetContentTest {

    private val today = LocalDate.of(2026, 12, 25)

    private fun row(label: String, title: String) = AgendaWidgetContent.Row(label, title)

    @Test
    fun theFirstThingOfEachDayCarriesTheDay() {
        val rows = AgendaWidgetContent.rows(
            entries = listOf(
                LocalDateTime.of(2026, 12, 25, 10, 0) to "مراجعة",
                LocalDateTime.of(2026, 12, 25, 14, 0) to "غداء",
                LocalDateTime.of(2026, 12, 26, 9, 0) to "اجتماع"
            ),
            today = today,
            arabic = true
        )
        assertEquals(3, rows.size)
        assertTrue(rows[0].label.startsWith("اليوم"))
        assertTrue(rows[1].label.isNotBlank())
        assertTrue(!rows[1].label.startsWith("اليوم"))
        assertTrue(rows[2].label.startsWith("غدًا"))
    }

    @Test
    fun laterDaysAreNamedByTheirDate() {
        val rows = AgendaWidgetContent.rows(
            entries = listOf(LocalDateTime.of(2026, 12, 30, 9, 0) to "طبيب"),
            today = today,
            arabic = true
        )
        assertTrue(rows.single().label.contains("ديسمبر"))
    }

    @Test
    fun onlyTheFirstFewAreKept() {
        val entries = (0..9).map { LocalDateTime.of(2026, 12, 25, 8 + it, 0) to "موعد $it" }
        assertEquals(5, AgendaWidgetContent.rows(entries, today, arabic = true, limit = 5).size)
    }

    @Test
    fun theyAreReadInOrder() {
        val rows = AgendaWidgetContent.rows(
            entries = listOf(
                LocalDateTime.of(2026, 12, 25, 16, 0) to "بعد الظهر",
                LocalDateTime.of(2026, 12, 25, 8, 0) to "الصبح"
            ),
            today = today,
            arabic = true
        )
        assertEquals("الصبح", rows.first().title)
    }

    @Test
    fun anEnglishAppSaysTodayInEnglish() {
        val rows = AgendaWidgetContent.rows(
            entries = listOf(LocalDateTime.of(2026, 12, 25, 10, 0) to "Review"),
            today = today,
            arabic = false
        )
        assertTrue(rows.single().label.startsWith("Today"))
    }
}
