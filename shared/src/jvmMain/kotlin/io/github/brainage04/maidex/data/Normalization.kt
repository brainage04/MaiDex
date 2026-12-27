package io.github.brainage04.maidex.data

import java.text.Normalizer

internal actual fun normalizeWidth(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFKC)
