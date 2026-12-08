package com.doodlepair.app.data.model

/** Everything on the shared canvas at one moment. */
data class CanvasSnapshot(
    val strokes: List<Stroke> = emptyList(),
    val notes: List<TextNote> = emptyList(),
    /** The partner's strokes that are still being drawn. */
    val liveStrokes: List<Stroke> = emptyList(),
) {
    companion object {
        val EMPTY = CanvasSnapshot()
    }
}
