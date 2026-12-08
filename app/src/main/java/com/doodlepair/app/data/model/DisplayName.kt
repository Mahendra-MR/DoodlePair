package com.doodlepair.app.data.model

/** The optional name a user shows to their partner instead of a pair code. */
object DisplayName {

    const val MAX_LENGTH = 30

    /** Trims, collapses inner spaces and caps the length; returns "" for no name. */
    fun normalize(input: String): String =
        input.trim().replace(WHITESPACE, " ").take(MAX_LENGTH).trim()

    private val WHITESPACE = Regex("\\s+")
}
