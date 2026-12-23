package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.CalendarInfo
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate
import com.shoughi.calendar.domain.HijriOccasions
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The Hijri occasions on the month page: Ramadan itself, the two Eids, and the day of Arafah, drawn
 * where the converter puts them. And the calendar row that lets him hide the lot.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HijriOccasionsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val occasionsCalendarId = 7L
    private val firstOfDhulHijjah = HijriConverter.toGregorian(HijriDate(1448, 12, 1))

    /** The same call the month page makes, so the capture proves the dates as well as the drawing. */
    private fun occasionEvents(from: LocalDate, to: LocalDate): List<CalendarEvent> =
        HijriOccasions.between(from, to).mapIndexed { index, (occasion, date) ->
            CalendarEvent(
                id = -(index + 1L),
                title = occasion.nameAr,
                start = date.atStartOfDay(),
                allDay = true,
                reminders = emptyList(),
                calendarId = occasionsCalendarId
            )
        }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theMonthOfArafahAndTheEid() {
        // Dhu al-Hijjah holds two occasions, so one picture proves both land on their own days.
        val month = YearMonth.from(firstOfDhulHijjah)
        val events = occasionEvents(month.atDay(1), month.atEndOfMonth())
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = month,
                    selectedDate = HijriConverter.toGregorian(HijriDate(1448, 12, 9)),
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = events.groupBy { it.start.toLocalDate() },
                    arabic = true,
                    primaryCalendar = PrimaryCalendar.HIJRI,
                    hijriMonthAnchor = HijriDate(1448, 12, 1),
                    today = HijriConverter.toGregorian(HijriDate(1448, 12, 9)),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/month-hijri-occasions-320.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theOccasionsCalendarShipsSwitchedOn() {
        // The state a fresh install is in: the occasions row is there and its switch is on.
        val calendars = listOf(
            CalendarInfo(1, "التقويم", 0xFF0E7C74, visible = true),
            CalendarInfo(2, "شغل", 0xFF2F6FED, visible = true),
            // The reminder is null on the real row: an all day occasion would ring at midnight.
            CalendarInfo(occasionsCalendarId, HijriOccasions.CALENDAR_NAME, 0xFF8B5CF6, visible = true, defaultReminderMinutes = null)
        )
        compose.setContent {
            AppRoot(dark = false) {
                CalendarSwitcher(calendars = calendars, modifier = Modifier.fillMaxWidth())
            }
        }
        compose.onRoot().captureChecked("build/screenshots/calendars-occasions-on-320.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theOccasionsCalendarSitsInTheListAndCanBeHidden() {
        val calendars = listOf(
            CalendarInfo(1, "التقويم", 0xFF0E7C74, visible = true),
            CalendarInfo(2, "شغل", 0xFF2F6FED, visible = true),
            CalendarInfo(occasionsCalendarId, HijriOccasions.CALENDAR_NAME, 0xFF8B5CF6, visible = false)
        )
        compose.setContent {
            AppRoot(dark = false) {
                CalendarSwitcher(calendars = calendars, modifier = Modifier.fillMaxWidth())
            }
        }
        compose.onRoot().captureChecked("build/screenshots/calendars-with-occasions-320.png")
    }
}
