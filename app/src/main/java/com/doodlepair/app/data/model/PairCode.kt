package com.doodlepair.app.data.model

import kotlin.random.Random

object PairCode {

    const val LENGTH = 6

    // Leaves out 0/O and 1/I so codes are easy to read out and type.
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generate(random: Random = Random.Default): String =
        (1..LENGTH).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")

    private val CODE_IN_TEXT = Regex("\\b[$ALPHABET]{$LENGTH}\\b")

    /**
     * Cleans raw input into the code format: uppercase, at most [LENGTH], and only characters a
     * code can contain, so 0/O/1/I can't silently make the code invalid. Pasting the whole share
     * message picks out the code from it.
     */
    fun normalize(input: String): String {
        val upper = input.uppercase()
        if (input.length > LENGTH + 1) {
            CODE_IN_TEXT.findAll(upper).lastOrNull()?.let { return it.value }
        }
        return upper.filter { it in ALPHABET }.take(LENGTH)
    }

    fun isValid(code: String): Boolean =
        code.length == LENGTH && code.all { it in ALPHABET }
}
