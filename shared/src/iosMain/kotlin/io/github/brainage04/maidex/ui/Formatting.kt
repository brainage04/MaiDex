package io.github.brainage04.maidex.ui

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSRegularExpression
import platform.Foundation.NSMakeRange
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.numberOfMatchesInString

internal actual fun decimal(value: Double, places: Int): String = checkNotNull(NSNumberFormatter().apply {
    locale = NSLocale(localeIdentifier = "en_US_POSIX")
    numberStyle = NSNumberFormatterDecimalStyle
    usesGroupingSeparator = false
    minimumFractionDigits = places.toULong()
    maximumFractionDigits = places.toULong()
}.stringFromNumber(NSNumber(double = value)))

@OptIn(ExperimentalForeignApi::class)
private val nonLatinLetter = NSRegularExpression(pattern = """[\p{L}&&[^\p{Latin}]]""", options = 0u, error = null)

@OptIn(ExperimentalForeignApi::class)
internal actual fun containsNonLatinText(value: String): Boolean =
    nonLatinLetter.numberOfMatchesInString(value, options = 0u, range = NSMakeRange(0u, value.length.toULong())) > 0u
