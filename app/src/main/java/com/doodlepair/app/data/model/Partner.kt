package com.doodlepair.app.data.model

/** Who is on the other side of the pair. */
sealed interface Partner {

    /** The pair exists but the second phone hasn't joined yet. */
    data object NotJoined : Partner

    /** [name] is null when the partner didn't set one; [presence] is null until it's known. */
    data class Joined(val name: String?, val presence: Presence? = null) : Partner
}

/** Whether the partner's phone is connected now, or when it last was. */
data class Presence(val isOnline: Boolean, val lastSeenMillis: Long?)
