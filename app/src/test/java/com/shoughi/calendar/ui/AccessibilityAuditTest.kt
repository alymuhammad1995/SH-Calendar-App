package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.AppFont
import com.shoughi.calendar.ui.theme.ThemeMode
import com.shoughi.calendar.domain.Recurrence
import com.shoughi.calendar.domain.RecurrenceBasis
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * A screen reader pass, as far as it can be proven without ears: every control on the screens that
 * can be reached has to say what it is. A button that announces nothing is a button a blind user
 * cannot press, and Compose will happily draw one.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
class AccessibilityAuditTest {

    @get:Rule
    val compose = createComposeRule()

    /** Every node the reader can press has to carry a name: a description or a piece of text. */
    private fun assertEveryControlIsNamed(screen: String) {
        val pressable = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
            .fetchSemanticsNodes()
        val unnamed = pressable.filter { node ->
            !node.config.contains(SemanticsProperties.ContentDescription) &&
                !node.config.contains(SemanticsProperties.Text)
        }
        unnamed.forEach { node ->
            println(
                "UNNAMED " + screen + " id=" + node.id + " bounds=" + node.boundsInRoot +
                    " role=" + node.config.getOrNull(SemanticsProperties.Role) +
                    " testTag=" + node.config.getOrNull(SemanticsProperties.TestTag)
            )
        }
        assertTrue(
            screen + ": " + unnamed.size + " control(s) announce nothing, first at " +
                unnamed.take(3).joinToString {
                    it.id.toString() + " at " + it.boundsInRoot.toString() +
                        " role=" + it.config.getOrNull(SemanticsProperties.Role) +
                        " actions=" + it.config.getOrNull(SemanticsActions.OnClick)?.label
                },
            unnamed.isEmpty()
        )
    }

    /** The calendar itself, in each of its views: month, week, day, agenda. */
    private fun auditCalendar(mode: Int, screen: String) {
        val month = java.time.YearMonth.of(2026, 12)
        val today = java.time.LocalDate.of(2026, 12, 16)
        val events = mapOf(
            today to listOf(com.shoughi.calendar.data.CalendarEvent(2, "قهوة مع سارة", java.time.LocalDateTime.of(2026, 12, 16, 11, 0), 30)),
            java.time.LocalDate.of(2026, 12, 21) to listOf(com.shoughi.calendar.data.CalendarEvent(3, "اجتماع الفريق", java.time.LocalDateTime.of(2026, 12, 21, 9, 0), 60))
        )
        compose.setContent {
            AppRoot(dark = false) {
                CalendarScreenContent(
                    mode = mode,
                    month = month,
                    selectedDate = today,
                    firstDayOfWeek = java.time.DayOfWeek.SATURDAY,
                    eventsByDate = events,
                    flatEvents = events.entries.flatMap { (_, list) -> list.map { com.shoughi.calendar.domain.EventRef(it.id, it.title, it.start, it.durationMinutes) } },
                    today = today,
                    arabic = true,
                    modifier = androidx.compose.ui.Modifier.fillMaxSize()
                )
            }
        }
        assertEveryControlIsNamed(screen)
    }

    @Test
    fun theMonthViewIsFullyLabelled() = auditCalendar(0, "month")

    /** A day in the grid is read out as a date in both calendars, not as two bare numbers. */
    @Test
    fun aDayInTheGridIsReadOutAsADate() {
        auditCalendar(0, "month")
        val spoken = compose.onAllNodes(
            androidx.compose.ui.test.SemanticsMatcher("a day that names its date") { node ->
                node.config.contains(SemanticsProperties.ContentDescription) &&
                    node.config[SemanticsProperties.ContentDescription]
                        .any { it.contains("ديسمبر") && it.contains("رجب") }
            }
        ).fetchSemanticsNodes()
        assertTrue("no day cell says its date in both calendars", spoken.isNotEmpty())
        val today = compose.onAllNodes(
            androidx.compose.ui.test.SemanticsMatcher("today says so") { node ->
                node.config.contains(SemanticsProperties.ContentDescription) &&
                    node.config[SemanticsProperties.ContentDescription].any { it.contains("النهارده") }
            }
        ).fetchSemanticsNodes()
        assertTrue("today has to be read out as today", today.isNotEmpty())
    }

    @Test
    fun theWeekViewIsFullyLabelled() = auditCalendar(1, "week")

    @Test
    fun theDayViewIsFullyLabelled() = auditCalendar(2, "day")

    @Test
    fun theYearViewIsFullyLabelled() = auditCalendar(3, "year")

    @Test
    fun theSettingsSheetIsFullyLabelled() {
        compose.setContent {
            AppRoot(dark = false) {
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {},
                    font = AppFont.NOTO,
                    onFont = {}
                )
            }
        }
        assertEveryControlIsNamed("settings")
    }

    /** The agenda, the tasks, the search and the calendars: the screens the first pass did not reach. */
    @Test
    fun theAgendaIsFullyLabelled() = auditCalendar(4, "agenda")

    @Test
    fun theTasksScreenIsFullyLabelled() {
        compose.setContent {
            AppRoot(dark = false) {
                TasksScreen(
                    tasks = listOf(
                        com.shoughi.calendar.domain.Task(
                            id = 1,
                            title = "دفع الفاتورة",
                            dueDate = LocalDate.of(2026, 12, 26),
                            priority = 1
                        )
                    ),
                    today = LocalDate.of(2026, 12, 25),
                    lists = listOf("بيت"),
                    modifier = androidx.compose.ui.Modifier.fillMaxSize()
                )
            }
        }
        assertEveryControlIsNamed("tasks")
    }

    @Test
    fun theSearchScreenIsFullyLabelled() {
        compose.setContent {
            AppRoot(dark = false) {
                SearchScreen(
                    events = listOf(
                        com.shoughi.calendar.domain.EventRef(
                            1,
                            "قهوة مع سارة",
                            java.time.LocalDateTime.of(2026, 12, 25, 11, 0),
                            30
                        )
                    ),
                    modifier = androidx.compose.ui.Modifier.fillMaxSize()
                )
            }
        }
        assertEveryControlIsNamed("search")
    }

    @Test
    fun theCalendarListIsFullyLabelled() {
        compose.setContent {
            AppRoot(dark = false) {
                CalendarSwitcher(
                    calendars = listOf(
                        com.shoughi.calendar.domain.CalendarInfo(1, "شخصي", 0xFF0E7C74, true, 10, null),
                        com.shoughi.calendar.domain.CalendarInfo(2, "شغل", 0xFFB4650A, true, null, null)
                    ),
                    modifier = androidx.compose.ui.Modifier.fillMaxSize()
                )
            }
        }
        assertEveryControlIsNamed("calendars")
    }

    @Test
    fun theFullEventEditorIsFullyLabelled() {
        compose.setContent {
            AppRoot(dark = false) {
                EventEditorSheet(
                    arabic = true,
                    calendars = listOf(
                        com.shoughi.calendar.domain.CalendarInfo(1, "شخصي", 0xFF0E7C74, true, 10, null)
                    ),
                    initial = null,
                    startDate = LocalDate.of(2026, 12, 25),
                    onSave = { _, _ -> },
                    onCancel = {}
                )
            }
        }
        assertEveryControlIsNamed("event editor")
    }

    @Test
    fun theEventEditorIsFullyLabelled() {
        compose.setContent {
            AppRoot(dark = false) {
                QuickAddSheet(
                    arabic = true,
                    onSave = { _, _: Recurrence, _: List<Int>, _: String?, _: String?, _: RecurrenceBasis, _: LocalDate?, _: Long? -> true },
                    onCancel = {}
                )
            }
        }
        assertEveryControlIsNamed("event editor")
    }
}
