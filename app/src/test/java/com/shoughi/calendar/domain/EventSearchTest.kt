package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** Searching by title, folded so either Arabic spelling finds the same event. */
class EventSearchTest {

    private val events = listOf(
        CalendarEvent(1, "اجتماع الفريق", LocalDateTime.of(2026, 12, 21, 9, 0), 60),
        CalendarEvent(2, "دكتور أسنان", LocalDateTime.of(2026, 12, 19, 17, 0), 45),
        CalendarEvent(3, "تمرين", LocalDateTime.of(2026, 12, 18, 9, 0), 60),
        CalendarEvent(4, "Team lunch", LocalDateTime.of(2026, 12, 20, 13, 0), 60)
    )

    @Test
    fun anEmptyQueryFindsNothing() {
        assertTrue(EventSearch.search(events, "").isEmpty())
        assertTrue(EventSearch.search(events, "   ").isEmpty())
    }

    @Test
    fun aWordInsideATitleFindsIt() {
        assertEquals(listOf(1L), EventSearch.search(events, "الفريق").map { it.id })
    }

    @Test
    fun resultsComeBackInTimeOrder() {
        val all = EventSearch.search(events, "ن")
        assertEquals(all.map { it.start }, all.map { it.start }.sorted())
    }

    @Test
    fun alefIsFoldedSoEitherSpellingMatches() {
        assertEquals(listOf(2L), EventSearch.search(events, "اسنان").map { it.id })
        assertEquals(listOf(2L), EventSearch.search(events, "أسنان").map { it.id })
    }

    @Test
    fun tashkeelInTheQueryIsIgnored() {
        assertEquals(listOf(1L), EventSearch.search(events, "الْفَرِيق").map { it.id })
    }

    @Test
    fun taaMarbutaFoldsToHaa() {
        assertEquals("ه", EventSearch.normalize("ة"))
    }

    @Test
    fun latinTitlesAreFoundCaseInsensitively() {
        assertEquals(listOf(4L), EventSearch.search(events, "team").map { it.id })
        assertEquals(listOf(4L), EventSearch.search(events, "LUNCH").map { it.id })
    }

    @Test
    fun extraSpacesDoNotBreakTheMatch() {
        assertEquals(listOf(1L), EventSearch.search(events, "  اجتماع    الفريق ").map { it.id })
    }

    @Test
    fun aPlaceIsFoundEvenWhenTheTitleSaysNothingAboutIt() {
        val withPlace = listOf(
            CalendarEvent(
                5, "تدريب", LocalDateTime.of(2026, 12, 19, 10, 0), 60,
                location = "نادي النيل"
            )
        )
        assertEquals(listOf(5L), EventSearch.search(withPlace, "نادي النيل").map { it.id })
        assertEquals(listOf(5L), EventSearch.search(withPlace, "النيل").map { it.id })
        assertTrue("a place query must not match an event with no place", EventSearch.search(events, "نادي النيل").isEmpty())
    }

    @Test
    fun aNoteIsFoundToo() {
        val withNote = listOf(
            CalendarEvent(
                6, "اجتماع", LocalDateTime.of(2026, 12, 21, 9, 0), 60,
                note = "أحضر الأوراق"
            )
        )
        assertEquals(listOf(6L), EventSearch.search(withNote, "الأوراق").map { it.id })
    }
}
