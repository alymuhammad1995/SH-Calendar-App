package com.shoughi.calendar.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A task that comes back: ticking it off moves it to its next day, and always to a day that is still
 * ahead, so a week of missed watering lands on tomorrow rather than on six days already gone.
 */
class TaskRepeatTest {

    private val today = LocalDate.of(2026, 12, 25)

    @Test
    fun aDailyTaskComesBackTomorrow() {
        assertEquals(
            LocalDate.of(2026, 12, 26),
            TaskRepeat.next(today, Recurrence.DAILY, 1, today)
        )
    }

    @Test
    fun aWeeklyTaskComesBackInSevenDays() {
        assertEquals(
            LocalDate.of(2027, 1, 1),
            TaskRepeat.next(today, Recurrence.WEEKLY, 1, today)
        )
    }

    @Test
    fun aMonthlyTaskKeepsItsDayOfTheMonth() {
        assertEquals(
            LocalDate.of(2027, 1, 25),
            TaskRepeat.next(today, Recurrence.MONTHLY, 1, today)
        )
    }

    @Test
    fun aMonthlyTaskOnTheThirtyFirstClampsToAShortMonth() {
        assertEquals(
            LocalDate.of(2027, 2, 28),
            TaskRepeat.next(LocalDate.of(2027, 1, 31), Recurrence.MONTHLY, 1, LocalDate.of(2027, 1, 31))
        )
    }

    @Test
    fun aTaskMissedForAWeekLandsOnTomorrow() {
        assertEquals(
            LocalDate.of(2026, 12, 26),
            TaskRepeat.next(LocalDate.of(2026, 12, 18), Recurrence.DAILY, 1, today)
        )
    }

    @Test
    fun everyThreeDaysIsHonoured() {
        assertEquals(
            LocalDate.of(2026, 12, 26),
            TaskRepeat.next(LocalDate.of(2026, 12, 23), Recurrence.DAILY, 3, today)
        )
    }

    @Test
    fun aTaskThatDoesNotRepeatKeepsItsDay() {
        assertEquals(today, TaskRepeat.next(today, Recurrence.NONE, 1, today))
    }
}
