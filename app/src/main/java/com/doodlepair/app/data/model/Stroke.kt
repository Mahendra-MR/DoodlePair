package com.doodlepair.app.data.model

/** A point stored as a fraction of the canvas size, so drawings scale across screen sizes. */
data class NormalizedPoint(val x: Float, val y: Float)

data class Stroke(
    /** Database key; for a live stroke, the author's id. */
    val id: String,
    val authorId: String,
    val color: Int,
    /** Line width as a fraction of the canvas width. */
    val widthRatio: Float,
    val points: List<NormalizedPoint>,
    /** Server time it was saved; null until the server confirms, and for live strokes. */
    val createdAt: Long? = null,
)
