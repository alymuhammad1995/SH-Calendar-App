package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** The sentences the device tests type have to parse, or those tests are testing nothing. */
class QuickAddMorningTest {

    @Test
    fun tomorrowAtNineInTheMorningParses() {
        val parsed = QuickAddParser.parse("بكرة ٩ الصبح تمرين", LocalDate.of(2026, 12, 18))
        assertEquals("تمرين", parsed?.title)
        assertEquals(LocalDate.of(2026, 12, 19), parsed?.start?.toLocalDate())
        assertEquals(LocalTime.of(9, 0), parsed?.start?.toLocalTime())
    }

    @Test
    fun todayAtFiveInTheAfternoonParses() {
        val parsed = QuickAddParser.parse("اليوم ٥ العصر تمرين", LocalDate.of(2026, 12, 18))
        assertEquals("تمرين", parsed?.title)
        assertEquals(LocalDate.of(2026, 12, 18), parsed?.start?.toLocalDate())
        assertEquals(LocalTime.of(17, 0), parsed?.start?.toLocalTime())
    }
}
