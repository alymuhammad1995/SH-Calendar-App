package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** The time range the agenda prints under an event title. */
class ClockRangeTest {

    @Test
    fun aMorningRangeNamesBothEnds() {
        assertEquals("٩:٠٠ ص – ١٠:٠٠ ص", DateNames.clockRange(9, 0, 10, 0, arabic = true))
    }

    @Test
    fun anAfternoonRangeNamesBothEnds() {
        assertEquals("٥:٠٠ م – ٦:٠٠ م", DateNames.clockRange(17, 0, 18, 0, arabic = true))
    }

    @Test
    fun aRangeAcrossNoonPrintsBothMeridiems() {
        assertEquals("١١:٣٠ ص – ١٢:٣٠ م", DateNames.clockRange(11, 30, 12, 30, arabic = true))
    }

    @Test
    fun aRangeAcrossMidnightPrintsBothMeridiems() {
        assertEquals("١١:٠٠ م – ١٢:٠٠ ص", DateNames.clockRange(23, 0, 0, 0, arabic = true))
    }

    @Test
    fun englishUsesLatinDigitsAndAmPm() {
        assertEquals("9:00 AM – 10:00 AM", DateNames.clockRange(9, 0, 10, 0, arabic = false))
        assertEquals("11:30 AM – 12:30 PM", DateNames.clockRange(11, 30, 12, 30, arabic = false))
    }

    @Test
    fun minutesAreAlwaysTwoDigits() {
        assertEquals("٩:٠٥ ص – ١٠:٠٠ ص", DateNames.clockRange(9, 5, 10, 0, arabic = true))
    }
}
