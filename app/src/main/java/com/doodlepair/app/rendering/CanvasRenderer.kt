package com.doodlepair.app.rendering

import android.graphics.Canvas
import android.graphics.RectF
import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.TextNote

/** Draws a whole canvas snapshot: saved strokes, text notes, then the partner's live strokes on top. */
class CanvasRenderer {

    val strokeRenderer = StrokeRenderer()
    private val textNoteRenderer = TextNoteRenderer()

    fun draw(
        canvas: Canvas,
        snapshot: CanvasSnapshot,
        width: Float,
        height: Float,
        hiddenIds: Set<String> = emptySet(),
    ) {
        val strokes = snapshot.strokes.filter { it.id !in hiddenIds }
        strokeRenderer.drawStrokes(canvas, strokes, width, height)
        snapshot.notes
            .filter { it.id !in hiddenIds }
            .forEach { textNoteRenderer.draw(canvas, it, width, height) }
        strokeRenderer.drawStrokes(canvas, snapshot.liveStrokes, width, height)
    }

    fun noteBounds(note: TextNote, width: Float, height: Float): RectF =
        textNoteRenderer.bounds(note, width, height)
}
