package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * A Hijri calendar has to be able to take a Hijri date as it is written: "١ رمضان", "٢٧ رجب",
 * "ربيع الاول ٥". The sentence is read the same way it always was, with the month named in Hijri.
 */
class QuickAddHijriTest {

    private val today = LocalDate.of(2026, 12, 20)
    private val now = LocalTime.of(10, 0)
    private val thisHijriYear = HijriConverter.fromGregorian(today).year

    private fun parse(text: String, adjustment: Int = 0) =
        QuickAddParser.parse(text, today, now, hijriAdjustment = adjustment)

    @Test
    fun aHijriMonthAndDayBecomeTheGregorianDay() {
        val event = parse("١ رمضان إفطار")
        assertNotNull(event)
        val expected = HijriConverter.toGregorian(HijriDate(thisHijriYear, 9, 1))
        assertEquals(expected, event!!.start.toLocalDate())
        assertEquals("the rest of the sentence is the title", "إفطار", event.title)
    }

    @Test
    fun theDayCanComeAfterTheMonthAndATimeCanFollow() {
        val event = parse("رمضان ١٠ ٥ العصر دكتور")
        assertNotNull(event)
        val expected = HijriConverter.toGregorian(HijriDate(thisHijriYear, 9, 10))
        assertEquals(expected, event!!.start.toLocalDate())
        assertEquals("five in the afternoon", 17, event.start.hour)
        assertEquals("دكتور", event.title)
    }

    @Test
    fun aTwoWordMonthIsReadAsOneMonth() {
        val event = parse("ربيع الاول ٥ اجتماع")
        assertNotNull(event)
        // Rabi I has gone by this Hijri year, so the sentence means the coming one.
        val expected = HijriConverter.toGregorian(HijriDate(thisHijriYear + 1, 3, 5))
        assertEquals(expected, event!!.start.toLocalDate())
        assertEquals("اجتماع", event.title)
    }

    @Test
    fun aHijriDateThatHasGoneByIsNextYears() {
        // Today is 11 Rajab 1448, so 1 Muharram of this Hijri year is months gone and means the next.
        val event = parse("١ محرم عيد")
        assertNotNull(event)
        val expected = HijriConverter.toGregorian(HijriDate(thisHijriYear + 1, 1, 1))
        assertEquals(expected, event!!.start.toLocalDate())
    }

    @Test
    fun theSightingShiftMovesTheDayTheSentenceLandsOn() {
        val plain = parse("١ رمضان إفطار")!!.start.toLocalDate()
        val shifted = parse("١ رمضان إفطار", adjustment = 1)!!.start.toLocalDate()
        assertEquals(
            "the named Hijri day moves with the calendar he set",
            HijriConverter.toGregorian(HijriDate(thisHijriYear, 9, 1), 1),
            shifted
        )
        assertEquals(
            "and it is one Gregorian day away from the unadjusted one",
            1L,
            Math.abs(java.time.temporal.ChronoUnit.DAYS.between(plain, shifted))
        )
    }

    @Test
    fun aSentenceWithNoHijriMonthIsUnchanged() {
        val event = parse("بكره ٥ العصر دكتور")
        assertNotNull(event)
        assertEquals(today.plusDays(1), event!!.start.toLocalDate())
        assertEquals(17, event.start.hour)
    }
}
