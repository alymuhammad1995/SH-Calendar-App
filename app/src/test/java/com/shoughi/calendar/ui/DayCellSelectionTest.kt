package com.shoughi.calendar.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The selected day was drawn with a grey block behind it and, when it was today, a filled circle on
 * top: two highlights for one day. Today keeps only its circle, any other day takes the tint.
 */
class DayCellSelectionTest {

    private val tint = Color(0x1A0E7C74)
    private val transparent = Color.Transparent

    @Test
    fun todayTakesNoWashBecauseItsCircleAlreadyMarksIt() {
        assertEquals(transparent, dayCellBackground(isSelected = true, isToday = true, selection = tint))
    }

    @Test
    fun aSelectedDayThatIsNotTodayIsTinted() {
        assertEquals(tint, dayCellBackground(isSelected = true, isToday = false, selection = tint))
    }

    @Test
    fun anUnselectedDayIsLeftAlone() {
        assertEquals(transparent, dayCellBackground(isSelected = false, isToday = false, selection = tint))
        assertEquals(transparent, dayCellBackground(isSelected = false, isToday = true, selection = tint))
    }
}
