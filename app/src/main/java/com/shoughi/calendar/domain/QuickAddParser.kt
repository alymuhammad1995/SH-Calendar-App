package com.shoughi.calendar.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class QuickEvent(
    val title: String,
    val start: LocalDateTime,
    val reminderMinutesBefore: Int = 10,
    val durationMinutes: Int = 60,
    val allDay: Boolean = false,
    /** A place, taken from the sentence when it names one, or typed into the sheet. */
    val location: String? = null,
    /** Anything the sentence did not use, kept as it was written. */
    val note: String? = null,
    /** A link he attached in the editor. The sentence never carries one. */
    val url: String? = null,
    /** The repeat the sentence asked for: "every Monday" and "كل اتنين" both mean weekly. */
    val recurrence: Recurrence = Recurrence.NONE
)

/**
 * Reads a short Arabic sentence into an event: "بكرة ٥ العصر دكتور" is tomorrow at 17:00, title "دكتور".
 * The parser is deliberately small and total: it always returns a usable event when there is a title,
 * falling back to today and the next full hour.
 */
object QuickAddParser {

    private val dayOffsets = mapOf(
        "اليوم" to 0, "النهارده" to 0, "النهاردة" to 0,
        "بكره" to 1, "بكرا" to 1, "غدا" to 1, "الغد" to 1,
        "امس" to -1,
        // The same days in English, so the English sheet never asks him to write Arabic.
        "today" to 0, "tomorrow" to 1, "tmrw" to 1, "tmw" to 1, "yesterday" to -1
    )

    private val weekdays = mapOf(
        "السبت" to DayOfWeek.SATURDAY, "الاحد" to DayOfWeek.SUNDAY, "الاثنين" to DayOfWeek.MONDAY,
        "الاتنين" to DayOfWeek.MONDAY, "الثلاثاء" to DayOfWeek.TUESDAY, "الاربعاء" to DayOfWeek.WEDNESDAY,
        "الخميس" to DayOfWeek.THURSDAY, "الجمعه" to DayOfWeek.FRIDAY,
        // "كل اتنين" is how Monday is said in Egypt.
        "اتنين" to DayOfWeek.MONDAY,
        "monday" to DayOfWeek.MONDAY, "mon" to DayOfWeek.MONDAY,
        "tuesday" to DayOfWeek.TUESDAY, "tue" to DayOfWeek.TUESDAY, "tues" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "wed" to DayOfWeek.WEDNESDAY, "weds" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY, "thu" to DayOfWeek.THURSDAY,
        "thur" to DayOfWeek.THURSDAY, "thurs" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "fri" to DayOfWeek.FRIDAY,
        "saturday" to DayOfWeek.SATURDAY, "sat" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY, "sun" to DayOfWeek.SUNDAY
    )

    /** Gregorian months said by name: "25 December", "December 25", "25 dec". */
    private val monthNames = mapOf(
        "january" to 1, "jan" to 1,
        "february" to 2, "feb" to 2,
        "march" to 3, "mar" to 3,
        "april" to 4, "apr" to 4,
        "may" to 5,
        "june" to 6, "jun" to 6,
        "july" to 7, "jul" to 7,
        "august" to 8, "aug" to 8,
        "september" to 9, "sep" to 9, "sept" to 9,
        "october" to 10, "oct" to 10,
        "november" to 11, "nov" to 11,
        "december" to 12, "dec" to 12
    )

    private val eveningWords = setOf(
        "العصر", "بعدالظهر", "المغرب", "المسا", "مساء", "بالليل", "الليل", "العشاء", "ليلا",
        "pm", "p.m", "p.m.", "evening", "afternoon", "night", "tonight"
    )
    private val noonWords = setOf("الظهر", "الضهر", "الظهرا", "noon", "midday")
    private val morningWords = setOf(
        "الصبح", "الصباح", "صباحا", "الفجر", "بدري",
        "am", "a.m", "a.m.", "morning"
    )

    private val fillerWords = setOf("الساعه", "عندي", "موعد", "في", "الساعة", "at", "on", "the")

    fun parse(
        input: String,
        today: LocalDate,
        now: LocalTime = LocalTime.now(),
        defaultReminderMinutes: Int = 10,
        hijriAdjustment: Int = 0
    ): QuickEvent? {
        val raw = input.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (raw.isEmpty()) return null
        val norm = raw.map { normalize(it) }

        var offset: Int? = null
        var weekday: DayOfWeek? = null
        var explicitDay: Int? = null
        var explicitMonth: Int? = null
        var hour: Int? = null
        var minute = 0
        var isPm: Boolean? = null
        var relativeHours: Int? = null
        var allDay = false
        val used = BooleanArray(raw.size)

        // A whole day is said in a few ways in Arabic; any of them takes the whole sentence's day.
        val joined = norm.joinToString(" ")
        listOf("كل اليوم", "طوال اليوم", "طول اليوم", "اليوم كله", "يوم كامل").forEach { phrase ->
            if (joined.contains(phrase)) {
                allDay = true
                val parts = phrase.split(" ")
                norm.forEachIndexed { index, token ->
                    if (token in parts && !used[index]) used[index] = true
                }
            }
        }

        // A Hijri date can be said by name, which is the whole point of a Hijri calendar:
        // "١ رمضان إفطار", "رمضان ١٠", "٢٧ رجب ٥ العصر". The month is found by name, the day is the
        // number beside it, and the year is whichever one keeps the date in the future.
        var hijriMonth: Int? = null
        var hijriDay: Int? = null
        run {
            val twoWords = setOf(
                "ربيع الاول", "ربيع الثاني", "ربيع الاخر",
                "جمادي الاولي", "جمادي الاول", "جمادي الاخره", "جمادي الثاني",
                "ذو القعده", "ذو الحجه"
            )
            var at = -1
            var last = -1
            var i = 0
            while (i < norm.size && at < 0) {
                if (i + 1 < norm.size) {
                    val pairText = norm[i] + " " + norm[i + 1]
                    val pair = if (pairText in twoWords) HijriMonths.byName(pairText) else null
                    if (pair != null) { at = i; last = i + 1; hijriMonth = pair; i += 2; continue }
                }
                val single = HijriMonths.byName(norm[i])
                if (single != null) { at = i; last = i; hijriMonth = single }
                i++
            }
            if (at >= 0) {
                for (j in last + 1 until norm.size) {
                    val value = norm[j].toIntOrNull()
                    if (value != null && value in 1..30) { hijriDay = value; used[j] = true; break }
                    if (norm[j] !in fillerWords) break
                }
                if (hijriDay == null) {
                    for (j in at - 1 downTo 0) {
                        val value = norm[j].toIntOrNull()
                        if (value != null && value in 1..30) { hijriDay = value; used[j] = true; break }
                        if (norm[j] !in fillerWords) break
                    }
                }
                for (j in at..last) used[j] = true
            }
        }

        // An English month by name, with the day beside it: "25 December", "December 25". The day is
        // whichever number sits next to the month, because English says it on either side.
        if (explicitDay == null) {
            for (j in norm.indices) {
                val month = monthNames[norm[j]] ?: continue
                explicitMonth = month
                used[j] = true
                var k = j - 1
                while (k >= 0 && !used[k]) {
                    val value = norm[k].toIntOrNull()
                    if (value != null && value in 1..31) { explicitDay = value; used[k] = true; break }
                    if (norm[k] !in fillerWords) break
                    k--
                }
                if (explicitDay == null) {
                    k = j + 1
                    while (k < norm.size && !used[k]) {
                        val value = norm[k].toIntOrNull()
                        if (value != null && value in 1..31) { explicitDay = value; used[k] = true; break }
                        if (norm[k] !in fillerWords) break
                        k++
                    }
                }
                break
            }
        }

        // A repeat, said in the sentence rather than tapped: "every Monday", "كل اتنين", "daily".
        var recurrence = Recurrence.NONE
        run {
            val every = setOf("every", "each", "كل")
            var j = 0
            while (j < norm.size) {
                if (used[j]) { j++; continue }
                val token = norm[j]
                val next = norm.getOrNull(j + 1)
                if (token in every && next != null && !used[j + 1]) {
                    val onWeekday = weekdays[next]
                    val rule = when {
                        onWeekday != null -> Recurrence.WEEKLY
                        next in setOf("day", "يوم") -> Recurrence.DAILY
                        next in setOf("week", "اسبوع") -> Recurrence.WEEKLY
                        next in setOf("month", "شهر") -> Recurrence.MONTHLY
                        next in setOf("year", "سنه", "عام") -> Recurrence.YEARLY
                        else -> null
                    }
                    if (rule != null) {
                        recurrence = rule
                        if (onWeekday != null) weekday = onWeekday
                        used[j] = true; used[j + 1] = true
                        j += 2
                        continue
                    }
                }
                when (token) {
                    "daily", "يوميا" -> { recurrence = Recurrence.DAILY; used[j] = true }
                    "weekly", "اسبوعيا" -> { recurrence = Recurrence.WEEKLY; used[j] = true }
                    "monthly", "شهريا" -> { recurrence = Recurrence.MONTHLY; used[j] = true }
                    "yearly", "annually", "سنويا" -> { recurrence = Recurrence.YEARLY; used[j] = true }
                }
                j++
            }
        }

        // "من ٩ لـ ١٠" and "٩ إلى ١٠" are how a range is said. The end is taken out here, before the
        // single time is read, so its hour is never mistaken for the start's.
        var endHour: Int? = null
        var endMinute = 0
        var endIsPm: Boolean? = null
        // "إلى" normalises to "الي", because the alef folds to alef and the alef maqsura to ya.
        val connectorAt = norm.indexOfFirst { it == "ل" || it == "الى" || it == "الي" || it == "للغايه" || it == "لحد" || it == "حتى" }
        if (connectorAt > 0 && !allDay) {
            var j = connectorAt + 1
            while (j < norm.size && endHour == null) {
                val token = norm[j]
                when {
                    token.matches(Regex("\\d{1,2}:\\d{2}")) -> {
                        val parts = token.split(':')
                        endHour = parts[0].toIntOrNull()
                        endMinute = parts[1].toIntOrNull() ?: 0
                        used[j] = true
                    }
                    token.matches(Regex("\\d{1,2}")) && token.toInt() in 0..23 -> {
                        endHour = token.toInt()
                        used[j] = true
                    }
                    token in eveningWords -> { endIsPm = true; used[j] = true }
                    token in noonWords -> { endIsPm = true; used[j] = true }
                    token in morningWords -> { endIsPm = false; used[j] = true }
                    else -> Unit
                }
                j++
            }
            if (endHour != null) {
                used[connectorAt] = true
                val fromAt = norm.indexOfFirst { it == "من" }
                if (fromAt in 0 until connectorAt) used[fromAt] = true
            }
        }

        var i = 0
        while (i < raw.size) {
            // A token already taken by a phrase above ("كل اليوم") must not be read again: "اليوم"
            // inside it is not the today marker, and reading it as one turned tomorrow into today.
            if (used[i]) { i++; continue }
            val token = norm[i]
            when {
                token == "بعد" && i + 1 < raw.size && (norm[i + 1] == "بكره" || norm[i + 1] == "بكرا" || norm[i + 1] == "غدا") -> {
                    offset = 2; used[i] = true; used[i + 1] = true; i += 2; continue
                }
                token == "بعد" && i + 1 < raw.size && (norm[i + 1] == "ساعه" || norm[i + 1] == "ساعة") -> {
                    relativeHours = 1; used[i] = true; used[i + 1] = true; i += 2; continue
                }
                token == "بعد" && i + 2 < raw.size && norm[i + 1] == "نص" && norm[i + 2].startsWith("ساع") -> {
                    relativeHours = 1; minute = 30; used[i] = true; used[i + 1] = true; used[i + 2] = true; i += 3; continue
                }
                token == "tonight" -> {
                    // This evening: today, and late enough that an hour with no am/pm reads as evening.
                    offset = 0
                    isPm = true
                    if (hour == null) hour = 20
                    used[i] = true
                }
                dayOffsets.containsKey(token) -> { offset = dayOffsets.getValue(token); used[i] = true }
                weekdays.containsKey(token) -> { weekday = weekdays.getValue(token); used[i] = true }
                token.matches(Regex("\\d{1,2}[/\\-.]\\d{1,2}")) -> {
                    val parts = token.split('/', '-', '.')
                    explicitDay = parts[0].toIntOrNull(); explicitMonth = parts[1].toIntOrNull()
                    used[i] = true
                }
                token.matches(Regex("\\d{1,2}(:\\d{2})?(am|pm)\\.?")) -> {
                    val clock = token.takeWhile { it.isDigit() || it == ':' }
                    val parts = clock.split(':')
                    hour = parts[0].toIntOrNull()
                    minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    isPm = token.contains("pm")
                    used[i] = true
                }
                token.matches(Regex("\\d{1,2}:\\d{2}")) -> {
                    val parts = token.split(':')
                    hour = parts[0].toIntOrNull(); minute = parts[1].toIntOrNull() ?: 0
                    used[i] = true
                }
                token in eveningWords -> {
                    isPm = true
                    if (hour == null) hour = 16
                    used[i] = true
                }
                token in noonWords -> {
                    isPm = true
                    if (hour == null) hour = 12
                    used[i] = true
                }
                token in morningWords -> {
                    isPm = false
                    if (hour == null) hour = 9
                    used[i] = true
                }
                token in fillerWords -> used[i] = true
                token.matches(Regex("\\d{1,2}")) && hour == null -> {
                    val value = token.toInt()
                    if (value in 0..23) { hour = value; used[i] = true }
                }
            }
            i++
        }

        // The Hijri date, when one was named. This year if it has not gone by, otherwise the next.
        val hijriDate: LocalDate? = hijriMonth?.let { month ->
            val day = hijriDay ?: 1
            val thisHijriYear = HijriConverter.fromGregorian(today, hijriAdjustment).year
            runCatching { HijriConverter.toGregorian(HijriDate(thisHijriYear, month, day), hijriAdjustment) }
                .getOrNull()
                ?.takeIf { !it.isBefore(today.minusDays(31)) }
                ?: runCatching { HijriConverter.toGregorian(HijriDate(thisHijriYear + 1, month, day), hijriAdjustment) }
                    .getOrNull()
        }

        val date: LocalDate = when {
            hijriDate != null -> hijriDate
            explicitDay != null && explicitMonth != null ->
                runCatching { LocalDate.of(today.year, explicitMonth!!, explicitDay!!) }
                    .getOrNull()
                    ?.takeIf { !it.isBefore(today.minusDays(31)) }
                    ?: runCatching { LocalDate.of(today.year + 1, explicitMonth!!, explicitDay!!) }.getOrNull()
                    ?: today
            weekday != null -> {
                val diff = Math.floorMod(weekday!!.value - today.dayOfWeek.value, 7)
                today.plusDays(diff.toLong())
            }
            offset != null -> today.plusDays(offset!!.toLong())
            else -> today
        }

        val start: LocalDateTime = when {
            allDay -> LocalDateTime.of(date, LocalTime.MIDNIGHT)
            relativeHours != null -> LocalDateTime.of(date, now).plusHours(relativeHours!!.toLong()).plusMinutes(minute.toLong())
            hour != null -> {
                var h = hour!!
                if (isPm == true && h in 1..11) h += 12
                if (isPm == false && h == 12) h = 0
                LocalDateTime.of(date, LocalTime.of(h.coerceIn(0, 23), minute.coerceIn(0, 59)))
            }
            else -> LocalDateTime.of(date, now.withMinute(0).withSecond(0).withNano(0).plusHours(1))
        }

        // A place is what follows "في", when everything after it is unused: "تمرين في الجيم".
        var location: String? = null
        val placeAt = norm.indexOfFirst { it == "في" || it == "فى" }
        // Only what comes after "في" matters: "في" itself is a filler word and already taken.
        if (placeAt >= 0 && (placeAt + 1 until raw.size).none { used[it] }) {
            location = (placeAt + 1 until raw.size).joinToString(" ") { raw[it] }.trim().ifEmpty { null }
            if (location != null) (placeAt until raw.size).forEach { used[it] = true }
        }

        val title = raw.filterIndexed { index, _ -> !used[index] }.joinToString(" ").trim()
        if (title.isEmpty()) return null
        // The length is what the range says. An end with no period word of its own keeps the start's,
        // and an end that is not after the start has crossed noon.
        val duration = if (allDay) {
            1440
        } else if (endHour != null) {
            var hour = endHour!!
            if (endIsPm == true && hour in 1..11) hour += 12
            if (endIsPm == false && hour == 12) hour = 0
            var end = LocalDateTime.of(date, LocalTime.of(hour.coerceIn(0, 23), endMinute.coerceIn(0, 59)))
            if (endIsPm == null && start.hour >= 12 && hour in 1..11) end = end.plusHours(12)
            if (!end.isAfter(start)) end = end.plusHours(12)
            java.time.Duration.between(start, end).toMinutes().toInt().coerceIn(15, 24 * 60)
        } else {
            60
        }

        return QuickEvent(
            title = title,
            start = start,
            reminderMinutesBefore = defaultReminderMinutes,
            durationMinutes = duration,
            allDay = allDay,
            location = location,
            recurrence = recurrence
        )
    }

    /** Normalises Arabic for matching only: digits to ASCII, alef/ya/ta-marbuta unified, diacritics removed. */
    fun normalize(token: String): String = buildString {
        token.forEach { c ->
            when (c) {
                in '\u0660'..'\u0669' -> append('0' + (c - '\u0660'))
                in '\u06F0'..'\u06F9' -> append('0' + (c - '\u06F0'))
                '\u0623', '\u0625', '\u0622', '\u0671' -> append('\u0627')
                '\u0649' -> append('\u064A')
                '\u0629' -> append('\u0647')
                in '\u064B'..'\u0652' -> Unit
                '\u0640' -> Unit
                else -> append(c)
            }
        }
    }.lowercase()
}
