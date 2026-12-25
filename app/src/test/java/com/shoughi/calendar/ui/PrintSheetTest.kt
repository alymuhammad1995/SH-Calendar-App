package com.shoughi.calendar.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.EventRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * The printed page: what it says, and that it is actually drawn.
 *
 * The model is checked line by line, because a page that silently drops an event is worse than a
 * page that does not print at all. The drawing is checked by drawing it: a blank page is the other
 * way this fails without anyone noticing until the paper is in his hand.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PrintSheetTest {

    private val today = LocalDate.of(2026, 12, 25)

    private val events = mapOf(
        today to listOf(
            CalendarEvent(1, "مراجعة التصميم", LocalDateTime.of(2026, 12, 25, 9, 0), 60),
            CalendarEvent(2, "قهوة", LocalDateTime.of(2026, 12, 25, 14, 30), 30)
        ),
        LocalDate.of(2026, 12, 28) to listOf(
            CalendarEvent(3, "عطلة", LocalDateTime.of(2026, 12, 28, 0, 0), 0, allDay = true)
        )
    )

    @Test
    fun theMonthSheetNamesTheMonthInBothCalendars() {
        val sheet = PrintSheet.monthPage(
            month = YearMonth.of(2026, 12),
            firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events,
            arabic = true,
            hijriAdjustment = 0
        )
        assertEquals("ديسمبر ٢٠٢٦", sheet.title)
        assertTrue("the second calendar has to be on the page: " + sheet.subtitle, sheet.subtitle.contains("رجب"))
        assertEquals(7, sheet.weekdays.size)
        assertTrue("December 2026 needs five or six rows", sheet.weeks.size in 5..6)
    }

    @Test
    fun everyEventOnADayIsOnTheSheet() {
        val sheet = PrintSheet.monthPage(
            month = YearMonth.of(2026, 12),
            firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events,
            arabic = true,
            hijriAdjustment = 0
        )
        val cell = sheet.weeks.flatten().first { it.date == today }
        assertEquals(2, cell.events.size)
        assertTrue(cell.events[0].contains("مراجعة التصميم"))
        assertTrue("a timed event carries its hour", cell.events[0].contains("٩:٠٠"))
    }

    @Test
    fun anAllDayEventHasNoHourInFrontOfIt() {
        val sheet = PrintSheet.monthPage(
            month = YearMonth.of(2026, 12),
            firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events,
            arabic = true,
            hijriAdjustment = 0
        )
        val cell = sheet.weeks.flatten().first { it.date == LocalDate.of(2026, 12, 28) }
        assertEquals(listOf("عطلة"), cell.events)
    }

    @Test
    fun theAgendaSheetGroupsByDayAndSkipsWhatIsOutside() {
        val sheet = PrintSheet.agendaPage(
            events = listOf(
                EventRef(1, "مراجعة", LocalDateTime.of(2026, 12, 25, 9, 0), 60),
                EventRef(2, "قديم", LocalDateTime.of(2026, 12, 20, 9, 0), 60),
                EventRef(3, "بعيد", LocalDateTime.of(2027, 3, 1, 9, 0), 60)
            ),
            from = today,
            to = today.plusDays(30),
            arabic = true,
            hijriAdjustment = 0
        )
        assertEquals(2, sheet.lines.size)
        assertTrue(sheet.lines[0].heading)
        assertTrue(sheet.lines[0].text.contains("الجمعة"))
        assertTrue(sheet.lines[1].text.contains("مراجعة"))
    }

    @Test
    fun theMonthIsActuallyDrawnOnThePage() {
        val sheet = PrintSheet.monthPage(
            month = YearMonth.of(2026, 12),
            firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events,
            arabic = true,
            hijriAdjustment = 0
        )
        val bitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        CalendarPrint.drawMonth(canvas, sheet, arabic = true)
        val ink = countInk(bitmap)
        assertTrue("the month page is blank: $ink inked pixels", ink > 2000)
    }

    @Test
    fun theAgendaIsActuallyDrawnOnThePage() {
        val sheet = PrintSheet.agendaPage(
            events = listOf(EventRef(1, "مراجعة", LocalDateTime.of(2026, 12, 25, 9, 0), 60)),
            from = today,
            to = today.plusDays(30),
            arabic = true,
            hijriAdjustment = 0
        )
        val bitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        CalendarPrint.drawAgenda(canvas, sheet, arabic = true, page = 0)
        val withTheEvent = countInk(bitmap)

        // The same page with nothing in it: the event has to be the difference, or the ink being
        // counted is the heading and the footer rather than what he asked to print.
        val empty = PrintSheet.agendaPage(
            events = emptyList(),
            from = today,
            to = today.plusDays(30),
            arabic = true,
            hijriAdjustment = 0
        )
        val bare = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
        val bareCanvas = Canvas(bare)
        bareCanvas.drawColor(Color.WHITE)
        CalendarPrint.drawAgenda(bareCanvas, empty, arabic = true, page = 0)
        val withoutTheEvent = countInk(bare)
        assertTrue(
            "the agenda page drew nothing for the event: $withTheEvent against $withoutTheEvent",
            withTheEvent > withoutTheEvent + 100
        )
    }

    private fun countInk(bitmap: Bitmap): Int {
        var count = 0
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                if (bitmap.getPixel(x, y) != Color.WHITE) count++
                x += 2
            }
            y += 2
        }
        return count
    }

    /** The page itself, kept where it can be looked at: paper is judged with eyes. */
    @Test
    fun captureTheMonthPage() {
        val sheet = PrintSheet.monthPage(
            month = YearMonth.of(2026, 12),
            firstDayOfWeek = DayOfWeek.SATURDAY,
            eventsByDate = events,
            arabic = true,
            hijriAdjustment = 0
        )
        val bitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        CalendarPrint.drawMonth(canvas, sheet, arabic = true)
        val file = java.io.File("build/screenshots/print-month.png")
        file.parentFile?.mkdirs()
        java.io.FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertTrue(file.length() > 0)
    }
}
