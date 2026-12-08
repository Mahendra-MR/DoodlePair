package com.doodlepair.app.data.remote

import com.doodlepair.app.data.model.Stroke
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.ServerValue

internal object StrokeMapper {

    private const val AUTHOR_ID = "authorId"
    private const val COLOR = "color"
    private const val WIDTH_RATIO = "widthRatio"
    private const val POINTS = "points"
    private const val CREATED_AT = "createdAt"

    fun toMap(stroke: Stroke): Map<String, Any> = mapOf(
        AUTHOR_ID to stroke.authorId,
        COLOR to stroke.color.toLong(),
        WIDTH_RATIO to stroke.widthRatio.toDouble(),
        POINTS to PointCodec.encode(stroke.points),
        CREATED_AT to ServerValue.TIMESTAMP,
    )

    /** Returns null for incomplete or malformed entries so one bad stroke can't break the canvas. */
    fun fromSnapshot(snapshot: DataSnapshot): Stroke? {
        val id = snapshot.key ?: return null
        val authorId = snapshot.child(AUTHOR_ID).getValue(String::class.java) ?: return null
        val color = snapshot.child(COLOR).getValue(Long::class.java) ?: return null
        val widthRatio = snapshot.child(WIDTH_RATIO).getValue(Double::class.java) ?: return null
        val encodedPoints = snapshot.child(POINTS).getValue(String::class.java).orEmpty()
        val points = PointCodec.decode(encodedPoints)
        if (points.isEmpty()) return null
        val createdAt = snapshot.child(CREATED_AT).getValue(Long::class.java)
        return Stroke(id, authorId, color.toInt(), widthRatio.toFloat(), points, createdAt)
    }
}
