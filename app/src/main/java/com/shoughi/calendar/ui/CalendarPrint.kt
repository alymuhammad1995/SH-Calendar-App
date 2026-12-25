package com.shoughi.calendar.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.FileOutputStream

/**
 * Printing, and the PDF the print framework makes out of it.
 *
 * Android's own print screen is the whole surface: the page goes to a printer, to a PDF file, or to
 * anywhere the phone can send a document, and the app needs no permission for any of it. What is
 * drawn here is deliberately plain — a grid or a list in the app's colours — because paper has no
 * scrolling and a page that cannot be read at arm's length is a wasted page.
 */
internal object CalendarPrint {

    private const val MARGIN = 36f

    /** A4 in points, which is what the drawing code works in whatever the print resolution is. */
    private const val A4_WIDTH = 595f
    private const val A4_HEIGHT = 842f

    /** Opens the phone's print screen for a month. */
    fun printMonth(
        context: Context,
        month: java.time.YearMonth,
        firstDayOfWeek: java.time.DayOfWeek,
        eventsByDate: Map<java.time.LocalDate, List<com.shoughi.calendar.data.CalendarEvent>>,
        arabic: Boolean,
        hijriAdjustment: Int,
        primaryCalendar: PrimaryCalendar,
        jobName: String
    ) {
        val sheet = PrintSheet.monthPage(
            month = month,
            firstDayOfWeek = firstDayOfWeek,
            eventsByDate = eventsByDate,
            arabic = arabic,
            hijriAdjustment = hijriAdjustment,
            primaryCalendar = primaryCalendar
        )
        open(context, jobName) { canvas, page, widthPoints, heightPoints ->
            drawMonth(canvas, sheet, arabic, widthPoints, heightPoints)
        }
    }

    /** Opens the phone's print screen for the agenda between two dates. */
    fun printAgenda(
        context: Context,
        events: List<com.shoughi.calendar.domain.EventRef>,
        from: java.time.LocalDate,
        to: java.time.LocalDate,
        arabic: Boolean,
        hijriAdjustment: Int,
        primaryCalendar: PrimaryCalendar,
        jobName: String
    ) {
        val sheet = PrintSheet.agendaPage(
            events = events,
            from = from,
            to = to,
            arabic = arabic,
            hijriAdjustment = hijriAdjustment,
            primaryCalendar = primaryCalendar
        )
        open(context, jobName) { canvas, page, widthPoints, heightPoints ->
            drawAgenda(canvas, sheet, arabic, page, widthPoints, heightPoints)
        }
    }

    private fun open(context: Context, jobName: String, draw: (Canvas, Int, Float, Float) -> Unit) {
        val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = SheetAdapter(jobName, draw)
        runCatching { manager.print(jobName, adapter, PrintAttributes.Builder().build()) }
    }

    /** One page, drawn in the app's own colours: ink on paper, with the accent for headings. */
    private class SheetAdapter(
        private val jobName: String,
        private val draw: (Canvas, Int, Float, Float) -> Unit
    ) : PrintDocumentAdapter() {

        private var attributes: PrintAttributes? = null

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            attributes = newAttributes
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val canvas = android.graphics.pdf.PdfDocument()
            val size = attributes?.mediaSize ?: PrintAttributes.MediaSize.ISO_A4
            val resolution = attributes?.resolution ?: PrintAttributes.Resolution("pdf", "pdf", 300, 300)
            val widthPoints = size.widthMils / 1000f
            val heightPoints = size.heightMils / 1000f
            val scale = resolution.horizontalDpi / 72f
            try {
                val page = canvas.startPage(
                    android.graphics.pdf.PdfDocument.PageInfo.Builder(
                        (widthPoints * scale).toInt(),
                        (heightPoints * scale).toInt(),
                        1
                    ).create()
                )
                page.canvas.scale(scale, scale)
                draw(page.canvas, 0, widthPoints, heightPoints)
                canvas.finishPage(page)
                FileOutputStream(destination.fileDescriptor).use { out ->
                    canvas.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (error: Throwable) {
                callback.onWriteFailed(error.message ?: "print failed")
            } finally {
                canvas.close()
            }
        }
    }

    /** The month: its name, both calendars, and a grid of days with what falls on each. */
    internal fun drawMonth(
        canvas: Canvas,
        sheet: PrintSheet.MonthPage,
        arabic: Boolean,
        pageWidth: Float = A4_WIDTH,
        pageHeight: Float = A4_HEIGHT
    ) {
        val width = pageWidth
        val height = pageHeight
        var y = MARGIN + 18f
        val title = paint(size = 20f, bold = true, color = INK)
        val subtitle = paint(size = 11f, color = MUTED)
        // Small, because a cell holds a whole day: an event name at nine points would be cut to
        // four letters, and a name cut to four letters is not the name.
        val ink = paint(size = 7.5f, color = INK)
        val muted = paint(size = 9f, color = MUTED)

        canvas.drawText(sheet.title, MARGIN, y, title)
        y += 16f
        canvas.drawText(sheet.subtitle, MARGIN, y, subtitle)
        y += 18f

        val gridTop = y
        val cellWidth = (width - MARGIN * 2) / 7f
        val rows = sheet.weeks.size
        val available = height - gridTop - MARGIN - 16f
        val cellHeight = available / rows.coerceAtLeast(1)

        // The letters over their own columns, the same order the grid is built in.
        sheet.weekdays.forEachIndexed { index, letter ->
            val x = if (arabic) width - MARGIN - cellWidth * (index + 0.5f) else MARGIN + cellWidth * (index + 0.5f)
            canvas.drawText(letter, x - ink.measureText(letter) / 2f, gridTop - 6f, muted)
        }

        val line = Paint().apply { color = RULE; strokeWidth = 0.6f }
        sheet.weeks.forEachIndexed { rowIndex, week ->
            week.forEachIndexed { columnIndex, day ->
                val left = if (arabic) {
                    width - MARGIN - cellWidth * (columnIndex + 1)
                } else {
                    MARGIN + cellWidth * columnIndex
                }
                val top = gridTop + cellHeight * rowIndex
                canvas.drawRect(left, top, left + cellWidth, top + cellHeight, line.apply { style = Paint.Style.STROKE })
                val number = paint(
                    size = 11f,
                    bold = day.inMonth,
                    color = if (day.inMonth) INK else MUTED
                )
                val numbers = if (arabic) day.gregorian + "  " + day.hijri else day.gregorian + "  " + day.hijri
                val textX = if (arabic) left + cellWidth - 4f - number.measureText(numbers) else left + 4f
                canvas.drawText(numbers, textX, top + 13f, number)
                var eventY = top + 25f
                day.events.take(4).forEach { event ->
                    val clipped = clip(event, ink, cellWidth - 8f)
                    val ex = if (arabic) left + cellWidth - 4f - ink.measureText(clipped) else left + 4f
                    canvas.drawText(clipped, ex, eventY, ink)
                    eventY += 11f
                }
            }
        }

        canvas.drawText("SH-Calendar", MARGIN, height - MARGIN, muted)
    }

    /** The agenda: day headings, and under each the events of that day. */
    internal fun drawAgenda(
        canvas: Canvas,
        sheet: PrintSheet.AgendaPage,
        arabic: Boolean,
        page: Int,
        pageWidth: Float = A4_WIDTH,
        pageHeight: Float = A4_HEIGHT
    ) {
        val width = pageWidth
        val height = pageHeight
        var y = MARGIN + 18f
        val title = paint(size = 20f, bold = true, color = INK)
        val subtitle = paint(size = 11f, color = MUTED)
        val heading = paint(size = 11f, bold = true, color = ACCENT)
        val ink = paint(size = 10f, color = INK)
        val muted = paint(size = 9f, color = MUTED)

        canvas.drawText(sheet.title, MARGIN, y, title)
        y += 16f
        canvas.drawText(sheet.subtitle, MARGIN, y, subtitle)
        y += 22f

        sheet.lines.forEach { line ->
            if (y > height - MARGIN) return@forEach
            val text = clip(line.text, if (line.heading) heading else ink, width - MARGIN * 2)
            canvas.drawText(text, MARGIN, y, if (line.heading) heading else ink)
            if (line.detail != null) {
                val detail = clip(line.detail, muted, width - MARGIN * 2 - ink.measureText(text) - 10f)
                val x = MARGIN + (if (line.heading) heading else ink).measureText(text) + 8f
                canvas.drawText(detail, x, y, muted)
            }
            y += if (line.heading) 20f else 15f
        }
        canvas.drawText("SH-Calendar", MARGIN, height - MARGIN, muted)
    }

    private fun clip(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) end--
        return text.substring(0, end) + "…"
    }

    private fun paint(size: Float, bold: Boolean = false, color: Int): Paint = Paint().apply {
        textSize = size
        this.color = color
        isAntiAlias = true
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private val INK = Color.rgb(20, 26, 33)
    private val MUTED = Color.rgb(110, 118, 129)
    private val RULE = Color.rgb(214, 208, 198)
    private val ACCENT = Color.rgb(14, 124, 116)
}
