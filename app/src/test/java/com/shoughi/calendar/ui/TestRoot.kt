package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import com.github.takahirom.roborazzi.captureRoboImage
import com.shoughi.calendar.ui.theme.ShCalendarTheme
import org.junit.Assert.assertTrue
import android.graphics.BitmapFactory
import java.io.File

/**
 * The same tree the app itself puts on screen: the theme, then a Surface painted with the theme's
 * background. A capture taken without the Surface paints the window's own white behind the content,
 * which is how a "dark" screenshot came out with a light background and light grey text on it: the
 * theme was applied, the surface it paints on was not.
 */
@Composable
fun AppRoot(
    dark: Boolean,
    black: Boolean = false,
    arabic: Boolean = true,
    content: @Composable () -> Unit
) {
    ShCalendarTheme(darkTheme = dark, pureBlack = black, arabic = arabic) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            content()
        }
    }
}

/** Luminance of the pixel just inside the top-left corner, 0 for black and 1 for white. */
fun backgroundLuminance(path: String): Double {
    val pixel = BitmapFactory.decodeFile(File(path).absolutePath).getPixel(2, 2)
    val r = (pixel shr 16) and 0xFF
    val g = (pixel shr 8) and 0xFF
    val b = pixel and 0xFF
    return (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
}

/**
 * Captures the node and checks that the surface behind it really is the one the theme asked for, so
 * a dark screenshot can never again be a light one with faint text on top.
 */
fun SemanticsNodeInteraction.captureChecked(path: String) {
    captureRoboImage(path)
    val dark = path.contains("-dark") || path.contains("-black")
    val luminance = backgroundLuminance(path)
    if (path.contains("-black")) {
        assertTrue("$path should be black, its background is $luminance", luminance < 0.05)
    } else if (dark) {
        assertTrue("$path should be dark, its background is $luminance", luminance < 0.2)
    } else {
        assertTrue("$path should be light, its background is $luminance", luminance > 0.8)
    }
}
