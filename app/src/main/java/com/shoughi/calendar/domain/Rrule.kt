package com.shoughi.calendar.domain

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * The one line that says how a series repeats, written and read the way iCalendar and Google both
 * spell it.
 *
 * The app keeps a repeat as separate facts - a kind, an interval, a count, a weekday - and every
 * other calendar keeps it as one rule line. This is the single place that turns one into the other,
 * so the .ics file and the Google copy can never disagree about what a series means.
 */
object Rrule {

    /** What a rule line says, as the app stores it. */
    data class Parsed(
        val recurrence: String = "NONE",
        val interval: Int = 1,
        val count: Int? = null,
        val weekday: DayOfWeek? = null,
        val weekOfMonth: Int? = null,
        val until: LocalDate? = null
    )

    private val dayCodes = mapOf(
        DayOfWeek.MONDAY to "MO",
        DayOfWeek.TUESDAY to "TU",
        DayOfWeek.WEDNESDAY to "WE",
        DayOfWeek.THURSDAY to "TH",
        DayOfWeek.FRIDAY to "FR",
        DayOfWeek.SATURDAY to "SA",
        DayOfWeek.SUNDAY to "SU"
    )

    /**
     * The rule line without its "RRULE:" prefix, or null for an event that does not repeat.
     *
     * "The last Thursday of the month" is a monthly rule with a day in it, because iCalendar has no
     * frequency of its own for it: FREQ=MONTHLY;BYDAY=-1TH.
     */
    fun build(
        recurrence: Recurrence,
        interval: Int = 1,
        count: Int? = null,
        weekday: DayOfWeek? = null,
        weekOfMonth: Int? = null,
        until: LocalDate? = null
    ): String? {
        if (recurrence == Recurrence.NONE) return null
        val frequency = if (recurrence == Recurrence.MONTHLY_WEEKDAY) "MONTHLY" else recurrence.name
        val parts = mutableListOf("FREQ=$frequency")
        if (interval > 1) parts += "INTERVAL=$interval"
        if (count != null) {
            parts += "COUNT=$count"
        } else if (until != null) {
            parts += "UNTIL=" + until.toString().replace("-", "")
        }
        if (recurrence == Recurrence.MONTHLY_WEEKDAY && weekday != null) {
            val code = dayCodes[weekday] ?: "TH"
            val turn = if ((weekOfMonth ?: -1) < 0) "-1" else weekOfMonth.toString()
            parts += "BYDAY=$turn$code"
        }
        return parts.joinToString(";")
    }

    /** Reads a rule line, with or without its "RRULE:" prefix, into the facts the app keeps. */
    fun parse(line: String?): Parsed {
        if (line.isNullOrBlank()) return Parsed()
        val fields = line.uppercase()
            .removePrefix("RRULE:")
            .split(';')
            .mapNotNull { part ->
                val at = part.indexOf('=')
                if (at <= 0) null else part.substring(0, at) to part.substring(at + 1)
            }
            .toMap()
        val frequency = fields["FREQ"] ?: return Parsed()
        if (frequency !in setOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY")) return Parsed()
        val byDay = fields["BYDAY"]
        val recurrence = if (frequency == "MONTHLY" && !byDay.isNullOrBlank()) {
            Recurrence.MONTHLY_WEEKDAY.name
        } else {
            frequency
        }
        return Parsed(
            recurrence = recurrence,
            interval = fields["INTERVAL"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1,
            count = fields["COUNT"]?.toIntOrNull()?.takeIf { it > 0 },
            weekday = byDay?.let { code ->
                dayCodes.entries.firstOrNull { it.value == code.takeLast(2) }?.key
            },
            weekOfMonth = byDay?.dropLast(2)?.toIntOrNull(),
            until = fields["UNTIL"]?.let { parseDate(it) }
        )
    }

    private fun parseDate(value: String): LocalDate? = runCatching {
        val digits = value.substringBefore('T')
        LocalDate.of(
            digits.substring(0, 4).toInt(),
            digits.substring(4, 6).toInt(),
            digits.substring(6, 8).toInt()
        )
    }.getOrNull()
}
