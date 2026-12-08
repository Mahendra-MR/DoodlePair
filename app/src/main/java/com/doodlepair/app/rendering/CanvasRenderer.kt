package com.doodlepair.app.rendering

import android.graphics.Canvas
import android.graphics.RectF
import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.Fade
import com.doodlepair.app.data.model.TextNote

/**
 * Draws a whole canvas snapshot: saved strokes, text notes, then the partner's live strokes on top.
 * With a [fadeLifetimeMillis], items fade out as they near that age.
 */
class CanvasRenderer {

    val strokeRenderer = StrokeRenderer()
    private val textNoteRenderer = TextNoteRenderer()

    fun draw(
        canvas: Canvas,
        snapshot: CanvasSnapshot,
        width: Float,
        height: Float,
        hiddenIds: Set<String> = emptySet(),
        fadeLifetimeMillis: Long? = null,
        now: Long = System.currentTimeMillis(),
    ) {
        val strokes = snapshot.strokes.filter { it.id !in hiddenIds }
        strokeRenderer.drawStrokes(canvas, strokes, width, height) { Fade.alpha(it.createdAt, now, fadeLifetimeMillis) }
        snapshot.notes
            .filter { it.id !in hiddenIds }
            .forEach { note ->
                val alpha = Fade.alpha(note.createdAt, now, fadeLifetimeMillis)
                if (alpha > 0f) textNoteRenderer.draw(canvas, note, width, height, alpha)
            }
        strokeRenderer.drawStrokes(canvas, snapshot.liveStrokes, width, height)
    }

    fun noteBounds(note: TextNote, width: Float, height: Float): RectF =
        textNoteRenderer.bounds(note, width, height)
}
