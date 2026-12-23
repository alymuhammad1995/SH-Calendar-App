package com.shoughi.calendar.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * The daily launcher tile, drawn from the published app's own vector drawables: the white rounded
 * square, the weekday word in red, the day of the month. One picture per day it is asked for, so the
 * icon can be looked at instead of assumed.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LauncherIconRenderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** The published app's naming: Sunday is 0, so Monday is 1. */
    /** The published app's naming: two digits, and never the locale's digits. */
    private fun tileName(weekday: Int, day: Int): String =
        "ic_cal_" + weekday + "_" + (if (day < 10) "0" + day else day.toString())

    private fun drawableId(date: LocalDate): Int =
        idOf(tileName(date.dayOfWeek.value % 7, date.dayOfMonth))

    private fun idOf(name: String): Int {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        require(id != 0) { "no launcher tile named $name; the alias set and the artwork have drifted apart" }
        return id
    }

    private fun draw(date: LocalDate, sizePx: Int): Bitmap {
        val drawable = ContextCompat.getDrawable(context, drawableId(date))!!
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    private fun save(bitmap: Bitmap, name: String) {
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun everyAliasHasATile() {
        // The switcher names 217 aliases; every one of them has to resolve to real artwork, or the
        // icon goes blank on some day of some month.
        for (weekday in 0..6) {
            for (day in 1..31) {
                val name = tileName(weekday, day)
                assertTrue("missing tile $name", idOf(name) != 0)
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun todaysTile() {
        val today = LocalDate.now()
        val bitmap = draw(today, 192)
        save(bitmap, "icon-today")
        // A white tile with something drawn on it: not empty, not a placeholder square of one colour.
        val colors = mutableSetOf<Int>()
        for (x in 0 until 192 step 4) for (y in 0 until 192 step 4) colors.add(bitmap.getPixel(x, y))
        assertTrue("the tile drew only one colour, so nothing is on it", colors.size > 2)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theDaysAroundToday() {
        val today = LocalDate.now()
        (0..6).forEach { offset ->
            save(draw(today.plusDays(offset.toLong()), 192), "icon-day-$offset")
        }
    }
}
