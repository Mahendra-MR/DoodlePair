package com.doodlepair.app.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.doodlepair.app.data.model.TextNote

/** Draws text notes centred on their position, wrapping long ones to most of the canvas width. */
class TextNoteRenderer {

    private val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    fun draw(canvas: Canvas, note: TextNote, width: Float, height: Float, alpha: Float = 1f) {
        val layout = layoutFor(note, width)
        paint.alpha = (alpha * Color.alpha(note.color)).toInt()
        val bounds = boundsOf(note, layout, width, height)
        canvas.save()
        canvas.translate(bounds.left, bounds.top)
        layout.draw(canvas)
        canvas.restore()
    }

    /** The note's on-screen box in pixels, for the eraser's hit test. */
    fun bounds(note: TextNote, width: Float, height: Float): RectF =
        boundsOf(note, layoutFor(note, width), width, height)

    private fun layoutFor(note: TextNote, width: Float): StaticLayout {
        paint.color = note.color
        paint.textSize = note.sizeRatio * width
        val maxWidth = (width * MAX_WIDTH_RATIO).toInt()
        val textWidth = paint.measureText(note.text).toInt() + 1
        return StaticLayout.Builder
            .obtain(note.text, 0, note.text.length, paint, minOf(textWidth, maxWidth))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
    }

    private fun boundsOf(note: TextNote, layout: StaticLayout, width: Float, height: Float): RectF {
        val left = note.position.x * width - layout.width / 2f
        // Centre the first line on the tap point, so short notes land where the finger was.
        val top = note.position.y * height - layout.getLineBottom(0) / 2f
        return RectF(left, top, left + layout.width, top + layout.height)
    }

    private companion object {
        const val MAX_WIDTH_RATIO = 0.8f
    }
}
