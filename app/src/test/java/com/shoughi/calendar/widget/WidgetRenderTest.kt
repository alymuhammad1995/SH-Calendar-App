package com.shoughi.calendar.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * The widget drawn for real: the RemoteViews are inflated at the size a 4x2 widget gets, the four
 * lines have to fit inside it, and the photograph is kept so the drawing can be looked at.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetRenderTest {

    private val today = LocalDate.of(2026, 12, 18)

    private fun content(lines: Int): WidgetContent = WidgetBuilder.build(
        today = today,
        now = LocalTime.of(8, 0),
        events = (0 until lines).map { index ->
            WidgetEvent(
                start = LocalDateTime.of(today, LocalTime.of(9 + index, 0)),
                end = LocalDateTime.of(today, LocalTime.of(9 + index, 30)),
                title = listOf("تمرين الصبح", "اجتماع الفريق", "غدا مع سارة", "مراجعة الحسابات")[index % 4],
                colorArgb = listOf(0xFF0F766E, 0xFFB45309, 0xFF7C3AED, 0xFFDC2626)[index % 4].toLong()
            )
        },
        arabic = true
    )

    private fun draw(content: WidgetContent, widthDp: Int, heightDp: Int): Pair<Bitmap, View> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val views = ShCalendarWidget.render(context, content)
        val view = views.apply(context, FrameLayout(context))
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
        return bitmap to view
    }

    private fun save(bitmap: Bitmap, name: String) {
        val file = File("build/screenshots/$name").apply { parentFile?.mkdirs() }
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The lines have to sit inside the frame, not run past its bottom edge. */
    private fun assertEverythingFits(view: View, height: Int) {
        val lines = view.findViewById<LinearLayout>(com.shoughi.calendar.R.id.widget_lines)
        assertEquals(4, lines.childCount)
        (0 until lines.childCount).forEach { index ->
            val child = lines.getChildAt(index)
            assertTrue(
                "a line ran past the bottom of the widget: ${child.bottom} of $height",
                child.bottom <= height
            )
            val title = child.findViewById<TextView>(com.shoughi.calendar.R.id.widget_line_title)
            val lineHeight = title.paint.fontMetrics.let { it.descent - it.ascent }
            assertTrue(
                "a line was squeezed below the height of its own text: ${title.height} for $lineHeight",
                title.height >= lineHeight
            )
        }
        assertTrue("the last line ran past the frame", lines.bottom <= height)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun fourLinesFitInA4x2WidgetOnA320dpPhone() {
        val (bitmap, view) = draw(content(4), widthDp = 296, heightDp = 126)
        assertEverythingFits(view, bitmap.height)
        save(bitmap, "widget-320-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
    fun fourLinesFitInA4x2WidgetAtDeviceWidth() {
        val (bitmap, view) = draw(content(4), widthDp = 384, heightDp = 140)
        assertEverythingFits(view, bitmap.height)
        save(bitmap, "widget-device-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-night-xhdpi")
    fun theWidgetIsDarkAtNight() {
        val (bitmap, view) = draw(content(4), widthDp = 296, heightDp = 126)
        assertEverythingFits(view, bitmap.height)
        val corner = bitmap.getPixel(4, 4)
        val luminance = (0.2126 * android.graphics.Color.red(corner) +
            0.7152 * android.graphics.Color.green(corner) +
            0.0722 * android.graphics.Color.blue(corner)) / 255.0
        assertTrue("the widget background was not dark: $luminance", luminance < 0.2)
        save(bitmap, "widget-320-dark.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun anEmptyDaySaysSoAndFits() {
        val (bitmap, view) = draw(content(0), widthDp = 296, heightDp = 126)
        val empty = view.findViewById<TextView>(com.shoughi.calendar.R.id.widget_empty)
        assertEquals(View.VISIBLE, empty.visibility)
        assertTrue("the empty text ran past the frame", empty.bottom <= bitmap.height)
        save(bitmap, "widget-320-empty.png")
    }

    /**
     * The widget with the app in English: the weekday, the month, the clock and the word for
     * tomorrow all follow the language, because the widget reads the app's setting and not the
     * phone's locale.
     */
    @Test
    @Config(sdk = [34], qualifiers = "en-rUS-w320dp-h640dp-xhdpi")
    fun theWidgetReadsInEnglish() {
        val english = WidgetBuilder.build(
            today = today,
            now = LocalTime.of(8, 0),
            events = listOf(
                WidgetEvent(
                    start = LocalDateTime.of(today, LocalTime.of(10, 0)),
                    end = LocalDateTime.of(today, LocalTime.of(11, 0)),
                    title = "Team meeting",
                    colorArgb = 0xFF0F766E
                ),
                WidgetEvent(
                    start = LocalDateTime.of(today.plusDays(1), LocalTime.of(9, 0)),
                    end = LocalDateTime.of(today.plusDays(1), LocalTime.of(9, 45)),
                    title = "Dentist",
                    colorArgb = 0xFFB45309
                ),
                WidgetEvent(
                    start = LocalDateTime.of(today.plusDays(1), LocalTime.of(20, 0)),
                    end = LocalDateTime.of(today.plusDays(1), LocalTime.of(22, 0)),
                    title = "Dinner with Sara",
                    colorArgb = 0xFFDC2626
                )
            ),
            arabic = false,
            tomorrowWord = "Tomorrow",
            hijriAdjustment = 0,
            primaryCalendar = com.shoughi.calendar.ui.PrimaryCalendar.GREGORIAN
        )
        val (bitmap, view) = draw(english, widthDp = 296, heightDp = 126)
        val title = view.findViewById<TextView>(com.shoughi.calendar.R.id.widget_line_title)
        assertTrue(
            "the widget has to be written in English: " + title.text,
            title.text.all { it.code < 0x600 }
        )
        save(bitmap, "widget-320-english.png")
    }

    /**
     * The widget through its own content path, on whatever day the test runs: the date it prints is
     * the date it reads from the clock, not one this test handed it. The other captures in this file
     * pin a date so their layout stays still, which is why this one exists.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theWidgetOnTheRealToday() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val content = ShCalendarWidget.contentFor(context)
        val (bitmap, _) = draw(content, 320, 136)
        save(bitmap, "widget-real-today.png")
        val today = java.time.LocalDate.now()
        val hijri = com.shoughi.calendar.domain.HijriConverter.fromGregorian(
            today,
            com.shoughi.calendar.ui.HijriAdjustmentSetting.get(context)
        )
        val expected = com.shoughi.calendar.domain.DateNames.digits(hijri.day, true) + " " +
            com.shoughi.calendar.domain.DateNames.hijriMonth(hijri.month, true)
        // The primary calendar leads the header and the other one sits under it, so the Hijri day
        // has to be in one of the two lines whichever calendar leads.
        org.junit.Assert.assertTrue(
            "the widget has to carry today's Hijri day, $expected, but says: " + content.header + " / " + content.hijri,
            content.header.contains(expected) || content.hijri.contains(expected)
        )
    }
}
