package com.doodlepair.app.data.remote

import com.doodlepair.app.data.model.NormalizedPoint
import java.util.Locale

/** Encodes points as a compact "x,y;x,y" string to keep database writes small. */
internal object PointCodec {

    private const val POINT_SEPARATOR = ";"
    private const val AXIS_SEPARATOR = ","

    fun encode(points: List<NormalizedPoint>): String =
        points.joinToString(POINT_SEPARATOR) { "${format(it.x)}$AXIS_SEPARATOR${format(it.y)}" }

    fun decode(encoded: String): List<NormalizedPoint> =
        encoded.split(POINT_SEPARATOR).mapNotNull(::decodePoint)

    private fun decodePoint(token: String): NormalizedPoint? {
        val parts = token.split(AXIS_SEPARATOR)
        if (parts.size != 2) return null
        val x = parts[0].toFloatOrNull() ?: return null
        val y = parts[1].toFloatOrNull() ?: return null
        return NormalizedPoint(x, y)
    }

    // Locale.ROOT keeps the decimal separator a dot, whatever the phone's language.
    private fun format(value: Float): String = String.format(Locale.ROOT, "%.4f", value)
}
