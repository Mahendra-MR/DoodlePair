package com.doodlepair.app.data.remote

/**
 * Database layout under pairs/{code}:
 * members/{a|b}, names/{userId}, presence/{userId}, strokes/{strokeId}, notes/{noteId}, live/{userId}.
 */
internal object FirebasePaths {
    const val PAIRS = "pairs"
    const val MEMBERS = "members"
    const val NAMES = "names"
    const val STROKES = "strokes"
    const val NOTES = "notes"
    const val LIVE = "live"
    const val PRESENCE = "presence"
    const val ONLINE = "online"
    const val LAST_SEEN = "lastSeen"
    const val INFO_CONNECTED = ".info/connected"
}
