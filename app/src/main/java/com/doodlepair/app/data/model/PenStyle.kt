package com.doodlepair.app.data.model

object PenStyle {

    val colors: List<Int> = listOf(
        0xFFFF6B57.toInt(), // coral
        0xFFFFC145.toInt(), // amber
        0xFF3DDC97.toInt(), // mint
        0xFF4DA8FF.toInt(), // sky
        0xFFFF8FB8.toInt(), // rose
        0xFFF4EFE6.toInt(), // chalk
    )

    val defaultColor: Int = colors.first()

    /** Line widths as fractions of the canvas width: thin, medium, bold. */
    val widths: List<Float> = listOf(0.006f, 0.012f, 0.024f)

    val defaultWidth: Float = widths[1]

    /** The next width in the list, wrapping round; used by the overlay's width button. */
    fun nextWidth(current: Float): Float {
        val index = widths.indexOf(current)
        return widths[(index + 1).mod(widths.size)]
    }
}
