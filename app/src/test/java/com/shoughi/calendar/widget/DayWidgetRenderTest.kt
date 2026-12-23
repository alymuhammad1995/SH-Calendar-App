package com.shoughi.calendar.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The one-cell widget drawn for real at the size a launcher gives one cell. Two numbers have to fit
 * inside that square without touching each other or running off the edge, so it is inflated,
 * measured, photographed and then looked at.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DayWidgetRenderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun draw(content: DayWidgetContent, widthDp: Int, heightDp: Int): Pair<Bitmap, View> {
        val views = ShCalendarDayWidget.render(context, content)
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

    private fun assertFits(view: View, width: Int, height: Int) {
        val primary = view.findViewById<TextView>(com.shoughi.calendar.R.id.widget_day_primary)
        val secondary = view.findViewById<TextView>(com.shoughi.calendar.R.id.widget_day_secondary)
        assertTrue("the day ran past the top", primary.top >= 0)
        assertTrue("the Hijri day ran past the bottom: ${secondary.bottom} of $height", secondary.bottom <= height)
        assertTrue("the numbers overlap", secondary.top >= primary.bottom)
        assertTrue("a number ran past the side", primary.right <= width && secondary.right <= width)
        assertTrue("a number was squeezed to nothing", primary.height > 0 && secondary.height > 0)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun oneCellHoldsBothNumbers() {
        val content = DayWidgetBuilder.build(java.time.LocalDate.now())
        val (bitmap, view) = draw(content, 40, 40)
        assertFits(view, bitmap.width, bitmap.height)
        save(bitmap, "widget-day-1x1-40dp.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun oneCellOnADenserLauncherStillHolds() {
        // Launchers give a cell anywhere from 40 to 56dp; the layout has to hold at the top of that.
        val content = DayWidgetBuilder.build(java.time.LocalDate.now())
        val (bitmap, view) = draw(content, 56, 56)
        assertFits(view, bitmap.width, bitmap.height)
        save(bitmap, "widget-day-1x1-56dp.png")
    }
}
