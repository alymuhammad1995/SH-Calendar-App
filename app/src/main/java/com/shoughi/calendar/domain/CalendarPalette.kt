package com.shoughi.calendar.domain

/**
 * The colours a calendar can be given. Eight is enough to tell work from family from study without
 * a colour picker, and every one of them is dark enough to read white text on and distinct enough
 * from its neighbours at the size of a 3dp bar or a 4dp dot.
 */
object CalendarPalette {

    const val DEFAULT_COLOR_ARGB = 0xFF0E7C74

    val colors: List<Long> = listOf(
        0xFF0E7C74, // teal, the app's own
        0xFF2F6FED, // blue
        0xFF7B3FE4, // purple
        0xFFB4650A, // sand
        0xFFC62828, // red
        0xFF2E7D32, // green
        0xFF00695C, // deep teal
        0xFF546E7A  // slate
    )

    /** The colour for the nth calendar: the palette in order, and then it starts again. */
    fun colorFor(index: Int): Long = colors[index.mod(colors.size)]
}
