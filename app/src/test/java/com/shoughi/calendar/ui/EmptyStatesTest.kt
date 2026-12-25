package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.Task
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * The empty screens: a day with nothing, a week with nothing, a search that finds nothing, and a
 * task list with nothing in it. Each has to say the fact and what he can do instead, and a screen
 * that has something in it must not say it is empty.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class EmptyStatesTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun aDayWithNothingSaysSoAndOffersTheButton() {
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = YearMonth.of(2026, 12),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = emptyMap(),
                    today = today,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("month-day-empty").assertIsDisplayed()
        compose.onNodeWithText("لا مواعيد في هذا اليوم").assertIsDisplayed()
        compose.onNodeWithText("اضغط + لإضافة موعد").assertIsDisplayed()
    }

    @Test
    fun aDayWithAnEventIsNotCalledEmpty() {
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = YearMonth.of(2026, 12),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = mapOf(
                        today to listOf(
                            CalendarEvent(1, "قهوة مع سارة", LocalDateTime.of(2026, 12, 18, 11, 0), 30)
                        )
                    ),
                    today = today,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("month-day-empty").assertDoesNotExist()
        compose.onNodeWithText("قهوة مع سارة").assertIsDisplayed()
    }

    @Test
    fun anEmptyDayColumnAsksForADrag() {
        compose.setContent {
            AppRoot(dark = false) {
                DayScreenContent(
                    date = today,
                    events = emptyList(),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("day-empty").assertIsDisplayed()
        compose.onNodeWithText("اسحب في الشبكة لإنشاء موعد").assertIsDisplayed()
    }

    @Test
    fun anEmptyWeekSaysSo() {
        compose.setContent {
            AppRoot(dark = false) {
                WeekScreenContent(
                    weekStart = today,
                    today = today,
                    events = emptyList(),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("week-empty").assertIsDisplayed()
        compose.onNodeWithText("لا مواعيد هذا الأسبوع").assertIsDisplayed()
    }

    @Test
    fun aSearchThatFindsNothingSuggestsAnotherWord() {
        compose.setContent {
            AppRoot(dark = false) {
                SearchScreen(
                    events = listOf(
                        EventRef(1, "قهوة مع سارة", LocalDateTime.of(2026, 12, 18, 11, 0), 30)
                    ),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("search-field").performTextInput("ززز")
        compose.onNodeWithTag("search-empty").assertIsDisplayed()
        compose.onNodeWithText("لا نتائج").assertIsDisplayed()
        compose.onNodeWithText("جرّب كلمة أخرى").assertIsDisplayed()
    }

    @Test
    fun anEmptyTaskListSaysHowToFillIt() {
        compose.setContent {
            AppRoot(dark = false) {
                TasksScreen(tasks = emptyList(), today = today, modifier = Modifier.fillMaxSize())
            }
        }
        compose.onNodeWithTag("tasks-empty").assertIsDisplayed()
        compose.onNodeWithText("لا مهام").assertIsDisplayed()
        compose.onNodeWithText("اكتب مهمة في الأسفل وأضفها").assertIsDisplayed()
    }

    @Test
    fun aTaskListWithATaskIsNotCalledEmpty() {
        compose.setContent {
            AppRoot(dark = false) {
                TasksScreen(
                    tasks = listOf(Task(id = 1, title = "دفع الفاتورة")),
                    today = today,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("tasks-empty").assertDoesNotExist()
        compose.onNodeWithTag("tasks-list").assertIsDisplayed()
    }

    @Test
    fun anEmptyAgendaKeepsItsOwnWords() {
        compose.setContent {
            AppRoot(dark = false) {
                AgendaScreenContent(
                    anchor = today,
                    events = emptyList(),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("agenda-empty").assertIsDisplayed()
        compose.onNodeWithText("لا مواعيد قادمة").assertIsDisplayed()
        compose.onNodeWithText("اضغط + لإضافة موعد").assertIsDisplayed()
    }
}
