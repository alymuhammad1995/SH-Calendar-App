package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** An event with an end: "من ٩ لـ ١٠" and the ways people actually say it. */
class QuickAddRangeTest {

    private val today = LocalDate.of(2026, 12, 18)
    private fun parse(text: String) = QuickAddParser.parse(text, today, LocalTime.of(7, 0))!!

    @Test
    fun aRangeWithLamSetsTheLength() {
        val event = parse("بكرة من ٩ لـ ١٠ تمرين")
        assertEquals("تمرين", event.title)
        assertEquals(LocalTime.of(9, 0), event.start.toLocalTime())
        assertEquals(60, event.durationMinutes)
    }

    @Test
    fun aRangeWithIlaWorksTheSame() {
        val event = parse("بكرة من ٩ إلى ١١ اجتماع")
        assertEquals("اجتماع", event.title)
        assertEquals(120, event.durationMinutes)
    }

    @Test
    fun aRangeWithoutMinWorksToo() {
        val event = parse("بكرة ٩ لـ ١٠ تمرين")
        assertEquals("تمرين", event.title)
        assertEquals(LocalTime.of(9, 0), event.start.toLocalTime())
        assertEquals(60, event.durationMinutes)
    }

    @Test
    fun thePeriodWordsApplyToTheRange() {
        val evening = parse("من ٥ العصر لـ ٧ دكتور")
        assertEquals(LocalTime.of(17, 0), evening.start.toLocalTime())
        assertEquals(120, evening.durationMinutes)

        val morning = parse("من ٩ الصبح لـ ١٠ تمرين")
        assertEquals(LocalTime.of(9, 0), morning.start.toLocalTime())
        assertEquals(60, morning.durationMinutes)
    }

    @Test
    fun anEndThatCrossesNoonIsLaterTheSameDay() {
        val event = parse("من ١١ لـ ١ تمرين غدا")
        assertEquals(LocalTime.of(11, 0), event.start.toLocalTime())
        assertEquals(120, event.durationMinutes)
    }

    @Test
    fun aHalfPastEndIsRead() {
        val event = parse("من ٩ لـ ١٠:٣٠ تمرين")
        assertEquals(90, event.durationMinutes)
    }

    @Test
    fun aSentenceWithOneTimeIsStillAnHour() {
        val event = parse("بكرة ٩ الصبح تمرين")
        assertEquals(60, event.durationMinutes)
    }

    @Test
    fun aRangeDoesNotEatThePlace() {
        val event = parse("بكرة من ٩ لـ ١٠ تمرين في الجيم")
        assertEquals("تمرين", event.title)
        assertEquals("الجيم", event.location)
        assertEquals(60, event.durationMinutes)
    }
}
