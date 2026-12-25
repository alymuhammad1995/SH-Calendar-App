package com.shoughi.calendar.ui

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * The small taps under his finger.
 *
 * Three of them, and they feel different on purpose: one to confirm something was kept, a heavier
 * one to confirm something was taken away, and the faintest tick when he moves from one day to the
 * next. A single buzz for all three would tell him nothing he did not already see on the screen.
 *
 * Nothing here fires when he has turned it off in the settings, and the system's own touch-feedback
 * setting still wins: a phone with haptics switched off stays silent.
 */
class Haptics(
    private val enabled: () -> Boolean,
    private val perform: (Int) -> Unit
) {

    /** Something was kept: an event saved, a task added. */
    fun saved() = buzz(HapticFeedbackConstants.CONFIRM, HapticFeedbackConstants.LONG_PRESS)

    /** Something was taken away: an event or a task deleted. Heavier, so the two are told apart. */
    fun deleted() = buzz(HapticFeedbackConstants.REJECT, HapticFeedbackConstants.LONG_PRESS)

    /** Moved to another day or another week: barely there, because it happens often. */
    fun moved() = buzz(HapticFeedbackConstants.CLOCK_TICK, HapticFeedbackConstants.KEYBOARD_TAP)

    private fun buzz(preferred: Int, fallback: Int) {
        if (!enabled()) return
        // CONFIRM and REJECT arrived in Android 11. On anything older the long press is the nearest
        // thing that is not a plain key click.
        perform(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) preferred else fallback)
    }

    companion object {
        /** The real one, for a screen: reads the setting at the moment of the tap. */
        fun of(view: View): Haptics = Haptics(
            enabled = { HapticsSetting.enabled(view.context) },
            perform = { constant -> view.performHapticFeedback(constant) }
        )
    }
}

/** The haptics for this screen, remembered so the tap does not build one every time. */
@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics.of(view) }
}

/**
 * Whether the small taps happen. On until he turns them off: a calendar he uses all day is exactly
 * where a tap you can feel helps, and it is one row in the settings to stop it.
 */
object HapticsSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "haptics"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }
}
