package com.shoughi.calendar.domain

import java.time.YearMonth

/**
 * Getting to a month without paging through the ones in between.
 *
 * The picker speaks whichever calendar the app is set to: a Hijri year and month in a Hijri-first
 * app, a Gregorian one otherwise. A Hijri month does not line up with a Gregorian one, so a Hijri
 * choice has to be turned into the Gregorian month its first day falls in, which is the month the
 * grid is then built from.
 */
object DateJump {

    /** The Gregorian month that a Hijri year and month begin in. */
    fun gregorianMonthFor(hijriYear: Int, hijriMonth: Int, adjustment: Int = 0): YearMonth =
        YearMonth.from(HijriConverter.toGregorian(HijriDate(hijriYear, hijriMonth, 1), adjustment))

    /** The Hijri month a Gregorian month begins in, which is what the header shows beside it. */
    fun hijriMonthFor(month: YearMonth, adjustment: Int = 0): HijriDate {
        val hijri = HijriConverter.fromGregorian(month.atDay(1), adjustment)
        return HijriDate(hijri.year, hijri.month, 1)
    }

    /** The years offered around the current one: a decade back and a decade on is enough to reach. */
    fun yearsAround(year: Int, span: Int = 10): IntRange = (year - span)..(year + span)
}
