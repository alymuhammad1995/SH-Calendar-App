package com.shoughi.calendar

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import java.time.LocalDate

/**
 * Keeps the launcher icon on the alias that matches today: the short weekday name and the Gregorian
 * day of the month, the way the iPhone's calendar icon reads. This is the published app's mechanism,
 * carried over unchanged, because it is the only one Android offers: an icon cannot be redrawn at
 * runtime, so an alias exists for every weekday-and-day pair and exactly one is enabled.
 *
 * The trap that made this the published app's worst defect: the app is launched *through* one of
 * these aliases, so disabling the alias a running task came from makes the system finish that task,
 * and he lands back on the launcher. So a switch is only ever performed while none of our screens is
 * started. A change asked for from inside the app is recorded and applied once he has left, or at
 * the next midnight tick, whichever comes first.
 */
object IconSwitcher {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY_LAST = "icon-alias-last"
    private const val KEY_WANTED = "icon-alias-wanted"

    /** How long after a screen stops before the switch is safe: the task has to be really gone. */
    private const val SETTLE_MS = 1200L

    /** How many of our screens are started. The alias is never touched while this is not zero. */
    private var started = 0

    private val ui = Handler(Looper.getMainLooper())

    fun screenStarted() {
        started++
    }

    /** A screen went away. When the last one has, a waiting switch is applied. */
    fun screenStopped(context: Context) {
        if (started > 0) started--
        val app = context.applicationContext ?: context
        ui.postDelayed({ if (started == 0) apply(app) }, SETTLE_MS)
    }

    /** Records the alias the icon should be on, without touching any component yet. */
    fun request(context: Context, today: LocalDate = LocalDate.now()) {
        val target = aliasForMode(context, today)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (target == prefs.getString(KEY_LAST, "") && isEnabled(context, target)) {
            prefs.edit().remove(KEY_WANTED).apply()
            return
        }
        prefs.edit().putString(KEY_WANTED, target).apply()
    }

    /** Records the change, and applies it now only when nothing of ours is on screen. */
    fun sync(context: Context, today: LocalDate = LocalDate.now()) {
        request(context, today)
        if (started == 0) apply(context)
    }

    /** True when a screen is open, which is when a switch must not happen. */
    fun aScreenIsOpen(): Boolean = started > 0

    /** The alias of the icon that never changes. */
    const val FIXED_ALIAS = "IcFixed"

    /** The alias the icon belongs on: today's date, or the fixed one when he has chosen that. */
    fun aliasForMode(context: Context, date: LocalDate): String =
        if (IconSetting.mode(context) == IconMode.FIXED) FIXED_ALIAS else aliasFor(date)

    /** The alias today's icon belongs on: the Gregorian day, and the weekday it falls on. */
    fun aliasFor(date: LocalDate): String {
        // Sunday is 0 in the published app's naming, and Monday is 1.
        val weekday = date.dayOfWeek.value % 7
        return name(weekday, date.dayOfMonth)
    }

    /** Every alias the package declares, so a switch can leave exactly one of them on. */
    val ALL: List<String> = buildList {
        for (day in 0..6) for (number in 1..31) add(name(day, number))
        add(FIXED_ALIAS)
    }

    fun name(weekday: Int, day: Int): String {
        val d = weekday.coerceIn(0, 6)
        val n = day.coerceIn(1, 31)
        return "Ic" + d + "_" + (if (n < 10) "0" + n else n.toString())
    }

    private fun component(context: Context, alias: String) =
        ComponentName(context.packageName, "${context.packageName}.$alias")

    internal fun isEnabled(context: Context, alias: String): Boolean = try {
        context.packageManager.getComponentEnabledSetting(component(context, alias)) !=
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    } catch (error: Throwable) {
        false
    }

    /**
     * Performs a recorded change. Only ever called with none of our screens started, because
     * disabling the alias a running task came from finishes that task.
     */
    internal fun apply(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val target = prefs.getString(KEY_WANTED, "").orEmpty()
        if (target.isEmpty()) return
        val manager = context.packageManager
        if (target == prefs.getString(KEY_LAST, "") && isEnabled(context, target)) {
            prefs.edit().remove(KEY_WANTED).apply()
            return
        }
        try {
            set(manager, context, target, true)
            // Every alias but this one goes off: two enabled launcher aliases are two icons.
            ALL.forEach { other ->
                if (other != target && isEnabled(context, other)) set(manager, context, other, false)
            }
            prefs.edit().putString(KEY_LAST, target).remove(KEY_WANTED).apply()
        } catch (error: Throwable) {
            try {
                set(manager, context, name(0, 1), true)
            } catch (ignored: Throwable) {
                // Nothing else to do; the app stays reachable from Settings > Apps.
            }
        }
    }

    private fun set(manager: PackageManager, context: Context, alias: String, on: Boolean) {
        manager.setComponentEnabledSetting(
            component(context, alias),
            if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    /** For tests: forget the screen count and any pending switch. */
    fun resetForTest() {
        started = 0
        ui.removeCallbacksAndMessages(null)
    }
}
