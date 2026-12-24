package com.shoughi.calendar.widget

import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** One line of the widget: when, what, and the colour of the calendar it belongs to. */
data class WidgetLine(
    val time: String,
    val title: String,
    val colorArgb: Long,
    val dayPrefix: String = ""
)

/**
 * What the widget says. A widget cannot be reasoned about without a device, so the decision of what
 * to show lives here, where it is tested: the date, the Hijri date under it, and the next few events
 * from now, with tomorrow's marked as tomorrow's.
 */
data class WidgetContent(
    val header: String,
    val hijri: String,
    val lines: List<WidgetLine>,
    val emptyText: String
)

object WidgetBuilder {

    const val MAX_LINES = 4

    fun build(
        today: LocalDate,
        now: LocalTime,
        events: List<WidgetEvent>,
        arabic: Boolean = true,
        /** The word for tomorrow in the app's language, resolved by the caller that has a context. */
        tomorrowWord: String = "غداً",
        /** The line an empty widget shows, resolved by the caller that has a context. */
        emptyWord: String = "لا مواعيد",
        hijriAdjustment: Int = 0,
        primaryCalendar: com.shoughi.calendar.ui.PrimaryCalendar = com.shoughi.calendar.ui.PrimaryCalendar.HIJRI
    ): WidgetContent {
        val tomorrow = today.plusDays(1)
        val upcoming = events
            .filter { it.start.toLocalDate() == today || it.start.toLocalDate() == tomorrow }
            .filter { event -> event.start.toLocalDate() != today || !event.end.isBefore(today.atTime(now)) }
            .sortedBy { it.start }
            .take(MAX_LINES)

        // The widget reads whichever calendar he set as primary, the same rule as every screen.
        val hijriToday = HijriConverter.fromGregorian(today, hijriAdjustment)
        val gregorianLine = DateNames.digits(today.dayOfMonth, arabic) + " " +
            DateNames.gregorianMonth(today.month, arabic)
        val hijriLine = DateNames.digits(hijriToday.day, arabic) + " " +
            DateNames.hijriMonth(hijriToday.month, arabic) + " " + DateNames.digits(hijriToday.year, arabic)
        val hijriFirst = primaryCalendar == com.shoughi.calendar.ui.PrimaryCalendar.HIJRI
        return WidgetContent(
            header = DateNames.weekday(today.dayOfWeek, arabic) + " " +
                (if (hijriFirst) hijriLine else gregorianLine),
            hijri = if (hijriFirst) gregorianLine else hijriLine,
            lines = upcoming.map { event ->
                WidgetLine(
                    // A widget line is a label on a small surface: ١٠ ص, not ١٠:٠٠ ص.
                    time = DateNames.clockCompact(event.start.hour, event.start.minute, arabic),
                    title = event.title,
                    colorArgb = event.colorArgb,
                    dayPrefix = if (event.start.toLocalDate() == tomorrow) tomorrowWord else ""
                )
            },
            emptyText = emptyWord
        )
    }
}

/** The little the widget needs to know about an event. */
data class WidgetEvent(
    val start: LocalDateTime,
    val end: LocalDateTime,
    val title: String,
    val colorArgb: Long
)
