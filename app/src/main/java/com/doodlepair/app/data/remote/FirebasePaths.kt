package com.doodlepair.app.data.remote

/**
 * Database layout under pairs/{code}:
 * members/{a|b}, strokes/{strokeId}, notes/{noteId}, live/{userId}.
 */
internal object FirebasePaths {
    const val PAIRS = "pairs"
    const val MEMBERS = "members"
    const val STROKES = "strokes"
    const val NOTES = "notes"
    const val LIVE = "live"
}
