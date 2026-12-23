package com.shoughi.calendar

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream

/**
 * A photograph of the app itself, kept with the run's evidence. PixelCopy cannot copy a composition
 * before API 26, so the older level takes a screenshot of the screen instead.
 */
fun ComposeTestRule.shootDevice(name: String) {
    waitForIdle()
    // A screenshot, not a copy of the composition: a sheet is a window of its own, so there are two
    // roots while one is open and one of them is not the screen.
    val bitmap: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
    val dir = File(
        InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
        "evidence"
    ).apply { mkdirs() }
    FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
