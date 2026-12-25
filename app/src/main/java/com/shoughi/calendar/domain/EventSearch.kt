package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import java.time.LocalDate

/**
 * Finding an event by what it is called. Arabic needs the query and the title folded the same way
 * before they are compared, or a title typed with أ is unfindable by a query typed with ا, and a
 * title with tashkeel is unfindable at all.
 */
object EventSearch {

    /** Letters that Arabic writes more than one way, folded to one so either spelling matches. */
    private fun fold(char: Char): Char = when (char) {
        'أ', 'إ', 'آ', 'ٱ', 'ا' -> 'ا'
        'ة' -> 'ه'
        'ى', 'ي' -> 'ي'
        'ؤ' -> 'و'
        'ئ' -> 'ي'
        'ک' -> 'ك'
        else -> char
    }

    /** Lowercase, no tashkeel, no tatweel, folded letters, single spaces. */
    fun normalize(text: String): String {
        val stripped = StringBuilder()
        text.forEach { char ->
            when {
                char in '\u064B'..'\u0652' -> Unit          // tashkeel
                char == '\u0640' -> Unit                     // tatweel
                char == '\u0670' -> Unit                     // superscript alef
                else -> stripped.append(fold(char.lowercaseChar()))
            }
        }
        return stripped.toString().trim().replace(Regex("\\s+"), " ")
    }

    /**
     * A query that names a Hijri day or month finds the events on it, which is how a Hijri calendar
     * has to answer: "رمضان" is a time as well as a word, and "١٠ رجب" is a day.
     */
    fun search(
        events: List<CalendarEvent>,
        query: String,
        hijriAdjustment: Int = 0,
        filters: SearchFilters = SearchFilters.NONE
    ): List<CalendarEvent> {
        val needle = normalize(query)
        if (needle.isEmpty()) return emptyList()
        val hijri = HijriQuery.parse(needle)
        // Both Google and Apple search the place and the note as well as the title: a place is how
        // people remember an event whose name they cannot recall.
        return events
            .filter { filters.matches(it) }
            .filter { event ->
                normalize(event.title).contains(needle) ||
                    event.location?.let { normalize(it).contains(needle) } == true ||
                    event.note?.let { normalize(it).contains(needle) } == true ||
                    hijri?.matches(event.start.toLocalDate(), hijriAdjustment) == true
            }
            .sortedWith(compareBy({ it.start }, { it.id }))
    }
}

/**
 * A search word read as a Hijri date: a month name, with an optional day and year around it.
 * "رمضان" is every Ramadan, "١٠ رجب" is the tenth of Rajab, "رجب ١٤٤٨" is one year's Rajab.
 */
data class HijriQuery(val month: Int, val day: Int?, val year: Int?) {

    fun matches(date: LocalDate, adjustment: Int): Boolean {
        val hijri = runCatching { HijriConverter.fromGregorian(date, adjustment) }.getOrNull() ?: return false
        if (hijri.month != month) return false
        if (day != null && hijri.day != day) return false
        if (year != null && hijri.year != year) return false
        return true
    }

    companion object {
        fun parse(folded: String): HijriQuery? {
            val words = folded.split(' ').filter { it.isNotBlank() }
            if (words.isEmpty()) return null
            // Two-word month names first: "ذو الحجه" is one month, not two words.
            for (i in 0 until words.size - 1) {
                val month = HijriMonths.byName(words[i] + " " + words[i + 1]) ?: continue
                val numbers = words.filterIndexed { index, _ -> index != i && index != i + 1 }
                    .mapNotNull { it.toIntOrNull() }
                return build(month, numbers)
            }
            for (i in words.indices) {
                val month = HijriMonths.byName(words[i]) ?: continue
                val numbers = words.filterIndexed { index, _ -> index != i }.mapNotNull { it.toIntOrNull() }
                return build(month, numbers)
            }
            return null
        }

        private fun build(month: Int, numbers: List<Int>): HijriQuery {
            val year = numbers.firstOrNull { it in 1300..1600 }
            val day = numbers.firstOrNull { it in 1..30 && it != year }
            return HijriQuery(month, day, year)
        }
    }
}
