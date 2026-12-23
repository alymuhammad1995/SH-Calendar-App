package com.shoughi.calendar.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/**
 * The six widgets the old app shipped, drawn at the sizes the old app gave them, so the pictures
 * prove the port and not only that the code compiles.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
class OldWidgetCapturesTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun draw(views: android.widget.RemoteViews, widthDp: Int, heightDp: Int): Bitmap {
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

    private fun save(bitmap: Bitmap, name: String) {
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun monthHijriWidget() {
        val views = OldWidgetSupport.build(context, MonthHijriWidget::class.java, 0)
        assertNotNull(views)
        save(draw(views, 110, 110), "widget-old-month-hijri")
    }

    @Test
    fun monthGregWidget() {
        save(draw(OldWidgetSupport.build(context, MonthGregWidget::class.java, 0), 110, 110), "widget-old-month-greg")
    }

    @Test
    fun squareHijriWidget() {
        save(draw(OldWidgetSupport.build(context, SquareHijriWidget::class.java, 0), 110, 110), "widget-old-square-hijri")
    }

    @Test
    fun squareGregWidget() {
        save(draw(OldWidgetSupport.build(context, SquareGregWidget::class.java, 0), 110, 110), "widget-old-square-greg")
    }

    @Test
    fun stripHijriWidget() {
        save(draw(OldWidgetSupport.build(context, StripHijriWidget::class.java, 0), 250, 40), "widget-old-strip-hijri")
    }

    @Test
    fun stripGregWidget() {
        save(draw(OldWidgetSupport.build(context, StripGregWidget::class.java, 0), 250, 40), "widget-old-strip-greg")
    }
}
