package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.Month

/**
 * One national occasion: the same Gregorian day every year, so it does not move with the moon the way
 * the Hijri ones do.
 */
data class NationalOccasion(
    val month: Month,
    val day: Int,
    val nameAr: String,
    val nameEn: String
) {
    fun name(arabic: Boolean): String = if (arabic) nameAr else nameEn

    fun dateIn(year: Int): LocalDate? = runCatching { LocalDate.of(year, month, day) }.getOrNull()
}

/**
 * The national occasions of Egypt, on their own calendar row so he can hide them like any other set.
 *
 * They are fixed to the Gregorian day, which is the whole difference between them and the Hijri set:
 * the religious occasions move with the sighting and these do not.
 */
object NationalOccasions {

    val ALL: List<NationalOccasion> = listOf(
        NationalOccasion(Month.JANUARY, 25, "عيد الشرطة وثورة ٢٥ يناير", "Police Day and the 25 January Revolution"),
        NationalOccasion(Month.APRIL, 25, "عيد تحرير سيناء", "Sinai Liberation Day"),
        NationalOccasion(Month.MAY, 1, "عيد العمال", "Labour Day"),
        NationalOccasion(Month.JUNE, 30, "ثورة ٣٠ يونيو", "30 June Revolution"),
        NationalOccasion(Month.JULY, 23, "ثورة ٢٣ يوليو", "23 July Revolution"),
        NationalOccasion(Month.OCTOBER, 6, "عيد القوات المسلحة ٦ أكتوبر", "Armed Forces Day, 6 October")
    )

    /** The row's stored identity; what it reads on screen follows the app's language. */
    const val CALENDAR_NAME = "المناسبات الوطنية"

    /** Every national occasion that falls inside the given days, in date order. */
    fun between(from: LocalDate, to: LocalDate): List<Pair<NationalOccasion, LocalDate>> =
        (from.year..to.year)
            .flatMap { year -> ALL.mapNotNull { occasion -> occasion.dateIn(year)?.let { occasion to it } } }
            .filter { (_, date) -> !date.isBefore(from) && !date.isAfter(to) }
            .sortedBy { (_, date) -> date }
}
