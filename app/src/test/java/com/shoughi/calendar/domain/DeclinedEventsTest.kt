package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** Declined invitations are shown until he says otherwise, and hidden only when he asks. */
class DeclinedEventsTest {

    private val items = listOf("قبول", "رفض", "لم يرد")
    private val declined = setOf("رفض")

    @Test
    fun theyAreShownByDefault() {
        assertEquals(items, DeclinedEvents.visible(items, { it in declined }, shown = true))
    }

    @Test
    fun hidingTakesOnlyTheDeclinedOnes() {
        assertEquals(listOf("قبول", "لم يرد"), DeclinedEvents.visible(items, { it in declined }, shown = false))
    }

    @Test
    fun anEmptyDayStaysEmpty() {
        assertEquals(
            emptyList<String>(),
            DeclinedEvents.visible(emptyList<String>(), { it in declined }, shown = false)
        )
    }
}
