package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class QuickAddParserTest {

    private val today = LocalDate.of(2026, 12, 16) // Wednesday
    private val now = LocalTime.of(10, 15)

    private fun parse(text: String) = QuickAddParser.parse(text, today, now)

    @Test
    fun theSpecSentenceIsTomorrowAtFiveInTheAfternoon() {
        val event = parse("بكرة ٥ العصر دكتور")!!
        assertEquals("دكتور", event.title)
        assertEquals(LocalDate.of(2026, 12, 17), event.start.toLocalDate())
        assertEquals(17, event.start.hour)
        assertEquals(0, event.start.minute)
    }

    @Test
    fun todayInTheMorning() {
        val event = parse("اليوم ٩ الصبح اجتماع")!!
        assertEquals("اجتماع", event.title)
        assertEquals(today, event.start.toLocalDate())
        assertEquals(9, event.start.hour)
    }

    @Test
    fun dayAfterTomorrowAtNoon() {
        val event = parse("بعد بكرة ١٢ الظهر مشوار")!!
        assertEquals("مشوار", event.title)
        assertEquals(LocalDate.of(2026, 12, 18), event.start.toLocalDate())
        assertEquals(12, event.start.hour)
    }

    @Test
    fun nextFridayEvening() {
        val event = parse("الجمعة ٧ مساء عشاء")!!
        assertEquals("عشاء", event.title)
        assertEquals(java.time.DayOfWeek.FRIDAY, event.start.dayOfWeek)
        assertEquals(19, event.start.hour)
    }

    @Test
    fun explicitDayAndMonth() {
        val event = parse("٢٥/١٢ عيد ميلاد")!!
        assertEquals("عيد ميلاد", event.title)
        assertEquals(LocalDate.of(2026, 12, 25), event.start.toLocalDate())
    }

    @Test
    fun halfPastWithArabicIndicDigits() {
        val event = parse("بكرة ٥:٣٠ العصر تمرين")!!
        assertEquals("تمرين", event.title)
        assertEquals(17, event.start.hour)
        assertEquals(30, event.start.minute)
    }

    @Test
    fun titleOnlyFallsBackToTheNextFullHour() {
        val event = parse("قهوة مع سارة")!!
        assertEquals("قهوة مع سارة", event.title)
        assertEquals(today, event.start.toLocalDate())
        assertEquals(11, event.start.hour)
        assertEquals(0, event.start.minute)
    }

    @Test
    fun blankInputIsRejected() {
        assertNull(parse("   "))
    }

    @Test
    fun reminderDefaultsToTenMinutes() {
        assertEquals(10, parse("بكرة ٥ العصر دكتور")!!.reminderMinutesBefore)
    }

    @Test
    fun normalisationMapsArabicIndicDigits() {
        assertEquals("2026", QuickAddParser.normalize("٢٠٢٦"))
        assertTrue(QuickAddParser.normalize("بكرة").startsWith("بكر"))
    }
}
