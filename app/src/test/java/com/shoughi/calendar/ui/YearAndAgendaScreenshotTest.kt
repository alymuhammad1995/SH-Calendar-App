package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.LaidOutEvent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Renders the real year page and agenda on the JVM at the two widths that matter: 320dp, which is
 * the emulator's phone geometry, and 411dp, which is closer to the device the app is judged on. The
 * PNGs are the record that the type is readable; the floors themselves are held by
 * [ReadabilityMetricsTest].
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class YearAndAgendaScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 18)

    private val decemberEvents = listOf(
        CalendarEvent(1, "قهوة مع سارة", LocalDateTime.of(2026, 12, 18, 11, 0), 30),
        CalendarEvent(2, "اجتماع الفريق", LocalDateTime.of(2026, 12, 21, 9, 0), 60),
        CalendarEvent(3, "دكتور", LocalDateTime.of(2026, 12, 25, 17, 0), 45),
        CalendarEvent(4, "تمرين", LocalDateTime.of(2026, 12, 28, 18, 30), 90)
    )

    private val eventsByDate = decemberEvents.groupBy { it.start.toLocalDate() }

    private val agendaEvents = listOf(
        EventRef(1, "قهوة مع سارة", LocalDateTime.of(2026, 12, 18, 11, 0), 30),
        EventRef(2, "اجتماع الفريق", LocalDateTime.of(2026, 12, 18, 14, 0), 90),
        EventRef(3, "مراجعة التصميم مع الفريق بالكامل", LocalDateTime.of(2026, 12, 19, 9, 0), 60),
        EventRef(4, "دكتور", LocalDateTime.of(2026, 12, 21, 17, 0), 45),
        EventRef(5, "تمرين", LocalDateTime.of(2026, 12, 25, 18, 30), 90)
    )

    private fun renderYear(dark: Boolean, black: Boolean = false) {
        compose.setContent {
            AppRoot(dark = dark, black = black) {
                YearScreenContent(
                    year = 2026,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = eventsByDate,
                    today = today,
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    private fun renderAgenda(dark: Boolean = false, events: List<EventRef> = agendaEvents) {
        compose.setContent {
            AppRoot(dark = dark) {
                AgendaScreenContent(
                    anchor = today,
                    events = events,
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun yearAtEmulatorWidthLight() {
        renderYear(dark = false)
        compose.onRoot().captureChecked("build/screenshots/year-320-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun aDayInTheYearPageIsShadedByWhatItHolds() {
        // Three days in one month, holding one, two and three things: the year page has to show the
        // difference, or the shading is decoration rather than information.
        fun eventsOn(day: Int, count: Int) = (1..count).map { index ->
            CalendarEvent(
                id = day * 10L + index,
                title = "موعد $index",
                start = LocalDateTime.of(2026, 12, day, 9 + index, 0),
                durationMinutes = 30
            )
        }
        val busy = (eventsOn(8, 1) + eventsOn(15, 2) + eventsOn(22, 3)).groupBy { it.start.toLocalDate() }
        compose.setContent {
            AppRoot(dark = false) {
                YearScreenContent(
                    year = 2026,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = busy,
                    today = LocalDate.of(2026, 1, 1),
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/year-busy-steps.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun yearAtEmulatorWidthDark() {
        renderYear(dark = true)
        compose.onRoot().captureChecked("build/screenshots/year-320-dark.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun yearAtEmulatorWidthBlack() {
        renderYear(dark = true, black = true)
        compose.onRoot().captureChecked("build/screenshots/year-320-black.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun yearAtPhoneWidthLight() {
        renderYear(dark = false)
        compose.onRoot().captureChecked("build/screenshots/year-411-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun agendaAtEmulatorWidthLight() {
        renderAgenda()
        compose.onRoot().captureChecked("build/screenshots/agenda-320-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun agendaAtEmulatorWidthDark() {
        renderAgenda(dark = true)
        compose.onRoot().captureChecked("build/screenshots/agenda-320-dark.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun agendaWithNothingComingUp() {
        renderAgenda(events = emptyList())
        compose.onRoot().captureChecked("build/screenshots/agenda-320-empty.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theMonthWithTasksOnTheirDays() {
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = java.time.YearMonth.from(today),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = mapOf(
                        today to listOf(
                            CalendarEvent(
                                id = 1, title = "اجتماع الفريق", start = today.atTime(10, 0),
                                durationMinutes = 60, calendarId = 1
                            )
                        )
                    ),
                    tasksByDate = mapOf(
                        today to listOf(
                            com.shoughi.calendar.domain.Task(1, "اتصل بالدكتور", today, done = false),
                            com.shoughi.calendar.domain.Task(2, "اشتري هدية", today, done = true)
                        ),
                        today.plusDays(2) to listOf(
                            com.shoughi.calendar.domain.Task(3, "راجع الفاتورة", today.plusDays(2), done = false)
                        )
                    ),
                    today = today,
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/month-with-tasks.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theWeekWithItsAllDayRow() {
        val monday = today.with(java.time.DayOfWeek.SATURDAY)
        compose.setContent {
            AppRoot(dark = false) {
                WeekScreenContent(
                    weekStart = monday,
                    today = monday.plusDays(1),
                    events = listOf(
                        EventRef(
                            id = 1, title = "مؤتمر", start = monday.atStartOfDay(),
                            durationMinutes = 1440 * 2, allDay = true, calendarId = 1
                        ),
                        EventRef(
                            id = 2, title = "اجتماع الفريق", start = monday.plusDays(1).atTime(10, 0),
                            durationMinutes = 60, calendarId = 1
                        )
                    ),
                    selectedDate = monday.plusDays(1),
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/week-all-day.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theDayViewWithTheCurrentTimeLine() {
        compose.setContent {
            AppRoot(dark = false) {
                DayColumn(
                    events = listOf(
                        LaidOutEvent(1, "اجتماع الفريق", today.atTime(10, 0), today.atTime(11, 0), 0, 1),
                        LaidOutEvent(2, "غدا مع سارة", today.atTime(15, 0), today.atTime(16, 0), 0, 1)
                    ),
                    arabic = true,
                    modifier = Modifier.fillMaxSize(),
                    showHourLabels = true,
                    date = java.time.LocalDate.now(),
                    clock = { java.time.LocalTime.of(14, 30) }
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/day-with-now-line.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theTaskListAtEmulatorWidth() {
        compose.setContent {
            AppRoot(dark = false) {
                TasksScreen(
                    tasks = listOf(
                        com.shoughi.calendar.domain.Task(1, "اتصل بالدكتور", today, done = false),
                        com.shoughi.calendar.domain.Task(2, "اشتري هدية", today.minusDays(2), done = false),
                        com.shoughi.calendar.domain.Task(3, "راجع الفاتورة", null, done = false),
                        com.shoughi.calendar.domain.Task(4, "جدد الاشتراك", today, done = true)
                    ),
                    today = today,
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/tasks-320-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theThemeSettingsSheet() {
        compose.setContent {
            AppRoot(dark = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                ) {
                    SettingsSheet(
                        mode = com.shoughi.calendar.ui.theme.ThemeMode.DARK,
                        onPick = {}
                    )
                }
            }
        }
        compose.onRoot().captureChecked("build/screenshots/settings-320-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theThemeSettingsSheetInDark() {
        compose.setContent {
            AppRoot(dark = true) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                ) {
                    SettingsSheet(
                        mode = com.shoughi.calendar.ui.theme.ThemeMode.DARK,
                        onPick = {}
                    )
                }
            }
        }
        compose.onRoot().captureChecked("build/screenshots/settings-320-dark.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun searchResultsAtEmulatorWidth() {
        compose.setContent {
            AppRoot(dark = false) {
                SearchScreen(events = agendaEvents, arabic = true, modifier = Modifier.fillMaxSize())
            }
        }
        compose.onNodeWithTag("search-field").performTextInput("تمرين")
        compose.waitForIdle()
        compose.onRoot().captureChecked("build/screenshots/search-320-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theQuickAddSheetWithItsReminderChips() {
        compose.setContent {
            AppRoot(dark = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                ) {
                    QuickAddSheet(arabic = true, onSave = { _, _, _, _, _, _, _, _ -> true }, onCancel = {})
                }
            }
        }
        compose.onRoot().captureChecked("build/screenshots/quick-add-320-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theQuickAddSheetAsksWhichCalendarAMonthlyRepeatCountsIn() {
        compose.setContent {
            AppRoot(dark = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                ) {
                    QuickAddSheet(arabic = true, onSave = { _, _, _, _, _, _, _, _ -> true }, onCancel = {})
                }
            }
        }
        // A plain event first: the row must not be there until the repeat can differ between the two.
        compose.onRoot().captureChecked("build/screenshots/quick-add-320-monthly-off.png")
        compose.onNodeWithTag("repeat-YEARLY").performClick()
        // The row appears with the Gregorian chip on, because that is what every event so far means.
        compose.onNodeWithTag("basis-gregorian").assertIsSelected()
        compose.onNodeWithTag("basis-hijri").assertIsNotSelected().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("basis-hijri").assertIsSelected()
        compose.onRoot().captureChecked("build/screenshots/quick-add-320-hijri-year.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theQuickAddSheetWithTheHijriDayPickerOpen() {
        compose.setContent {
            AppRoot(dark = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                ) {
                    QuickAddSheet(
                        arabic = true,
                        primaryCalendar = PrimaryCalendar.HIJRI,
                        hijriAdjustment = 0,
                        firstDayOfWeek = java.time.DayOfWeek.SATURDAY,
                        onSave = { _, _, _, _, _, _, _, _ -> true },
                        onCancel = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("quick-add-date").performClick()
        compose.waitForIdle()
        compose.onRoot().captureChecked("build/screenshots/quick-add-320-hijri-picker.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theSamePickerDrawnAsAGregorianMonth() {
        compose.setContent {
            AppRoot(dark = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                ) {
                    QuickAddSheet(
                        arabic = true,
                        primaryCalendar = PrimaryCalendar.GREGORIAN,
                        hijriAdjustment = 0,
                        firstDayOfWeek = java.time.DayOfWeek.SATURDAY,
                        onSave = { _, _, _, _, _, _, _, _ -> true },
                        onCancel = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("quick-add-date").performClick()
        compose.waitForIdle()
        compose.onRoot().captureChecked("build/screenshots/quick-add-320-gregorian-picker.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun aHijriSentenceShowsItsDayInThePreview() {
        compose.setContent {
            AppRoot(dark = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                ) {
                    QuickAddSheet(
                        arabic = true,
                        primaryCalendar = PrimaryCalendar.HIJRI,
                        onSave = { _, _, _, _, _, _, _, _ -> true },
                        onCancel = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("quick-add-field").performTextInput("١ رمضان إفطار")
        compose.waitForIdle()
        compose.onRoot().captureChecked("build/screenshots/quick-add-320-hijri-typed.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theQuickAddSheetInDark() {
        compose.setContent {
            AppRoot(dark = true) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                ) {
                    QuickAddSheet(arabic = true, onSave = { _, _, _, _, _, _, _, _ -> true }, onCancel = {})
                }
            }
        }
        compose.onRoot().captureChecked("build/screenshots/quick-add-320-dark.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun agendaAtPhoneWidthLight() {
        renderAgenda()
        compose.onRoot().captureChecked("build/screenshots/agenda-411-light.png")
    }
}
