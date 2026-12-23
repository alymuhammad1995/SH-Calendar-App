package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.LocalTime

/**
 * The line under a reminder's title. It carries the Hijri date as well as the clock, because a
 * reminder is where he reads the day, and a comma separates them: a middle dot after a number reads
 * as a zero at phone size.
 *
 * The comma is the language's own. An Arabic reminder is separated by "،" and an English one by a
 * plain comma, because the Arabic comma inside an English sentence is a stray mark, and an English
 * comma inside an Arabic one sits on the wrong side of the line.
 */
object ReminderText {

    fun body(date: LocalDate, time: LocalTime?, hijriAdjustment: Int = 0, arabic: Boolean = true): String {
        val hijri = runCatching { HijriConverter.fromGregorian(date, hijriAdjustment) }.getOrNull()
        val hijriPart = hijri?.let {
            DateNames.digits(it.day, arabic) + " " + DateNames.hijriMonth(it.month, arabic)
        }
        val clockPart = time?.let { DateNames.clock(it.hour, it.minute, arabic) }
        return listOfNotNull(hijriPart, clockPart).joinToString(if (arabic) "، " else ", ")
    }
}
