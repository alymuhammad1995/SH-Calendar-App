package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A template keeps the shape of an appointment and not its day: the whole point of "the dentist" is
 * that the dentist is on a different day each time.
 */
class EventTemplateTest {

    private val dentist = EventTemplate(
        name = "طبيب الأسنان",
        durationMinutes = 45,
        allDay = false,
        calendarId = 3,
        reminders = listOf(1440, 60),
        location = "عيادة النيل",
        note = "خذ الأشعة",
        url = "https://example.com/clinic"
    )

    @Test
    fun aTemplateSurvivesBeingWrittenAndRead() {
        val restored = EventTemplate.decodeAll(EventTemplate.encodeAll(listOf(dentist))).single()
        assertEquals(dentist, restored)
    }

    @Test
    fun anEmptyStoreHoldsNothing() {
        assertTrue(EventTemplate.decodeAll(null).isEmpty())
        assertTrue(EventTemplate.decodeAll("").isEmpty())
    }

    @Test
    fun aBrokenStoreIsEmptyRatherThanACrash() {
        assertTrue(EventTemplate.decodeAll("{not a list").isEmpty())
        assertTrue(EventTemplate.decodeAll("[{\"name\":\"\"}]").isEmpty())
    }

    @Test
    fun aTemplateWithoutTheOptionalPartsIsStillATemplate() {
        val bare = EventTemplate(name = "مكالمة", durationMinutes = 30)
        val restored = EventTemplate.decodeAll(EventTemplate.encodeAll(listOf(bare))).single()
        assertEquals("مكالمة", restored.name)
        assertEquals(30, restored.durationMinutes)
        assertEquals(null, restored.location)
        assertTrue(restored.reminders.isEmpty())
    }

    @Test
    fun severalTemplatesKeepTheirOrder() {
        val all = listOf(dentist, EventTemplate(name = "مكالمة", durationMinutes = 30))
        assertEquals(listOf("طبيب الأسنان", "مكالمة"), EventTemplate.decodeAll(EventTemplate.encodeAll(all)).map { it.name })
    }
}
