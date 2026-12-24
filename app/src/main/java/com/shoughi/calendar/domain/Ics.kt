package com.shoughi.calendar.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** One event as an .ics file carries it, independent of how the app stores it. */
data class IcsEvent(
    val uid: String,
    val title: String,
    val start: LocalDateTime,
    val durationMinutes: Int,
    val allDay: Boolean,
    val note: String? = null,
    val location: String? = null,
    /** NONE, DAILY, WEEKLY, MONTHLY, MONTHLY_WEEKDAY or YEARLY. */
    val recurrence: String = "NONE",
    /** Every N days, weeks, months or years. */
    val interval: Int = 1,
    /** How many occurrences the series may have, or null for no count. */
    val count: Int? = null,
    /** MONTHLY_WEEKDAY: which weekday, and which of its turns in the month. */
    val weekday: DayOfWeek? = null,
    val weekOfMonth: Int? = null,
    /** Last date the series may occur on, or null. */
    val until: LocalDate? = null,
    /** Dates removed from the series. */
    val exceptions: List<LocalDate> = emptyList()
)

/**
 * .ics import and export, the format every other calendar speaks.
 *
 * The file is written the interoperable way: timed events are stamped in UTC so the receiving
 * calendar puts them at the right hour wherever it is opened, all-day events are dates with no
 * time, and repeats are a single RRULE with an optional UNTIL and EXDATEs. Reading is deliberately
 * forgiving, because the files people import come from Google, Apple, Outlook and phone exports
 * that all fold lines and order properties slightly differently.
 */
object Ics {

    private const val PRODID = "-//SH-Calendar//AR//EN"
    private val DATE = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

    fun write(events: List<IcsEvent>, now: Instant = Instant.now()): String {
        val out = StringBuilder()
        out.append("BEGIN:VCALENDAR\r\n")
        out.append("VERSION:2.0\r\n")
        out.append("PRODID:").append(PRODID).append("\r\n")
        out.append("CALSCALE:GREGORIAN\r\n")
        events.forEach { event ->
            out.append("BEGIN:VEVENT\r\n")
            out.append("UID:").append(event.uid).append("\r\n")
            out.append("DTSTAMP:").append(STAMP.format(now.atOffset(ZoneOffset.UTC))).append("\r\n")
            if (event.allDay) {
                out.append("DTSTART;VALUE=DATE:").append(DATE.format(event.start.toLocalDate())).append("\r\n")
                out.append("DTEND;VALUE=DATE:")
                    .append(DATE.format(event.start.toLocalDate().plusDays(1))).append("\r\n")
            } else {
                val zone = ZoneId.systemDefault()
                out.append("DTSTART:").append(utc(event.start, zone)).append("\r\n")
                out.append("DTEND:").append(utc(event.start.plusMinutes(event.durationMinutes.toLong()), zone))
                    .append("\r\n")
            }
            out.append("SUMMARY:").append(escape(event.title)).append("\r\n")
            event.location?.takeIf { it.isNotBlank() }?.let {
                out.append("LOCATION:").append(escape(it)).append("\r\n")
            }
            event.note?.takeIf { it.isNotBlank() }?.let {
                out.append("DESCRIPTION:").append(escape(it)).append("\r\n")
            }
            // The rule is written by the same builder Google's copy uses, so the two cannot drift.
            Rrule.build(
                recurrence = Recurrence.fromStorage(event.recurrence),
                interval = event.interval,
                count = event.count,
                weekday = event.weekday,
                weekOfMonth = event.weekOfMonth,
                until = event.until
            )?.let { out.append("RRULE:").append(it).append("\r\n") }
            if (event.exceptions.isNotEmpty()) {
                out.append("EXDATE;VALUE=DATE:")
                    .append(event.exceptions.joinToString(",") { DATE.format(it) }).append("\r\n")
            }
            out.append("END:VEVENT\r\n")
        }
        out.append("END:VCALENDAR\r\n")
        return out.toString()
    }

    /** Every VEVENT the text carries, in file order. Anything it cannot read is skipped, not fatal. */
    fun read(text: String, zone: ZoneId = ZoneId.systemDefault()): List<IcsEvent> {
        val lines = unfold(text)
        val events = mutableListOf<IcsEvent>()
        var fields: MutableMap<String, String>? = null
        var start: LocalDateTime? = null
        var allDay = false
        var duration = 60
        for (line in lines) {
            val upper = line.uppercase()
            when {
                upper == "BEGIN:VEVENT" -> {
                    fields = mutableMapOf(); start = null; allDay = false; duration = 60
                }
                upper == "END:VEVENT" -> {
                    val f = fields ?: continue
                    val rule = Rrule.parse(f["RRULE"])
                    val begin = start
                    if (begin != null) {
                        events += IcsEvent(
                            uid = f["UID"] ?: "sh-" + begin.toString(),
                            title = unescape(f["SUMMARY"] ?: ""),
                            start = begin,
                            durationMinutes = duration,
                            allDay = allDay,
                            note = f["DESCRIPTION"]?.let { unescape(it) },
                            location = f["LOCATION"]?.let { unescape(it) },
                            recurrence = rule.recurrence,
                            interval = rule.interval,
                            count = rule.count,
                            weekday = rule.weekday,
                            weekOfMonth = rule.weekOfMonth,
                            until = rule.until,
                            exceptions = exceptionsOf(f["EXDATE"])
                        )
                    }
                    fields = null
                }
                fields != null -> {
                    val colon = line.indexOf(':')
                    if (colon <= 0) continue
                    val rawName = line.substring(0, colon)
                    val name = rawName.substringBefore(';').uppercase()
                    val value = line.substring(colon + 1)
                    fields[name] = value
                    when (name) {
                        "DTSTART" -> {
                            allDay = rawName.uppercase().contains("VALUE=DATE") && !value.contains('T')
                            start = if (allDay) parseDate(value)?.atStartOfDay() else parseDateTime(value, zone)
                        }
                        "DTEND" -> {
                            val end = if (allDay) parseDate(value)?.atStartOfDay()
                            else parseDateTime(value, zone)
                            val begin = start
                            if (end != null && begin != null && !allDay) {
                                duration = java.time.Duration.between(begin, end).toMinutes().toInt()
                            }
                        }
                        "DURATION" -> duration = minutesOf(value) ?: duration
                    }
                }
            }
        }
        return events
    }

    private fun utc(time: LocalDateTime, zone: ZoneId): String =
        STAMP.format(time.atZone(zone).withZoneSameInstant(ZoneOffset.UTC))

    private fun parseDateTime(value: String, zone: ZoneId): LocalDateTime? = runCatching {
        val trimmed = value.trim()
        if (trimmed.endsWith("Z")) {
            // A stamp in UTC names an instant; the phone's own zone says what hour he reads.
            LocalDateTime.parse(trimmed, DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'"))
                .atZone(ZoneOffset.UTC)
                .withZoneSameInstant(zone)
                .toLocalDateTime()
        } else {
            LocalDateTime.parse(trimmed, DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"))
        }
    }.getOrNull() ?: parseDate(value)?.atStartOfDay()

    private fun parseDate(value: String): LocalDate? = runCatching {
        LocalDate.parse(value.trim().take(8), DATE)
    }.getOrNull()

    /** Lines fold at 75 octets with a leading space on the continuation; unfold before reading. */
    private fun unfold(text: String): List<String> {
        val out = mutableListOf<String>()
        text.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { line ->
            if (line.startsWith(" ") && out.isNotEmpty()) out[out.lastIndex] = out.last() + line.substring(1)
            else if (line.isNotEmpty()) out += line
        }
        return out
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")

    private fun unescape(value: String): String = value
        .replace("\\n", "\n")
        .replace("\\N", "\n")
        .replace("\\,", ",")
        .replace("\\;", ";")
        .replace("\\\\", "\\")

    private fun recurrenceOf(rule: String?): String {
        val freq = rule?.split(';')?.firstOrNull { it.uppercase().startsWith("FREQ=") }
            ?.substringAfter('=')?.uppercase() ?: return "NONE"
        return when (freq) {
            "DAILY", "WEEKLY", "MONTHLY", "YEARLY" -> freq
            else -> "NONE"
        }
    }

    private fun untilOf(rule: String?): LocalDate? = rule?.split(';')
        ?.firstOrNull { it.uppercase().startsWith("UNTIL=") }
        ?.substringAfter('=')?.let { parseDate(it) }

    private fun exceptionsOf(value: String?): List<LocalDate> = value
        ?.split(',')
        ?.mapNotNull { parseDate(it) }
        ?: emptyList()

    /** "PT1H30M", "P1D" and "PT45M" are what a calendar writes for a length. */
    private fun minutesOf(value: String): Int? {
        val days = Regex("P(\\d+)D").find(value)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val hours = Regex("T(\\d+)H").find(value)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val minutes = Regex("T(?:\\d+H)?(\\d+)M").find(value)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        if (days == 0 && hours == 0 && minutes == 0) return null
        return days * 24 * 60 + hours * 60 + minutes
    }
}
