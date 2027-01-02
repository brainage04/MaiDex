package io.github.brainage04.maidex

import io.github.brainage04.maidex.data.CatalogInfo
import io.github.brainage04.maidex.data.CatalogSnapshot
import io.github.brainage04.maidex.data.ChartFilters
import io.github.brainage04.maidex.data.ChartSort
import io.github.brainage04.maidex.data.FilterOptions
import io.github.brainage04.maidex.data.FilterPreset
import io.github.brainage04.maidex.data.SortOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CatalogControllerTest {
    @Test
    fun `a retry does not start a second catalog load while the first is still running`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        var loads = 0
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = CatalogController(
                scope = scope,
                load = {
                    loads += 1
                    gate.await()
                    CatalogSnapshot(emptyList(), FilterOptions(), CatalogInfo("", 0, 0, ""))
                },
            )
            assertEquals(1, loads)

            controller.loadCatalog()
            assertEquals(1, loads)

            gate.complete(Unit)
            val loaded = withTimeout(5_000) { controller.uiState.first { it.info != null } }
            assertNotNull(loaded.info)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `overlapping preset saves and deletes run in call order and keep their selection`() = runBlocking {
        val store = GatedPresetStore(gateName = "First")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = CatalogController(
                scope = scope,
                presets = store,
                load = { CatalogSnapshot(emptyList(), FilterOptions(), CatalogInfo("", 0, 0, "")) },
            )
            val categories = mutableSetOf("maimai")
            controller.saveFilterPreset(
                "First",
                ChartFilters(search = "not saved", categories = categories),
                ChartSort.TITLE,
                SortOrder.ASCENDING,
            )
            withTimeout(5_000) { store.firstEntered.await() }
            val firstPreset = requireNotNull(store.firstPreset)
            categories += "changed after save"

            controller.saveFilterPreset(
                "Second",
                ChartFilters(search = "other", difficulties = setOf("master")),
                ChartSort.BPM,
                SortOrder.DESCENDING,
            )
            controller.deleteFilterPreset(firstPreset.id)
            controller.saveFilterPreset(
                "Third",
                ChartFilters(minLevel = 13.0),
                ChartSort.LEVEL,
                SortOrder.DESCENDING,
            )

            assertEquals(listOf("save:First"), store.calls)
            store.gate.complete(Unit)
            val presets = withTimeout(5_000) {
                controller.filterPresets.first { presets -> presets.any { it.name == "Third" } }
            }

            assertEquals(
                listOf("save:First", "save:Second", "delete:${firstPreset.id}", "save:Third"),
                store.calls,
            )
            assertEquals(setOf("maimai"), firstPreset.filters.categories)
            assertEquals("", firstPreset.filters.search)
            assertEquals(
                listOf("Second", "Third"),
                presets.filterNot { it.isBuiltIn }.map { it.name },
            )
        } finally {
            scope.cancel()
        }
    }
}

private class GatedPresetStore(private val gateName: String) : PresetStore {
    val calls = mutableListOf<String>()
    val firstEntered = CompletableDeferred<Unit>()
    val gate = CompletableDeferred<Unit>()
    var firstPreset: FilterPreset? = null
    private var stored = listOf<FilterPreset>()

    override suspend fun save(preset: FilterPreset): List<FilterPreset> {
        calls += "save:${preset.name}"
        if (preset.name == gateName) {
            firstPreset = preset
            firstEntered.complete(Unit)
            gate.await()
        }
        stored = stored.filterNot { it.id == preset.id } + preset.copy(isBuiltIn = false)
        return stored
    }

    override suspend fun delete(id: String): List<FilterPreset> {
        calls += "delete:$id"
        stored = stored.filterNot { it.id == id }
        return stored
    }
}
