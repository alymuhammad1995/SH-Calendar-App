package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** An event can remind more than once; these are the offsets and the words for them. */
class RemindersTest {

    @Test
    fun aStoredListComesBackInOrder() {
        assertEquals(listOf(10, 60, 1440), Reminders.parse("60,10,1440"))
    }

    @Test
    fun junkInTheColumnIsDroppedRatherThanCrashing() {
        assertEquals(listOf(10), Reminders.parse("10, ,abc,-5"))
    }

    @Test
    fun anEmptyColumnMeansNoExtraReminders() {
        assertEquals(emptyList<Int>(), Reminders.parse(""))
    }

    @Test
    fun encodingSortsAndDropsDuplicates() {
        assertEquals("10,60", Reminders.encode(listOf(60, 10, 10)))
    }

    @Test
    fun aRoundTripKeepsTheOffsets() {
        val offsets = listOf(0, 10, 30, 60, 1440)
        assertEquals(offsets, Reminders.parse(Reminders.encode(offsets)))
    }

    @Test
    fun noEventArmsMoreThanTheCap() {
        val tooMany = (1..20).map { it * 5 }
        assertEquals(Reminders.MAX, Reminders.encode(tooMany).split(',').size)
    }
}
