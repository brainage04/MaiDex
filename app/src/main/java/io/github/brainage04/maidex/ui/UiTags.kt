package io.github.brainage04.maidex.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

private const val TAG_PREFIX = "maidex"
private val UNSAFE_ID_CHARS = Regex("[^A-Za-z0-9_:+-]")

/**
 * Stable automation id `maidex.<screen>.<role>[.<id>]`, exposed to UiAutomator as the resource id
 * (see `testTagsAsResourceId` in MainActivity). [id] is reduced to `[A-Za-z0-9_:+-]`.
 */
internal fun Modifier.uiTag(screen: String, role: String, id: String? = null): Modifier =
    testTag(uiTagId(screen, role, id))

internal fun uiTagId(screen: String, role: String, id: String? = null): String =
    if (id.isNullOrEmpty()) "$TAG_PREFIX.$screen.$role" else "$TAG_PREFIX.$screen.$role.${id.replace(UNSAFE_ID_CHARS, "_")}"
