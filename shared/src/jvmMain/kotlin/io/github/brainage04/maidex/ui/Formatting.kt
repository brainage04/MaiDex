package io.github.brainage04.maidex.ui

import java.util.Locale

internal actual fun decimal(value: Double, places: Int): String = String.format(Locale.US, "%.${places}f", value)

internal actual fun containsNonLatinText(value: String): Boolean {
    var offset = 0
    while (offset < value.length) {
        val codePoint = value.codePointAt(offset)
        if (
            Character.isLetter(codePoint) &&
            Character.UnicodeScript.of(codePoint) != Character.UnicodeScript.LATIN
        ) {
            return true
        }
        offset += Character.charCount(codePoint)
    }
    return false
}
