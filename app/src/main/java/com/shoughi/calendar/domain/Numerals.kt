package com.shoughi.calendar.domain

/**
 * Which digits a number is written in. Arabic has two conventions and he asked to choose between
 * them, so the choice is the app's, held here where every number goes through it: the screens, the
 * widgets and the launcher tile all read the same switch.
 *
 * It only has meaning in Arabic. An English interface is written in Western digits whatever this
 * says, because [DateNames.digits] is asked for Western digits there in the first place.
 */
object Numerals {

    /** True when Arabic numbers are written in Arabic-Indic digits (٢٢) rather than Western (22). */
    var arabicIndic: Boolean = true

    fun apply(value: String): String {
        if (!arabicIndic) return value
        return buildString { value.forEach { c -> append(if (c in '0'..'9') '\u0660' + (c - '0') else c) } }
    }
}
