package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * The whole app rests on the converter agreeing with the Umm al-Qura calendar, so these are the
 * published dates, not dates this code produced. Source: The Umm al-Qura Calendar of Saudi Arabia,
 * principal days of observance, by Robert van Gent (webspace.science.uu.nl/~gent0113/islam/
 * ummalqura_principal.htm), the 1448 row:
 *
 *   1 Muharram 16 Jun 2026 (Tu), 12 Rabi I 25 Aug 2026 (Tu), 1 Ramadan 8 Feb 2027 (Mo),
 *   1 Shawwal 9 Mar 2027 (Tu), 10 Dhu al-Hijjah 16 May 2027 (Su).
 *
 * If one of these ever fails, the converter moved, and every Hijri date in the app moved with it.
 */
class UmmAlQuraAnchorsTest {

    private fun check(year: Int, month: Int, day: Int, expected: LocalDate, weekday: DayOfWeek) {
        val actual = HijriConverter.toGregorian(HijriDate(year, month, day))
        assertEquals("$year-$month-$day against the published table", expected, actual)
        assertEquals("and its weekday", weekday, actual.dayOfWeek)
        // And back again, so the round trip is proven in both directions.
        assertEquals(HijriDate(year, month, day), HijriConverter.fromGregorian(actual))
    }

    @Test
    fun oneMuharram1448() =
        check(1448, 1, 1, LocalDate.of(2026, 6, 16), DayOfWeek.TUESDAY)

    @Test
    fun mawlid1448() =
        check(1448, 3, 12, LocalDate.of(2026, 8, 25), DayOfWeek.TUESDAY)

    @Test
    fun oneRamadan1448() =
        check(1448, 9, 1, LocalDate.of(2027, 2, 8), DayOfWeek.MONDAY)

    @Test
    fun eidAlFitr1448() =
        check(1448, 10, 1, LocalDate.of(2027, 3, 9), DayOfWeek.TUESDAY)

    @Test
    fun eidAlAdha1448() =
        check(1448, 12, 10, LocalDate.of(2027, 5, 16), DayOfWeek.SUNDAY)

    @Test
    fun arafahIsTheDayBeforeEidAlAdha() {
        val arafah = HijriConverter.toGregorian(HijriDate(1448, 12, 9))
        assertEquals(LocalDate.of(2027, 5, 15), arafah)
        assertEquals(DayOfWeek.SATURDAY, arafah.dayOfWeek)
    }
}
