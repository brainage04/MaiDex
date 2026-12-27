package io.github.brainage04.maidex.ui

import android.os.Bundle
import android.os.Parcel
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.work.Configuration
import androidx.work.WorkManager
import io.github.brainage04.maidex.MainActivity
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

private const val LOAD_TIMEOUT_MS = 60_000L
private const val NOTHING_FOUND = "0 songs\n0 charts"

/** Android closes an app in the background and starts it again, here on a phone turned sideways, with nothing but the state it saved. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class TypedTextTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var activity: ActivityController<MainActivity>

    @Before
    fun open() {
        if (!WorkManager.isInitialized()) WorkManager.initialize(RuntimeEnvironment.getApplication(), Configuration.Builder().build())
        activity = Robolectric.buildActivity(MainActivity::class.java).setup()
    }

    @After
    fun close() {
        activity.close()
    }

    private fun closeAndRestore() {
        val state = Bundle()
        activity.pause().stop().saveInstanceState(state).destroy()
        val parcel = Parcel.obtain()
        state.writeToParcel(parcel, 0)
        parcel.setDataPosition(0)
        val saved = parcel.readBundle(MainActivity::class.java.classLoader)
        parcel.recycle()
        RuntimeEnvironment.setQualifiers("w891dp-h411dp-land")
        activity = Robolectric.buildActivity(MainActivity::class.java).setup(saved)
    }

    private fun node(tag: String): SemanticsNodeInteraction {
        compose.waitUntil(LOAD_TIMEOUT_MS) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNodeWithTag(tag)
    }

    private fun scrollTo(tag: String): SemanticsNodeInteraction {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag(tag))
        return compose.onNodeWithTag(tag)
    }

    @Test
    fun theCatalogSearchComesBackAndStillFilters() {
        node("maidex.catalog.search").performTextInput("no such song")
        compose.waitUntil(LOAD_TIMEOUT_MS) { compose.onAllNodesWithText(NOTHING_FOUND).fetchSemanticsNodes().isNotEmpty() }
        closeAndRestore()
        node("maidex.catalog.search").assertTextContains("no such song")
        compose.waitUntil(LOAD_TIMEOUT_MS) { compose.onAllNodesWithText(NOTHING_FOUND).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun clearSearchUnderNoResultsEmptiesTheField() {
        node("maidex.catalog.search").performTextInput("no such song")
        node("maidex.catalog.empty-clear-search").performClick()
        compose.waitUntil(LOAD_TIMEOUT_MS) { compose.onAllNodesWithText(NOTHING_FOUND).fetchSemanticsNodes().isEmpty() }
        compose.onAllNodesWithText("no such song").assertCountEquals(0)
    }

    @Test
    fun halfSetFiltersComeBack() {
        node("maidex.catalog.filters").performClick()
        val typed = mapOf("artist" to "camellia", "range-min.Level___constant_range" to "13.", "range-max.BPM_range" to "200")
        for ((field, text) in typed) scrollTo("maidex.filters.$field").performTextInput(text)
        scrollTo("maidex.filters.chip.Type:DX").performClick()
        closeAndRestore()
        node("maidex.filters.apply")
        for ((field, text) in typed) scrollTo("maidex.filters.$field").assertTextContains(text)
        scrollTo("maidex.filters.chip.Type:DX").assertIsSelected()
    }

    @Test
    fun theSegaIdComesBackAndThePasswordDoesNot() {
        node("maidex.catalog.menu").performClick()
        node("maidex.drawer.account").performClick()
        node("maidex.account.auto-sign-in-switch").performClick()
        node("maidex.account.sega-id").performTextInput("orchard")
        node("maidex.account.sega-password").performTextInput("not-a-password")
        closeAndRestore()
        node("maidex.account.sega-id").assertTextContains("orchard")
        node("maidex.account.credentials-save").assertIsNotEnabled()
    }
}
