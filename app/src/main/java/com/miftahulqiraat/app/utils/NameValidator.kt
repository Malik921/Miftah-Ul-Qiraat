package com.miftahulqiraat.app.utils

/**
 * Checks the name a child types. Kept separate from the screen
 * so it is simple to unit test later.
 */
object NameValidator {

    const val MIN_LENGTH = 2
    const val MAX_LENGTH = 30

    enum class Result { VALID, EMPTY, TOO_SHORT, INVALID_CHARACTERS }

    fun validate(raw: String): Result {
        val name = clean(raw)
        if (name.isEmpty()) return Result.EMPTY
        if (name.length < MIN_LENGTH) return Result.TOO_SHORT
        if (!name.all { isAllowed(it) }) return Result.INVALID_CHARACTERS
        return Result.VALID
    }

    /** Removes extra spaces at the ends and in the middle. */
    fun clean(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    private fun isAllowed(c: Char): Boolean =
        c.isLetter() ||
                c == ' ' || c == '-' || c == '\'' || c == '’' ||
                // Arabic marks such as fatha and kasra are not "letters"
                Character.getType(c) == Character.NON_SPACING_MARK.toInt()
}