package io.github.brainage04.maidex.data

import platform.Foundation.NSString
import platform.Foundation.precomposedStringWithCompatibilityMapping

internal actual fun normalizeWidth(value: String): String = (value as NSString).precomposedStringWithCompatibilityMapping
