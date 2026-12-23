package com.shoughi.calendar

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry

/**
 * What the screen actually shows, as pixels, on every API level.
 *
 * Compose can only read pixels from API 26 up. Below that the platform's screenshot call returns a
 * black bitmap on a headless emulator with software rendering, and a black picture reads as "the app
 * is dark" and fails a test that has nothing to do with the app. This asks the shell for the
 * framebuffer instead, the same way `adb shell screencap` does, and decodes it from the stream: no
 * file, so no permission to fight with.
 */
fun framebufferScreenshot(): Bitmap {
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    val descriptor = automation.executeShellCommand("screencap -p")
    val bitmap = ParcelFileDescriptor.AutoCloseInputStream(descriptor).use {
        BitmapFactory.decodeStream(it)
    }
    return bitmap ?: error("the framebuffer capture came back empty")
}
