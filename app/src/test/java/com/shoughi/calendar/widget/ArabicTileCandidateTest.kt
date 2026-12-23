package com.shoughi.calendar.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.DateNames
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * The Arabic face of the launcher tile, drawn the way the English one is drawn so the two can be
 * compared: the same white rounded square, the weekday in the same red, the day in the same ink.
 * Two candidates for the weekday, because that is the one decision the tile leaves open.
 *
 * Drawn with Android's own text engine, so the Arabic joins correctly instead of arriving as
 * disconnected letters.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArabicTileCandidateTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val red = 0xFFFF3B30.toInt()
    private val ink = 0xFF000000.toInt()
    private val paper = 0xFFFFFFFF.toInt()

    private fun tile(sizePx: Int, weekday: String, day: String, weekdayPx: Float, dayPx: Float, arabicFace: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = paper
        // Measured from the published English tile: a full-bleed white square with a corner radius
        // of about a fifth of the side.
        val radius = sizePx * 0.20f
        canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), radius, radius, paint)

        // The app's own Arabic face, loaded the way the app loads it (it lives in res/font, not
        // in assets, so createFromAsset would find nothing and fall back to the system face).
        val face = if (arabicFace) androidx.core.content.res.ResourcesCompat.getFont(
            context,
            com.shoughi.calendar.R.font.almarai_bold
        ) ?: Typeface.DEFAULT_BOLD else Typeface.DEFAULT_BOLD
        // The weekday sits above the middle and the day below it, the proportions the published
        // English tile uses.
        paint.color = red
        paint.typeface = face
        paint.textSize = weekdayPx
        paint.textAlign = Paint.Align.CENTER
        // The published tile puts the weekday's baseline at 39% of the height and the day's at 66%.
        canvas.drawText(weekday, sizePx / 2f, sizePx * (if (arabicFace) 0.35f else 0.391f), paint)

        paint.color = ink
        paint.textSize = dayPx
        canvas.drawText(day, sizePx / 2f, sizePx * 0.656f, paint)
        return bitmap
    }

    private fun save(bitmap: Bitmap, name: String) {
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val today: LocalDate = LocalDate.now()

    private fun render() {
        val letter = DateNames.weekday(today.dayOfWeek, true, short = true)
        val word = DateNames.weekday(today.dayOfWeek, true)
        val arabicDigits = DateNames.digits(today.dayOfMonth, true)
        val westernDigits = DateNames.digits(today.dayOfMonth, false)
        // Arabic-Indic digits are drawn smaller in this face, so they are set larger to sit at the
        // same weight as the Western ones.
        save(tile(192, letter, arabicDigits, 36f, 68f), "tile-ar-letter-arabic-digits")
        save(tile(192, letter, westernDigits, 36f, 56f), "tile-ar-letter-western-digits")
        save(tile(192, word, arabicDigits, 24f, 68f), "tile-ar-word-arabic-digits")
        save(tile(192, word, westernDigits, 24f, 56f), "tile-ar-word-western-digits")
        save(tile(192, "TUE", "22", 17f, 51f, arabicFace = false), "tile-en")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun everyVariantOfTheTile() = render()
}
