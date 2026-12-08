package com.doodlepair.app.data.remote

import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.model.TextNote
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.ServerValue

internal object TextNoteMapper {

    private const val AUTHOR_ID = "authorId"
    private const val COLOR = "color"
    private const val TEXT = "text"
    private const val X = "x"
    private const val Y = "y"
    private const val SIZE_RATIO = "sizeRatio"
    private const val CREATED_AT = "createdAt"

    fun toMap(note: TextNote): Map<String, Any> = mapOf(
        AUTHOR_ID to note.authorId,
        COLOR to note.color.toLong(),
        TEXT to note.text,
        X to note.position.x.toDouble(),
        Y to note.position.y.toDouble(),
        SIZE_RATIO to note.sizeRatio.toDouble(),
        CREATED_AT to ServerValue.TIMESTAMP,
    )

    fun fromSnapshot(snapshot: DataSnapshot): TextNote? {
        val id = snapshot.key ?: return null
        val authorId = snapshot.child(AUTHOR_ID).getValue(String::class.java) ?: return null
        val color = snapshot.child(COLOR).getValue(Long::class.java) ?: return null
        val text = snapshot.child(TEXT).getValue(String::class.java)?.takeIf { it.isNotBlank() } ?: return null
        val x = snapshot.child(X).getValue(Double::class.java) ?: return null
        val y = snapshot.child(Y).getValue(Double::class.java) ?: return null
        val sizeRatio = snapshot.child(SIZE_RATIO).getValue(Double::class.java) ?: return null
        return TextNote(
            id = id,
            authorId = authorId,
            color = color.toInt(),
            text = text,
            position = NormalizedPoint(x.toFloat(), y.toFloat()),
            sizeRatio = sizeRatio.toFloat(),
            createdAt = snapshot.child(CREATED_AT).getValue(Long::class.java),
        )
    }
}
