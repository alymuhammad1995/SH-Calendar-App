package com.shoughi.calendar.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.shoughi.calendar.MainActivity
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.ui.HijriAdjustmentSetting
import com.shoughi.calendar.ui.PrimaryCalendar
import com.shoughi.calendar.ui.PrimaryCalendarSetting
import java.time.LocalDate

/**
 * The published app's date strip: one line, the weekday and the date, in whichever calendar is
 * primary. Carried over from that app rather than designed again, so the home screen keeps the row
 * he already reads.
 */
object PublishedStrip {

    private val INK_LIGHT = 0xFF17120F.toInt()
    private val INK_DARK = 0xFFFCFAF9.toInt()

    /** "الاثنين، ١٢ رجب ١٤٤٨ هـ" or "الاثنين، ٢١ ديسمبر ٢٠٢٦". */
    fun text(
        today: LocalDate,
        hijriAdjustment: Int = 0,
        primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
        arabic: Boolean = true
    ): String {
        val weekday = DateNames.weekday(today.dayOfWeek, arabic)
        val separator = if (arabic) "\u060C " else " \u00B7 "
        val hijri = HijriConverter.fromGregorian(today, hijriAdjustment)
        val date = if (primaryCalendar == PrimaryCalendar.HIJRI) {
            DateNames.digits(hijri.day, arabic) + " " + DateNames.hijriMonth(hijri.month, arabic) + " " +
                DateNames.digits(hijri.year, arabic) + (if (arabic) " هـ" else " AH")
        } else {
            DateNames.digits(today.dayOfMonth, arabic) + " " +
                DateNames.gregorianMonth(today.month, arabic) + " " + DateNames.digits(today.year, arabic)
        }
        return weekday + separator + date
    }

    fun textFor(context: Context): String = text(
        today = LocalDate.now(),
        hijriAdjustment = HijriAdjustmentSetting.get(context),
        primaryCalendar = PrimaryCalendarSetting.get(context)
    )

    fun render(context: Context, text: String, layoutId: Int = R.layout.widget_strip_s0): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        val dark = PublishedMonthGrid.isDarkFor(context)
        val black = PublishedMonthGrid.isPureBlackFor(context)
        views.setInt(R.id.w_root, "setBackgroundResource", PublishedMonthGrid.backgroundFor(dark, black))
        views.setTextViewText(R.id.w_line, text)
        views.setTextColor(R.id.w_line, if (dark) INK_DARK else INK_LIGHT)
        val open = Intent(context, MainActivity::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        views.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(context, 0, open, flags))
        return views
    }
}
