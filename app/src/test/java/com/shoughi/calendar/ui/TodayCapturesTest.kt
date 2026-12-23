package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.HijriConverter
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The three screens the parent sends him, drawn on the real clock. Every other capture in this suite
 * pins its date so the layout stays still; that is fine for layout and useless as evidence of what
 * he will see today, and a pinned date has already been mistaken for a stale one once.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TodayCapturesTest {

    @get:Rule
    val compose = createComposeRule()

    private val today: LocalDate = LocalDate.now()
    private val hijri = HijriConverter.fromGregorian(today)

    private val events = listOf(
        CalendarEvent(
            id = 1,
            title = "اجتماع الفريق",
            start = today.atTime(10, 0),
            durationMinutes = 60,
            calendarId = 1
        ),
        CalendarEvent(
            id = 2,
            title = "دكتور",
            start = today.plusDays(1).atTime(17, 0),
            durationMinutes = 45,
            calendarId = 1
        )
    )

    private fun assertOnScreen(text: String) {
        assertTrue(
            "the capture has to carry $text, which is today",
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theMonthOnTheRealToday() {
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = YearMonth.from(today),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = events.groupBy { it.start.toLocalDate() },
                    today = today,
                    arabic = true,
                    primaryCalendar = PrimaryCalendar.GREGORIAN,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        assertOnScreen(DateNames.digits(today.dayOfMonth, true))
        assertOnScreen(DateNames.digits(hijri.day, true))
        compose.onRoot().captureChecked("build/screenshots/month-today-320.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theMonthInDetailsOnTheRealToday() {
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = YearMonth.from(today),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    density = MonthDensity.DETAILS,
                    eventsByDate = events.groupBy { it.start.toLocalDate() },
                    today = today,
                    arabic = true,
                    primaryCalendar = PrimaryCalendar.GREGORIAN,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        assertOnScreen(DateNames.digits(today.dayOfMonth, true))
        assertOnScreen(DateNames.digits(hijri.day, true))
        compose.onRoot().captureChecked("build/screenshots/month-details-today-320.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theAgendaOnTheRealToday() {
        compose.setContent {
            AppRoot(dark = false) {
                AgendaScreenContent(
                    anchor = today,
                    events = events.map {
                        EventRef(
                            id = it.id,
                            title = it.title,
                            start = it.start,
                            durationMinutes = it.durationMinutes,
                            calendarId = it.calendarId
                        )
                    },
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        assertOnScreen(DateNames.digits(today.dayOfMonth, true))
        assertOnScreen(DateNames.digits(hijri.day, true))
        compose.onRoot().captureChecked("build/screenshots/agenda-today-320.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theYearOnTheRealToday() {
        compose.setContent {
            AppRoot(dark = false) {
                YearScreenContent(
                    year = today.year,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = events.groupBy { it.start.toLocalDate() },
                    today = today,
                    arabic = true,
                    primaryCalendar = PrimaryCalendar.GREGORIAN,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        assertOnScreen(DateNames.digits(today.year, true))
        compose.onRoot().captureChecked("build/screenshots/year-today-320.png")
    }
}
