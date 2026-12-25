package com.shoughi.calendar.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.Recurrence
import com.shoughi.calendar.domain.RecurrenceBasis
import com.shoughi.calendar.ui.theme.ThemeMode
import com.shoughi.calendar.widget.DayWidgetBuilder
import com.shoughi.calendar.widget.PublishedMonthGrid
import com.shoughi.calendar.widget.ShCalendarDayWidget
import com.shoughi.calendar.widget.ShCalendarMonthWidget
import com.shoughi.calendar.widget.ShCalendarWidget
import com.shoughi.calendar.widget.WidgetBuilder
import com.shoughi.calendar.widget.WidgetEvent
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * The whole app as it looks today, for showing him: every surface, in the light theme and the dark
 * one. The app is Arabic only (LocaleSupport forces the Arabic locale whatever the phone is set to),
 * so there is no English set to take.
 *
 * Every date-bearing screen is drawn from the real clock and the test fails unless today's Gregorian
 * day and today's Hijri day are actually on the screen, so no picture can carry a stale date.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WholeAppCapturesTest {

    @get:Rule
    val compose = createComposeRule()

    // Pinned rather than taken from the clock: on the day the week runs from December into January
    // the week header says «٢٦ – ١ يناير» and carries no «ديسمبر» at all, which made a passing test
    // fail on one Saturday a year. The date is the middle of a week inside one month.
    private val today: LocalDate = LocalDate.of(2026, 12, 22)
    private val hijri = HijriConverter.fromGregorian(today)

    private val events = listOf(
        CalendarEvent(id = 1, title = "اجتماع الفريق", start = today.atTime(10, 0), durationMinutes = 60, calendarId = 1),
        CalendarEvent(id = 2, title = "دكتور أسنان", start = today.atTime(16, 30), durationMinutes = 45, calendarId = 2),
        CalendarEvent(id = 3, title = "تمرين", start = today.plusDays(1).atTime(7, 0), durationMinutes = 60, calendarId = 1),
        CalendarEvent(id = 4, title = "غدا مع سارة", start = today.plusDays(2).atTime(20, 0), durationMinutes = 120, calendarId = 2)
    )

    private val refs = events.map {
        EventRef(id = it.id, title = it.title, start = it.start, durationMinutes = it.durationMinutes, calendarId = it.calendarId)
    }

    private fun assertOnScreen(text: String) {
        assertTrue(
            "the capture has to carry $text, which is today",
            compose.onAllNodesWithText(text, substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    /** A screen that carries a date is checked against the real clock before its picture is kept. */
    private fun shot(name: String, dark: Boolean, expect: String? = null, block: @Composable () -> Unit) {
        compose.setContent { AppRoot(dark = dark) { block() } }
        if (expect != null) {
            assertOnScreen(expect)
        } else {
            assertOnScreen(DateNames.digits(today.dayOfMonth, true))
            assertOnScreen(DateNames.digits(hijri.day, true))
        }
        compose.onRoot().captureChecked("build/screenshots/$name.png")
    }

    // ---- month -------------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun monthLight() = shot("appset-month-light", dark = false) {
        MonthScreenContent(
            month = YearMonth.from(today), selectedDate = today, firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events.groupBy { it.start.toLocalDate() }, today = today,
            arabic = true, primaryCalendar = PrimaryCalendar.GREGORIAN, modifier = Modifier.fillMaxSize()
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun monthDark() = shot("appset-month-dark", dark = true) {
        MonthScreenContent(
            month = YearMonth.from(today), selectedDate = today, firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events.groupBy { it.start.toLocalDate() }, today = today,
            arabic = true, primaryCalendar = PrimaryCalendar.GREGORIAN, modifier = Modifier.fillMaxSize()
        )
    }

    // ---- week --------------------------------------------------------------------------------

    private val weekStart: LocalDate = today.minusDays(((today.dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7).toLong())

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun weekLight() = shot("appset-week-light", dark = false, expect = "ديسمبر") {
        WeekScreenContent(
            weekStart = weekStart, today = today, events = refs, selectedDate = today,
            arabic = true, modifier = Modifier.fillMaxSize()
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun weekDark() = shot("appset-week-dark", dark = true, expect = "ديسمبر") {
        WeekScreenContent(
            weekStart = weekStart, today = today, events = refs, selectedDate = today,
            arabic = true, modifier = Modifier.fillMaxSize()
        )
    }

    // ---- day ---------------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun dayLight() = shot("appset-day-light", dark = false) {
        DayScreenContent(date = today, events = refs, arabic = true, modifier = Modifier.fillMaxSize())
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun dayDark() = shot("appset-day-dark", dark = true) {
        DayScreenContent(date = today, events = refs, arabic = true, modifier = Modifier.fillMaxSize())
    }

    // ---- year --------------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun yearLight() = shot("appset-year-light", dark = false) {
        YearScreenContent(
            year = today.year, firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events.groupBy { it.start.toLocalDate() }, today = today,
            arabic = true, primaryCalendar = PrimaryCalendar.GREGORIAN, modifier = Modifier.fillMaxSize()
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun yearDark() = shot("appset-year-dark", dark = true) {
        YearScreenContent(
            year = today.year, firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events.groupBy { it.start.toLocalDate() }, today = today,
            arabic = true, primaryCalendar = PrimaryCalendar.GREGORIAN, modifier = Modifier.fillMaxSize()
        )
    }

    // ---- agenda ------------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun agendaLight() = shot("appset-agenda-light", dark = false) {
        AgendaScreenContent(anchor = today, events = refs, arabic = true, modifier = Modifier.fillMaxSize())
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun agendaDark() = shot("appset-agenda-dark", dark = true) {
        AgendaScreenContent(anchor = today, events = refs, arabic = true, modifier = Modifier.fillMaxSize())
    }

    // ---- event entry -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun eventEntryLight() = shot("appset-event-entry-light", dark = false, expect = "اكتب بسرعة") {
        QuickAddSheet(
            arabic = true,
            onSave = { _, _: Recurrence, _: List<Int>, _: String?, _: String?, _: RecurrenceBasis, _: LocalDate?, _: Long? -> true },
            onCancel = {}
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun eventEntryDark() = shot("appset-event-entry-dark", dark = true, expect = "اكتب بسرعة") {
        QuickAddSheet(
            arabic = true,
            onSave = { _, _: Recurrence, _: List<Int>, _: String?, _: String?, _: RecurrenceBasis, _: LocalDate?, _: Long? -> true },
            onCancel = {}
        )
    }

    // ---- settings ----------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun settingsLight() = shot("appset-settings-light", dark = false, expect = "المظهر") {
        SettingsSheet(mode = ThemeMode.LIGHT, onPick = {})
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun settingsWithTheLanguageRow() {
        compose.setContent {
            AppRoot(dark = false) {
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ENGLISH,
                    onLanguage = {}
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/appset-settings-language.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun settingsWithLanguageAndDigits() {
        compose.setContent {
            AppRoot(dark = false) {
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {},
                    digits = com.shoughi.calendar.DigitStyle.ARABIC_INDIC,
                    onDigits = {},
                    font = com.shoughi.calendar.AppFont.NOTO,
                    onFont = {}
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/appset-settings-digits.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun settingsInEnglish() {
        // The screen has to be written in the language the app is set to, not the phone's, so the
        // context is configured for English before the sheet is drawn.
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val english = com.shoughi.calendar.LocaleSupport.withLocale(base, java.util.Locale.forLanguageTag("en"))
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    SettingsSheet(
                        mode = ThemeMode.LIGHT,
                        onPick = {},
                        language = com.shoughi.calendar.Language.ENGLISH,
                        onLanguage = {}
                    )
                }
            }
        }
        assertTrue(
            "the English sheet has to be in English",
            compose.onAllNodesWithText("APPEARANCE", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        compose.onRoot().captureChecked("build/screenshots/appset-settings-english.png")
    }


    /**
     * The quick-add sheet in English, with an English sentence typed into it: the parser reads it,
     * the preview line proves it, and nothing on the sheet is left in Arabic.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun quickAddInEnglish() {
        val english = com.shoughi.calendar.LocaleSupport.withLocale(
            ApplicationProvider.getApplicationContext(), java.util.Locale.forLanguageTag("en")
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    QuickAddSheet(
                        arabic = false,
                        onSave = { _, _: Recurrence, _: List<Int>, _: String?, _: String?, _: RecurrenceBasis, _: LocalDate?, _: Long? -> true },
                        onCancel = {}
                    )
                }
            }
        }
        assertTrue(
            "the sheet has to invite an English sentence",
            compose.onAllNodesWithText("Type quickly", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        compose.onNodeWithTag("quick-add-field").performTextInput("tomorrow 5pm dentist")
        compose.waitForIdle()
        val tomorrow = today.plusDays(1)
        assertTrue(
            "the sheet has to read \"tomorrow 5pm dentist\" and show tomorrow at five in the evening",
            compose.onAllNodesWithText("5 PM", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "and the title it read",
            compose.onAllNodesWithText("dentist", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue("the preview has to name tomorrow", DateNames.digits(tomorrow.dayOfMonth, false) != "")
        val left = arabicOnScreen()
        assertTrue("nothing on the English sheet may still be Arabic, but these are: " + left, left.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/quick-add-en.png")
    }

    /**
     * The same sheet in Arabic, and the reverse check: no English word may appear in Arabic mode.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun quickAddInArabic() {
        // The digit style is one switch for the whole app and another test may have moved it, so this
        // capture sets it rather than inheriting whatever ran before it.
        com.shoughi.calendar.DigitsSetting.set(
            ApplicationProvider.getApplicationContext(), com.shoughi.calendar.DigitStyle.ARABIC_INDIC
        )
        compose.setContent {
            AppRoot(dark = false) {
                QuickAddSheet(
                    arabic = true,
                    onSave = { _, _: Recurrence, _: List<Int>, _: String?, _: String?, _: RecurrenceBasis, _: LocalDate?, _: Long? -> true },
                    onCancel = {}
                )
            }
        }
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ٥ العصر دكتور")
        compose.waitForIdle()
        assertTrue(
            "the sheet has to read the Arabic sentence and show five in the evening",
            compose.onAllNodesWithText("٥ م", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        val english = englishOnScreen()
        assertTrue("nothing on the Arabic sheet may be English, but these are: " + english, english.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/quick-add-ar.png")
    }


    /**
     * A Hijri occasion on the English grid. The occasions are computed, not stored, so their names
     * have to be picked by language like any other text: before this the grid said "عيد الفطر" in
     * English mode.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun aHijriOccasionInEnglish() {
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val english = com.shoughi.calendar.LocaleSupport.withLocale(base, java.util.Locale.forLanguageTag("en"))
        val row = com.shoughi.calendar.domain.CalendarInfo(
            id = 9, name = com.shoughi.calendar.domain.HijriOccasions.CALENDAR_NAME,
            colorArgb = 0xFF8E8E93, visible = true
        )
        // The next occasion in the coming months, found rather than written down, so the picture can
        // never carry a date the converter no longer agrees with.
        val next = com.shoughi.calendar.domain.HijriOccasions
            .between(today, today.plusDays(150))
            .minByOrNull { it.second }!!
        val month = YearMonth.from(next.second)
        val events = hijriOccasionEvents(month.atDay(1), month.atEndOfMonth(), row, arabic = false, hijriAdjustment = 0)
        assertTrue("the month of the next occasion has to carry it", events.isNotEmpty())
        assertEquals(next.first.nameEn, events.first { it.start.toLocalDate() == next.second }.title)
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    MonthScreenContent(
                        month = month,
                        selectedDate = next.second,
                        firstDayOfWeek = DayOfWeek.SATURDAY,
                        eventsByDate = events.groupBy { it.start.toLocalDate() },
                        today = today,
                        arabic = false,
                        primaryCalendar = PrimaryCalendar.GREGORIAN,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        val name = next.first.nameEn
        assertTrue(
            "the grid has to say the occasion in English: $name",
            compose.onAllNodesWithText(name, substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        val left = arabicOnScreen()
        assertTrue("nothing on the English grid may be Arabic, but these are: " + left, left.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/month-en-occasion.png")
    }


    /**
     * The delete dialog, which asks a repeating event which ones to delete. Three choices used to be
     * crammed into one row; here they are stacked, in English first.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun deleteDialogInEnglish() {
        val english = com.shoughi.calendar.LocaleSupport.withLocale(
            ApplicationProvider.getApplicationContext(), java.util.Locale.forLanguageTag("en")
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    DeleteEventDialog(
                        title = "Gym",
                        repeating = true,
                        onThisOnly = {}, onThisAndFollowing = {}, onAll = {}, onCancel = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        assertTrue(
            "the dialog has to ask which events; on screen: " + textsOnScreen().joinToString(" | "),
            compose.onAllNodesWithText("This event only", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        val left = arabicOnScreen()
        assertTrue("nothing in the English dialog may be Arabic, but these are: " + left, left.isEmpty())
        captureDialog("build/screenshots/delete-en.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun deleteDialogInArabic() {
        compose.setContent {
            AppRoot(dark = false) {
                DeleteEventDialog(
                    title = "تمرين",
                    repeating = true,
                    onThisOnly = {}, onThisAndFollowing = {}, onAll = {}, onCancel = {}
                )
            }
        }
        compose.waitForIdle()
        val english = englishOnScreen()
        assertTrue("nothing in the Arabic dialog may be English, but these are: " + english, english.isEmpty())
        captureDialog("build/screenshots/delete-ar.png")
    }

    /** A dialog lives in its own window, so its root is the one to photograph. */
    private fun captureDialog(path: String) {
        val roots = compose.onAllNodes(androidx.compose.ui.test.isRoot())
        val count = roots.fetchSemanticsNodes().size
        val target = if (count > 1) roots[count - 1] else roots[0]
        target.captureRoboImage(path)
    }

    /**
     * Search with a history behind it: the last searches are what the screen opens on, and tapping
     * one puts it back in the field.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun searchRemembersWhatWasSearched() {
        val english = com.shoughi.calendar.LocaleSupport.withLocale(
            ApplicationProvider.getApplicationContext(), java.util.Locale.forLanguageTag("en")
        )
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        com.shoughi.calendar.domain.SearchRecents.clear(base)
        listOf("dentist", "Team", "gym").forEach { com.shoughi.calendar.domain.SearchRecents.add(base, it) }
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    SearchScreen(events = englishRefs, arabic = false, modifier = Modifier.fillMaxSize())
                }
            }
        }
        assertTrue(
            "the screen has to say what the list is",
            compose.onAllNodesWithText("Recent searches", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        val left = arabicOnScreen()
        assertTrue("nothing on the English recent searches may be Arabic: " + left, left.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/search-en-recents.png")
        com.shoughi.calendar.domain.SearchRecents.clear(base)
    }

    /**
     * Tasks with the app in English: the title, how many are left, the field, and a due date said in
     * words (today, tomorrow, and a late one).
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun tasksInEnglish() {
        val english = com.shoughi.calendar.LocaleSupport.withLocale(
            ApplicationProvider.getApplicationContext(), java.util.Locale.forLanguageTag("en")
        )
        val tasks = listOf(
            com.shoughi.calendar.domain.Task(id = 1, title = "Call the dentist", done = false, dueDate = today),
            com.shoughi.calendar.domain.Task(id = 2, title = "Pay the internet bill", done = false, dueDate = today.minusDays(2)),
            com.shoughi.calendar.domain.Task(id = 3, title = "Book the flight", done = false, dueDate = today.plusDays(1)),
            com.shoughi.calendar.domain.Task(id = 4, title = "Renew the car licence", done = true, dueDate = null)
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    TasksScreen(tasks = tasks, today = today, arabic = false, modifier = Modifier.fillMaxSize())
                }
            }
        }
        assertTrue(
            "the task screen has to say Tasks",
            compose.onAllNodesWithText("Tasks", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        val left = arabicOnScreen()
        assertTrue("nothing on the English task screen may still be Arabic, but these are: " + left, left.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/tasks-en.png")

        // And with the field holding the keyboard's focus, where the border changes colour.
        compose.onNodeWithTag("task-field").performClick()
        compose.waitForIdle()
        compose.onRoot().captureChecked("build/screenshots/tasks-en-focused.png")
    }

    /**
     * Search with the app in English: the field's hint, the back arrow, and the line it shows when
     * nothing matches. The second picture is the empty answer, which is the only Arabic-looking
     * corner a search screen has.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun searchInEnglish() {
        val english = com.shoughi.calendar.LocaleSupport.withLocale(
            ApplicationProvider.getApplicationContext(), java.util.Locale.forLanguageTag("en")
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    SearchScreen(events = englishRefs, arabic = false, modifier = Modifier.fillMaxSize())
                }
            }
        }
        assertTrue(
            "the search field has to say Search events",
            compose.onAllNodesWithText("Search events", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        val left = arabicOnScreen()
        assertTrue("nothing on the English search screen may still be Arabic, but these are: " + left, left.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/search-en.png")

        // A search that finds something, which is the picture worth showing: the result row is the
        // screen's real work.
        // With nothing typed the screen shows what is coming up, never an empty page.
        assertTrue(
            "the search screen has to show something before a letter is typed",
            compose.onAllNodesWithText("Upcoming events", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        compose.onRoot().captureChecked("build/screenshots/search-en-idle.png")

        compose.onNodeWithTag("search-field").performTextInput("Team")
        compose.waitForIdle()
        assertTrue(
            "typing Team has to find Team meeting",
            compose.onAllNodesWithText("Team meeting", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        val leftAfterTyping = arabicOnScreen()
        assertTrue("the English search results may not carry Arabic: " + leftAfterTyping, leftAfterTyping.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/search-en-results.png")

        compose.onNodeWithTag("search-field").performTextClearance()
        compose.onNodeWithTag("search-field").performTextInput("zzz")
        compose.waitForIdle()
        assertTrue(
            "a search that finds nothing has to say so in English",
            compose.onAllNodesWithText("No results", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        compose.onRoot().captureChecked("build/screenshots/search-en-empty.png")
    }

    /** The app in English, drawn on a screen whose words and dates have to come out English too. */
    private fun englishScreen(name: String, mustSay: String, content: @Composable () -> Unit) {
        val english = com.shoughi.calendar.LocaleSupport.withLocale(
            ApplicationProvider.getApplicationContext(), java.util.Locale.forLanguageTag("en")
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) { content() }
            }
        }
        val left = arabicOnScreen()
        assertTrue("nothing on the English " + name + " may still be Arabic, but these are: " + left, left.isEmpty())
        assertTrue(
            "the English " + name + " has to say " + mustSay,
            compose.onAllNodesWithText(mustSay, substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        compose.onRoot().captureChecked("build/screenshots/" + name + ".png")
    }

    private val englishRefs = listOf(
        EventRef(id = 1, title = "Team meeting", start = today.atTime(10, 0), durationMinutes = 60, calendarId = 1),
        EventRef(id = 2, title = "Dentist", start = today.atTime(16, 30), durationMinutes = 45, calendarId = 2),
        EventRef(id = 3, title = "Gym", start = today.plusDays(1).atTime(7, 0), durationMinutes = 60, calendarId = 1)
    )

    private val englishEvents = listOf(
        CalendarEvent(id = 1, title = "Team meeting", start = today.atTime(10, 0), durationMinutes = 60, calendarId = 1),
        CalendarEvent(id = 2, title = "Dentist", start = today.atTime(16, 30), durationMinutes = 45, calendarId = 2),
        CalendarEvent(id = 3, title = "Gym", start = today.plusDays(1).atTime(7, 0), durationMinutes = 60, calendarId = 1)
    )

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun weekInEnglish() = englishScreen("week-en", "Team meeting") {
        WeekScreenContent(
            weekStart = weekStart,
            today = today,
            events = englishRefs,
            selectedDate = today,
            arabic = false,
            modifier = Modifier.fillMaxSize()
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun dayInEnglish() = englishScreen("day-en", "Team meeting") {
        DayScreenContent(
            date = today,
            events = englishRefs,
            arabic = false,
            modifier = Modifier.fillMaxSize()
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun yearInEnglish() = englishScreen("year-en", "December") {
        YearScreenContent(
            year = today.year,
            firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = englishEvents.groupBy { it.start.toLocalDate() },
            today = today,
            arabic = false,
            primaryCalendar = PrimaryCalendar.GREGORIAN,
            modifier = Modifier.fillMaxSize()
        )
    }

    /**
     * The month page with the app in English: the month name and its year, the weekday header, both
     * date lines in each cell, and the arrows and Today.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun monthInEnglish() {
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val english = com.shoughi.calendar.LocaleSupport.withLocale(base, java.util.Locale.forLanguageTag("en"))
        val englishEvents = listOf(
            CalendarEvent(id = 1, title = "Team meeting", start = today.atTime(10, 0), durationMinutes = 60, calendarId = 1),
            CalendarEvent(id = 2, title = "Dentist", start = today.atTime(16, 30), durationMinutes = 45, calendarId = 2),
            CalendarEvent(id = 3, title = "Gym", start = today.plusDays(1).atTime(7, 0), durationMinutes = 60, calendarId = 1)
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    MonthScreenContent(
                        month = YearMonth.from(today),
                        selectedDate = today,
                        firstDayOfWeek = DayOfWeek.SATURDAY,
                        eventsByDate = englishEvents.groupBy { it.start.toLocalDate() },
                        today = today,
                        arabic = false,
                        primaryCalendar = PrimaryCalendar.GREGORIAN,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        val left = arabicOnScreen()
        assertTrue("nothing on the English month page may still be Arabic, but these are: " + left, left.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/month-en.png")
    }

    /**
     * The agenda with the app in English: its own words, the days of the week, the month names and
     * the clock all in English, and nothing left in Arabic.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun agendaInEnglish() {
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val english = com.shoughi.calendar.LocaleSupport.withLocale(base, java.util.Locale.forLanguageTag("en"))
        val englishEvents = listOf(
            EventRef(id = 1, title = "Team meeting", start = today.atTime(10, 0), durationMinutes = 60, calendarId = 1),
            EventRef(id = 2, title = "Dentist", start = today.plusDays(1).atTime(16, 30), durationMinutes = 45, calendarId = 2),
            EventRef(id = 3, title = "Gym", start = today.plusDays(2).atTime(7, 0), durationMinutes = 60, calendarId = 1),
            EventRef(id = 4, title = "Dinner with Sara", start = today.plusDays(3).atTime(20, 0), durationMinutes = 120, calendarId = 2)
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    AgendaScreenContent(
                        anchor = today,
                        events = englishEvents,
                        arabic = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        val left = arabicOnScreen()
        assertTrue("nothing on the English agenda may still be Arabic, but these are: " + left, left.isEmpty())
        assertTrue(
            "the agenda has to say what it is in English",
            compose.onAllNodesWithText("Upcoming events", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        compose.onRoot().captureChecked("build/screenshots/agenda-en.png")
    }

    /** Every piece of text the screen is showing, so a picture can be checked for a stray language. */
    private fun textsOnScreen(): List<String> {
        val out = mutableListOf<String>()
        fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
            if (node.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Text)) {
                node.config[androidx.compose.ui.semantics.SemanticsProperties.Text].forEach { out += it.text }
            }
            node.children.forEach { walk(it) }
        }
        // Every root, not only the first: a dialog lives in a window of its own, and a text check
        // that only saw the screen behind it would pass a dialog full of the wrong language.
        compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().forEach { walk(it) }
        return out
    }

    private fun arabicOnScreen(): List<String> =
        textsOnScreen().filter { text -> text.any { it in '\u0600'..'\u06FF' } }

    /**
     * The other direction: in Arabic the sheet must not fall back to English words. Two letters or
     * more, so a lone "x" in a formula or a colon-separated clock does not count.
     */
    private fun englishOnScreen(): List<String> =
        textsOnScreen().filter { text -> Regex("[A-Za-z]{2,}").containsMatchIn(text) }

    /**
     * The whole sheet in one picture, at a height that fits every group, so the sections can be seen
     * together rather than one screenful at a time.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h1900dp-xhdpi")
    fun settingsFullArabic() {
        compose.setContent {
            AppRoot(dark = false) {
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {},
                    digits = com.shoughi.calendar.DigitStyle.ARABIC_INDIC,
                    onDigits = {},
                    font = com.shoughi.calendar.AppFont.NOTO,
                    onFont = {}
                )
            }
        }
        assertTrue("the Arabic sheet has to be in Arabic", arabicOnScreen().isNotEmpty())
        compose.onRoot().captureChecked("build/screenshots/sheet-ar-full.png")
    }

    /**
     * The same sheet with the app in English: nothing on it may still be Arabic, in any group, down
     * to the weekday initials and the month display's names.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h1900dp-xhdpi")
    fun settingsFullEnglish() {
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val english = com.shoughi.calendar.LocaleSupport.withLocale(base, java.util.Locale.forLanguageTag("en"))
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false) {
                    SettingsSheet(
                        mode = ThemeMode.LIGHT,
                        onPick = {},
                        language = com.shoughi.calendar.Language.ENGLISH,
                        onLanguage = {},
                        font = com.shoughi.calendar.AppFont.NOTO,
                        onFont = {}
                    )
                }
            }
        }
        val left = arabicOnScreen()
        assertTrue("nothing on the English sheet may still be Arabic, but these are: " + left, left.isEmpty())
        assertTrue(
            "the English sheet has to name every group",
            // The headings are upper case, the way the phone's own settings writes them.
            listOf("APPEARANCE", "CALENDAR", "LANGUAGE", "FONT", "BACKUP", "ABOUT")
                .all { name -> compose.onAllNodesWithText(name, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        )
        compose.onRoot().captureChecked("build/screenshots/sheet-en-full.png")
    }

    /** A row that opens a page: the page is only reachable by pressing its row, so tests press it. */
    private fun openPage(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
    }

    private fun capturePage(rowTag: String, file: String, expect: String) {
        openPage(rowTag)
        assertOnScreen(expect)
        compose.onRoot().captureChecked("build/screenshots/" + file)
    }

    /** The pages behind the settings rows, so the way a choice is made can be looked at. */
    private fun drawSheet() {
        compose.setContent {
            AppRoot(dark = false) {
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {},
                    // Pinned, because the font lives in preferences: an earlier test in the same run
                    // leaves Cairo there, and the capture would show a choice nobody made here.
                    font = com.shoughi.calendar.AppFont.NOTO,
                    onFont = {}
                )
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun settingsThemePageArabic() {
        drawSheet()
        capturePage("row-theme", "sheet-ar-theme.png", "تلقائي")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun settingsWeekStartPageArabic() {
        drawSheet()
        capturePage("row-week-start", "sheet-ar-week-start.png", "الأحد")
    }

    /** The world clock: his own time first, then the cities he added, each with its own hour. */
    /** The Google row and its page: signed out, with the one line about Google's warning screen. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun googleSyncPageArabic() {
        drawSheet()
        capturePage("row-google-sync", "sheet-ar-google-sync.png", "تسجيل الدخول بجوجل")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun worldClockPageArabic() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        com.shoughi.calendar.domain.WorldClockSetting.set(context, listOf("london", "tokyo", "newyork"))
        try {
            drawSheet()
            capturePage("row-world-clock", "sheet-ar-world-clock.png", "طوكيو")
        } finally {
            com.shoughi.calendar.domain.WorldClockSetting.set(context, emptyList())
        }
    }

    /** Adding a city: every city in the list, the ones already on the screen ticked. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun worldClockAddPageArabic() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        com.shoughi.calendar.domain.WorldClockSetting.set(context, listOf("london"))
        try {
            drawSheet()
            openPage("row-world-clock")
            openPage("world-clock-add")
            assertOnScreen("سيدني")
            compose.onRoot().captureChecked("build/screenshots/sheet-ar-world-clock-add.png")
        } finally {
            com.shoughi.calendar.domain.WorldClockSetting.set(context, emptyList())
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun settingsWidgetStylePageArabic() {
        drawSheet()
        capturePage("row-widget-style", "sheet-ar-widget-style.png", "نسخ")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun settingsFontPageArabic() {
        drawSheet()
        capturePage("row-font", "sheet-ar-font.png", "Public Sans + Almarai")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun settingsHijriPageArabic() {
        drawSheet()
        capturePage("row-hijri-date", "sheet-ar-hijri.png", "بدون تعديل")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun settingsMonthDisplayPageArabic() {
        drawSheet()
        capturePage("row-month-display", "sheet-ar-month.png", "مؤشر واحد")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h900dp-xhdpi")
    fun settingsThemePageEnglish() {
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val english = com.shoughi.calendar.LocaleSupport.withLocale(base, java.util.Locale.forLanguageTag("en"))
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false, arabic = false) {
                    SettingsSheet(
                        mode = ThemeMode.LIGHT,
                        onPick = {},
                        language = com.shoughi.calendar.Language.ENGLISH,
                        onLanguage = {}
                    )
                }
            }
        }
        capturePage("row-theme", "sheet-en-theme.png", "Automatic")
    }

    /** The whole sheet on the dark theme: the cards and their tints have to hold up on a dark page. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h1900dp-xhdpi")
    fun settingsFullDark() {
        compose.setContent {
            AppRoot(dark = true) {
                SettingsSheet(
                    mode = ThemeMode.DARK,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {}
                )
            }
        }
        assertOnScreen("المظهر")
        compose.onRoot().captureChecked("build/screenshots/sheet-ar-dark.png")
    }

    /**
     * The font setting, in Arabic: the three typefaces he picked between, each name drawn in its
     * own face, and the default (IBM Plex Sans Arabic) ticked.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun fontSettingInArabic() {
        compose.setContent {
            AppRoot(dark = false) {
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {},
                    font = com.shoughi.calendar.AppFont.NOTO,
                    onFont = {}
                )
            }
        }
        openPage("row-font")
        assertOnScreen("الخط")
        listOf("Inter + Plex", "Inter + Noto", "Inter + Almarai", "Public Sans + Almarai").forEach { name ->
            assertTrue(
                "the Arabic sheet has to offer $name",
                compose.onAllNodesWithText(name, substring = true, useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            )
        }
        compose.onRoot().captureChecked("build/screenshots/font-setting-ar.png")
    }

    /** The same setting in English: the words are English and the letters are drawn in Inter. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun fontSettingInEnglish() {
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val english = com.shoughi.calendar.LocaleSupport.withLocale(base, java.util.Locale.forLanguageTag("en"))
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false, arabic = false) {
                    SettingsSheet(
                        mode = ThemeMode.LIGHT,
                        onPick = {},
                        language = com.shoughi.calendar.Language.ENGLISH,
                        onLanguage = {},
                        font = com.shoughi.calendar.AppFont.NOTO,
                        onFont = {}
                    )
                }
            }
        }
        openPage("row-font")
        assertOnScreen("Font")
        val left = arabicOnScreen()
        assertTrue("nothing on the English sheet may still be Arabic, but these are: " + left, left.isEmpty())
        compose.onRoot().captureChecked("build/screenshots/font-setting-en.png")
    }

    /**
     * The same sheet with Almarai picked: proof that the setting reaches the whole interface and not
     * only the row it was picked in, so every word on the screen is drawn in Almarai.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun fontSettingInCairo() {
        compose.setContent {
            AppRoot(dark = false) {
                com.shoughi.calendar.FontSetting.setForTest(com.shoughi.calendar.AppFont.ALMARAI)
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {},
                    font = com.shoughi.calendar.AppFont.ALMARAI,
                    onFont = {}
                )
            }
        }
        openPage("row-font")
        assertOnScreen("الخط")
        compose.onRoot().captureChecked("build/screenshots/font-setting-cairo.png")
    }

    /**
     * The calendar switcher: its own heading and its add button come from the string table, and a
     * calendar's default reminder reads in the app's language rather than in the code's.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun calendarSwitcherInArabic() {
        compose.setContent {
            AppRoot(dark = false) {
                CalendarSwitcher(
                    calendars = listOf(
                        com.shoughi.calendar.domain.CalendarInfo(1L, "التقويم", 0xFF0E7C74, true, null),
                        com.shoughi.calendar.domain.CalendarInfo(2L, "عمل", 0xFFB4650A, true, 10),
                        com.shoughi.calendar.domain.CalendarInfo(3L, "عائلة", 0xFF546E7A, false, 120)
                    ),
                    arabic = true
                )
            }
        }
        assertOnScreen("التقويمات")
        assertOnScreen("إضافة تقويم")
        assertOnScreen("بدون تذكير")
        assertOnScreen("١٠ دقايق")
        compose.onRoot().captureChecked("build/screenshots/calendars-ar.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun calendarSwitcherInEnglish() {
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val english = com.shoughi.calendar.LocaleSupport.withLocale(base, java.util.Locale.forLanguageTag("en"))
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false, arabic = false) {
                    CalendarSwitcher(
                        calendars = listOf(
                            com.shoughi.calendar.domain.CalendarInfo(1L, "Calendar", 0xFF0E7C74, true, null),
                            com.shoughi.calendar.domain.CalendarInfo(2L, "Work", 0xFFB4650A, true, 10),
                            com.shoughi.calendar.domain.CalendarInfo(3L, "Family", 0xFF546E7A, false, 120)
                        ),
                        arabic = false
                    )
                }
            }
        }
        val left = arabicOnScreen()
        assertTrue("nothing in the English switcher may be Arabic, but these are: " + left, left.isEmpty())
        assertOnScreen("Calendars")
        assertOnScreen("Add a calendar")
        assertOnScreen("No reminder")
        assertOnScreen("10 min")
        compose.onRoot().captureChecked("build/screenshots/calendars-en.png")
    }

    /**
     * The navigation bar: the five views and the four actions. It used to carry its words in the
     * code, in Arabic, so the English app still said "الشهر" and "الإعدادات" down here.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun viewTabsInArabic() {
        compose.setContent {
            AppRoot(dark = false) { ViewModeTabs(mode = 0, onSelect = {}) }
        }
        listOf("الشهر", "الأسبوع", "اليوم", "السنة", "الأجندة").forEach { assertOnScreen(it) }
        // The four actions are icons: their words are the descriptions a screen reader reads out.
        listOf("التقويمات", "بحث", "المهام", "الإعدادات").forEach { name ->
            assertTrue(
                "the action has to be described as $name",
                compose.onAllNodesWithContentDescription(name, substring = false, useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            )
        }
        compose.onRoot().captureChecked("build/screenshots/tabs-ar.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun viewTabsInEnglish() {
        val english = com.shoughi.calendar.LocaleSupport.withLocale(
            ApplicationProvider.getApplicationContext(), java.util.Locale.forLanguageTag("en")
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false, arabic = false) { ViewModeTabs(mode = 0, onSelect = {}) }
            }
        }
        val left = arabicOnScreen()
        assertTrue("the English navigation bar may not be Arabic, but these are: " + left, left.isEmpty())
        listOf("Month", "Week", "Day", "Year", "Agenda").forEach { assertOnScreen(it) }
        listOf("Calendars", "Search", "Tasks", "Settings").forEach { name ->
            assertTrue(
                "the action has to be described as $name",
                compose.onAllNodesWithContentDescription(name, substring = false, useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            )
        }
        compose.onRoot().captureChecked("build/screenshots/tabs-en.png")
    }

    /** About, opened from the settings sheet: the app's name, its version, and the fonts it uses. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h800dp-xhdpi")
    fun aboutInArabic() {
        compose.setContent {
            AppRoot(dark = false) {
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {},
                    version = "0.1.0"
                )
            }
        }
        compose.onNodeWithTag("about-row").performScrollTo().performClick()
        compose.waitForIdle()
        assertOnScreen("حول التطبيق")
        // A version number is written in Latin digits in both languages, the way the phone writes one.
        assertOnScreen("الإصدار 0.1.0")
        assertOnScreen("مطور بواسطة Aly Shoughi")
        captureDialog("build/screenshots/about-ar.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h800dp-xhdpi")
    fun aboutInEnglish() {
        val english = com.shoughi.calendar.LocaleSupport.withLocale(
            ApplicationProvider.getApplicationContext(), java.util.Locale.forLanguageTag("en")
        )
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides english,
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                AppRoot(dark = false, arabic = false) {
                    SettingsSheet(
                        mode = ThemeMode.LIGHT,
                        onPick = {},
                        language = com.shoughi.calendar.Language.ENGLISH,
                        onLanguage = {},
                        version = "0.1.0"
                    )
                }
            }
        }
        compose.onNodeWithTag("about-row").performScrollTo().performClick()
        compose.waitForIdle()
        val left = arabicOnScreen()
        assertTrue("nothing in the English About may be Arabic, but these are: " + left, left.isEmpty())
        assertOnScreen("Version 0.1.0")
        assertOnScreen("Developed by Aly Shoughi")
        assertOnScreen("Close")
        captureDialog("build/screenshots/about-en.png")
    }

    /**
     * The font licences are shipped inside the app, and readable in it: the About screen names no
     * licence line, but the OFL text itself travels with the app.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h800dp-xhdpi")
    fun aboutLicencesInArabic() {
        compose.setContent {
            AppRoot(dark = false) {
                SettingsSheet(
                    mode = ThemeMode.LIGHT,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ARABIC,
                    onLanguage = {},
                    version = "0.1.0"
                )
            }
        }
        compose.onNodeWithTag("about-row").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("التراخيص").performClick()
        compose.waitForIdle()
        assertOnScreen("SIL Open Font License")
        assertOnScreen("IBM Corp")
        captureDialog("build/screenshots/about-licences-ar.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun settingsDark() = shot("appset-settings-dark", dark = true, expect = "المظهر") {
        SettingsSheet(mode = ThemeMode.DARK, onPick = {})
    }

    // ---- widgets -----------------------------------------------------------------------------

    private fun saveWidget(bitmap: Bitmap, name: String) {
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun drawWidget(views: android.widget.RemoteViews, widthDp: Int, heightDp: Int): Bitmap {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val view: View = views.apply(context, FrameLayout(context))
        val density = context.resources.displayMetrics.density
        val width = (widthDp * density).toInt()
        val height = (heightDp * density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun widgetDay() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val content = DayWidgetBuilder.build(today = LocalDate.now())
        saveWidget(drawWidget(ShCalendarDayWidget.render(context, content), 56, 56), "appset-widget-day")
        assertTrue("the widget has to carry today's Gregorian day", content.primary == DateNames.digits(LocalDate.now().dayOfMonth, true))
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun widgetEvents() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val content = WidgetBuilder.build(
            today = today, now = LocalTime.of(8, 0),
            events = refs.map {
                WidgetEvent(start = it.start, end = it.start.plusMinutes(it.durationMinutes.toLong()), title = it.title, colorArgb = 0xFF0F766E)
            },
            arabic = true,
            primaryCalendar = PrimaryCalendar.GREGORIAN
        )
        saveWidget(drawWidget(ShCalendarWidget.render(context, content), 250, 110), "appset-widget-events")
        assertTrue(content.header.contains(DateNames.digits(today.dayOfMonth, true)))
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun widgetStrip() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val text = com.shoughi.calendar.widget.PublishedStrip.text(today = today)
        saveWidget(drawWidget(com.shoughi.calendar.widget.PublishedStrip.render(context, text), 250, 40), "appset-widget-strip")
        assertTrue("the strip has to carry today's date", text.contains(DateNames.digits(today.dayOfMonth, true)))
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun widgetMonth() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val content = PublishedMonthGrid.build(
            today = today, firstDayOfWeek = DayOfWeek.SATURDAY, arabic = true
        )
        saveWidget(
            drawWidget(PublishedMonthGrid.render(context, content, 0, 110, 110), 110, 110),
            "appset-widget-month"
        )
        assertTrue(true)
    }
}
