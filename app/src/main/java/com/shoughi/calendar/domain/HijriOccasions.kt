package com.shoughi.calendar.domain

import java.time.LocalDate

/** One occasion, fixed to a Hijri day, so it moves through the Gregorian year the way the moon does. */
data class HijriOccasion(
    val month: Int,
    val day: Int,
    val nameAr: String,
    val nameEn: String
) {
    /** The name the calendar shows: the app is written in both languages, so is the occasion. */
    fun name(arabic: Boolean): String = if (arabic) nameAr else nameEn
}

/**
 * The occasions he asked for, each on its own Hijri day and dated through the same converter and the
 * same sighting adjustment as everything else, so a shift moves them together with the calendar
 * rather than leaving them a day out.
 */
object HijriOccasions {

    val ALL: List<HijriOccasion> = listOf(
        HijriOccasion(1, 1, "رأس السنة الهجرية", "Islamic New Year"),
        HijriOccasion(1, 10, "عاشوراء", "Ashura"),
        HijriOccasion(3, 12, "المولد النبوي", "Mawlid"),
        HijriOccasion(7, 27, "الإسراء والمعراج", "Isra and Mi'raj"),
        HijriOccasion(9, 1, "أول رمضان", "First of Ramadan"),
        HijriOccasion(10, 1, "عيد الفطر", "Eid al-Fitr"),
        HijriOccasion(12, 9, "يوم عرفة", "Arafah"),
        HijriOccasion(12, 10, "عيد الأضحى", "Eid al-Adha")
    )

    /** What the calendar is called when it is a row he can hide like any other. */
    /**
     * The row this set lives in, named in his own words.
     *
     * He asked for «المناسبات الدينية والوطنية»; the row said الهجرية, which is accurate and is not
     * what he asked for. The occasions themselves did not change.
     */
    const val CALENDAR_NAME = "المناسبات الدينية"

    /** What that row was called before it was renamed, so an install that already has it follows. */
    const val FORMER_CALENDAR_NAME = "المناسبات الهجرية"

    /**
     * The occasions of one Hijri year as Gregorian dates. A day that the tables do not have in that
     * month is left out rather than guessed at.
     */
    fun datesFor(hijriYear: Int, adjustment: Int = 0): List<Pair<HijriOccasion, LocalDate>> =
        ALL.mapNotNull { occasion ->
            if (!HijriConverter.isValid(hijriYear, occasion.month, occasion.day)) return@mapNotNull null
            val date = runCatching {
                HijriConverter.toGregorian(HijriDate(hijriYear, occasion.month, occasion.day), adjustment)
            }.getOrNull() ?: return@mapNotNull null
            occasion to date
        }

    /** Every occasion that falls inside the given Gregorian days, in date order. */
    fun between(from: LocalDate, to: LocalDate, adjustment: Int = 0): List<Pair<HijriOccasion, LocalDate>> {
        val firstYear = HijriConverter.fromGregorian(from, adjustment).year
        val lastYear = HijriConverter.fromGregorian(to, adjustment).year
        return (firstYear..lastYear)
            .flatMap { datesFor(it, adjustment) }
            .filter { (_, date) -> !date.isBefore(from) && !date.isAfter(to) }
            .sortedBy { (_, date) -> date }
    }
}

/** The twelve Hijri months by the names people type, folded the way the rest of the app folds text. */
object HijriMonths {

    private val names: Map<String, Int> = mapOf(
        "محرم" to 1,
        "صفر" to 2,
        "ربيع الاول" to 3, "ربيع الاولي" to 3, "ربيع اول" to 3,
        "ربيع الثاني" to 4, "ربيع الاخر" to 4, "ربيع ثاني" to 4,
        "جمادي الاولي" to 5, "جمادي الاول" to 5, "جمادي اولي" to 5,
        "جمادي الاخره" to 6, "جمادي الثاني" to 6, "جمادي الاخر" to 6,
        "رجب" to 7,
        "شعبان" to 8,
        "رمضان" to 9,
        "شوال" to 10,
        "ذو القعده" to 11, "ذي القعده" to 11,
        "ذو الحجه" to 12, "ذي الحجه" to 12
    )

    /** The month a name means, or null when it is not a month name. */
    fun byName(folded: String): Int? = names[folded]

    fun name(month: Int, arabic: Boolean = true): String =
        if (arabic) DateNames.hijriMonth(month, true) else DateNames.hijriMonth(month, false)
}
