package com.shoughi.calendar.domain

import java.time.DayOfWeek
import java.time.Month

object DateNames {

    private val hijriAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val hijriEn = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhira",
        "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-Qidah", "Dhu al-Hijjah"
    )
    private val gregAr = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val weekdaysAr = mapOf(
        DayOfWeek.SATURDAY to "السبت", DayOfWeek.SUNDAY to "الأحد", DayOfWeek.MONDAY to "الاثنين",
        DayOfWeek.TUESDAY to "الثلاثاء", DayOfWeek.WEDNESDAY to "الأربعاء",
        DayOfWeek.THURSDAY to "الخميس", DayOfWeek.FRIDAY to "الجمعة"
    )
    /**
     * One letter per day, in the order the week runs here: سبت، أحد، الاتنين، ثلاثاء، أربعاء، خميس، جمعة.
     * Monday takes ت because in Egyptian Arabic the day is الاتنين, not الاثنين, and ت says more of it
     * than ن did.
     */
    private val weekdaysArShort = mapOf(
        DayOfWeek.SATURDAY to "س", DayOfWeek.SUNDAY to "ح", DayOfWeek.MONDAY to "ت",
        DayOfWeek.TUESDAY to "ث", DayOfWeek.WEDNESDAY to "ر", DayOfWeek.THURSDAY to "خ",
        DayOfWeek.FRIDAY to "ج"
    )

    /**
     * One letter per day, for a column too narrow to hold three: the twelve mini months on the year
     * page have about a centimetre per week, where "Sat Sun" ran together as "SatSu". English takes
     * the initials people already read on a pocket calendar, S M T W T F S, repeats and all.
     */
    private val weekdaysEnInitial = mapOf(
        DayOfWeek.SATURDAY to "S", DayOfWeek.SUNDAY to "S", DayOfWeek.MONDAY to "M",
        DayOfWeek.TUESDAY to "T", DayOfWeek.WEDNESDAY to "W", DayOfWeek.THURSDAY to "T",
        DayOfWeek.FRIDAY to "F"
    )

    fun weekdayInitial(day: DayOfWeek, arabic: Boolean): String =
        if (arabic) weekdaysArShort[day] ?: day.name else weekdaysEnInitial[day] ?: day.name.take(1)

    fun hijriMonth(month: Int, arabic: Boolean): String =
        (if (arabic) hijriAr else hijriEn).getOrElse(month - 1) { month.toString() }

    fun gregorianMonth(month: Month, arabic: Boolean): String =
        if (arabic) gregAr[month.value - 1] else month.name.lowercase().replaceFirstChar { it.uppercase() }

    fun weekday(day: DayOfWeek, arabic: Boolean, short: Boolean = false): String = when {
        arabic && short -> weekdaysArShort[day] ?: day.name
        arabic -> weekdaysAr[day] ?: day.name
        short -> day.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
        else -> day.name.lowercase().replaceFirstChar { it.uppercase() }
    }

    /** 12-hour clock in the Egyptian style: ٥:٠٠ م for five in the afternoon. */
    fun clock(hour24: Int, minute: Int, arabic: Boolean = true): String =
        hourText(hour24, arabic) + ":" + minuteText(minute, arabic) + " " + meridiem(hour24, arabic)

    /**
     * A range as one line: ٩:٠٠ ص – ١٠:٠٠ ص. Each end carries its own meridiem, so no reader has to
     * work out which end a single suffix belongs to, and the string is safe to hand to a screen
     * reader as one unit. On screen the two ends are laid out by the row, not by bidi ordering.
     */
    fun clockRange(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int, arabic: Boolean = true): String =
        clock(startHour, startMinute, arabic) + " – " + clock(endHour, endMinute, arabic)

    /** The short form used on the hour gutter: ٨ ص, ١٢ م. No minutes, so it cannot wrap. */
    fun hourLabel(hour24: Int, arabic: Boolean = true): String =
        hourText(hour24, arabic) + " " + meridiem(hour24, arabic)

    /**
     * The time as it fits inside an event block: ٩ ص on the hour, ٩:٣٠ ص otherwise.
     *
     * The two Arabic-Indic zeros of ٩:٠٠ are two small dots on the baseline and, at the size a block
     * can afford under a title, they read as an ellipsis: the time looked like "9:..". An event that
     * starts on the hour says the hour and cannot be misread.
     */
    fun clockCompact(hour24: Int, minute: Int, arabic: Boolean = true): String =
        if (minute == 0) hourLabel(hour24, arabic) else clock(hour24, minute, arabic)

    private fun hourText(hour24: Int, arabic: Boolean): String {
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return digits(hour12, arabic)
    }

    private fun minuteText(minute: Int, arabic: Boolean): String {
        val minutes = digits(minute, arabic)
        return if (minutes.length < 2) (if (arabic) "\u0660" else "0") + minutes else minutes
    }

    private fun meridiem(hour24: Int, arabic: Boolean): String =
        if (hour24 < 12) (if (arabic) "ص" else "AM") else (if (arabic) "م" else "PM")

    /**
     * A number in the digits the app is set to. Arabic can be written in Arabic-Indic digits (٢٢) or
     * Western ones (22), which is his choice; English is always Western.
     */
    fun digits(value: Int, arabic: Boolean): String {
        val s = value.toString()
        if (!arabic) return s
        return Numerals.apply(s)
    }
}
