package io.github.brainage04.maidex.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

private const val TAG_PREFIX = "maidex"
private val UNSAFE_ID_CHARS = Regex("[^A-Za-z0-9_:+-]")
private val NON_ASCII = Regex("[^\\x00-\\x7F]")

/**
 * Stable automation id `maidex.<screen>.<role>[.<id>]`, exposed to UiAutomator as the resource id
 * (see `testTagsAsResourceId` in MainActivity). [id] is reduced to `[A-Za-z0-9_:+-]`: ASCII punctuation becomes `_`, every other character becomes `_u<hex>_`, so two
 * different labels never share an id.
 */
internal fun Modifier.uiTag(screen: String, role: String, id: String? = null): Modifier =
    testTag(uiTagId(screen, role, id))

internal fun uiTagId(screen: String, role: String, id: String? = null): String =
    if (id.isNullOrEmpty()) "$TAG_PREFIX.$screen.$role" else "$TAG_PREFIX.$screen.$role.${safeId(id)}"

/**
 * Publishes the test tags below this node as UiAutomator resource ids. Every Compose window needs it on its own root:
 * the activity root does not reach a DropdownMenu popup, an AlertDialog or a Dialog, which are separate windows.
 */
internal fun Modifier.exposeTags(): Modifier = semantics { testTagsAsResourceId = true }

private fun safeId(id: String): String =
    id.replace(NON_ASCII) { "_u" + it.value.single().code.toString(16) + "_" }.replace(UNSAFE_ID_CHARS, "_")
