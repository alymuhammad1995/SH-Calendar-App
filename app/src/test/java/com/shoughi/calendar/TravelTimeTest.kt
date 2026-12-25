package com.shoughi.calendar

import com.shoughi.calendar.domain.TravelTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

/**
 * The "time to leave": one number he sets, and the moment it turns into.
 *
 * The rule is small and it is the whole feature, so it is checked on its own: the alarm has to fire
 * before the event by exactly the travel time, and a step that wraps back to none has to actually
 * mean none rather than a one-minute journey.
 */
class TravelTimeTest {

    private val start = LocalDateTime.of(2026, 12, 26, 9, 0)

    @Test
    fun theAlarmIsTheTravelTimeBeforeTheEvent() {
        assertEquals(LocalDateTime.of(2026, 12, 26, 8, 30), TravelTime.leaveAt(start, 30))
        assertEquals(LocalDateTime.of(2026, 12, 26, 8, 0), TravelTime.leaveAt(start, 60))
        assertEquals(LocalDateTime.of(2026, 12, 26, 7, 0), TravelTime.leaveAt(start, 120))
    }

    @Test
    fun noTravelTimeIsNoAlarm() {
        assertNull(TravelTime.leaveAt(start, 0))
        assertNull(TravelTime.leaveAt(start, -15))
    }

    @Test
    fun theStepsWalkUpAndComeBackToNone() {
        assertEquals(15, TravelTime.next(0))
        assertEquals(30, TravelTime.next(15))
        assertEquals(120, TravelTime.next(90))
        assertEquals("after two hours it goes back to none", 0, TravelTime.next(120))
    }

    @Test
    fun aNumberThatIsNotAStepFallsBackToTheFirst() {
        assertEquals(0, TravelTime.next(37))
    }

    @Test
    fun everyStepIsAQuarterOfAnHourOrMore() {
        TravelTime.STEPS.drop(1).forEach { assertEquals(0, it % 15) }
    }
}
