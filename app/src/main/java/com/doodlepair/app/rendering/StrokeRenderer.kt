package com.doodlepair.app.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.model.Stroke

/** Draws normalized strokes onto a canvas of any size; shared by the wallpaper and the pen overlay. */
class StrokeRenderer {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    fun drawStrokes(
        canvas: Canvas,
        strokes: List<Stroke>,
        width: Float,
        height: Float,
        alphaOf: (Stroke) -> Float = { 1f },
    ) {
        strokes.forEach { stroke ->
            val alpha = alphaOf(stroke)
            if (alpha > 0f) drawStroke(canvas, stroke.points, stroke.color, stroke.widthRatio, width, height, alpha)
        }
    }

    fun drawStroke(
        canvas: Canvas,
        points: List<NormalizedPoint>,
        color: Int,
        widthRatio: Float,
        width: Float,
        height: Float,
        alpha: Float = 1f,
    ) {
        if (points.isEmpty()) return
        buildSmoothPath(points, width, height)
        paint.color = color
        paint.alpha = (alpha * Color.alpha(color)).toInt()
        paint.strokeWidth = widthRatio * width
        canvas.drawPath(path, paint)
    }

    private fun buildSmoothPath(points: List<NormalizedPoint>, width: Float, height: Float) {
        path.reset()
        val first = points.first()
        path.moveTo(first.x * width, first.y * height)

        if (points.size == 1) {
            // A zero-length path draws nothing, so nudge it to render a dot.
            path.lineTo(first.x * width + DOT_OFFSET_PX, first.y * height)
            return
        }

        // Curving through midpoints keeps fast finger movements smooth instead of jagged.
        for (index in 1 until points.size) {
            val previous = points[index - 1]
            val current = points[index]
            path.quadTo(
                previous.x * width,
                previous.y * height,
                (previous.x + current.x) / 2f * width,
                (previous.y + current.y) / 2f * height,
            )
        }
        val last = points.last()
        path.lineTo(last.x * width, last.y * height)
    }

    private companion object {
        const val DOT_OFFSET_PX = 0.1f
    }
}
