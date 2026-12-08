package com.doodlepair.app.data.model

/** A short typed message placed on the canvas; [position] is the centre of its first line. */
data class TextNote(
    val id: String,
    val authorId: String,
    val color: Int,
    val text: String,
    val position: NormalizedPoint,
    /** Text size as a fraction of the canvas width. */
    val sizeRatio: Float,
    /** Server time it was saved; null until the server confirms. */
    val createdAt: Long? = null,
) {
    companion object {
        const val MAX_LENGTH = 80
        const val DEFAULT_SIZE_RATIO = 0.07f
    }
}
