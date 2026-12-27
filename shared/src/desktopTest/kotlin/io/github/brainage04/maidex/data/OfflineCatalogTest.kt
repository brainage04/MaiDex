package io.github.brainage04.maidex.data

import io.github.brainage04.maidex.filterAndSort
import io.github.brainage04.maidex.resources.Res
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineCatalogTest {
    @Test
    fun bundledCatalogOpensAndFindsAnInternationalChart() = runBlocking {
        val catalog = loadOfflineCatalog()
        assertEquals(catalog.info.songCount, catalog.charts.distinctBy { it.sourceSongId }.size)
        val chart = filterAndSort(
            catalog.charts,
            ChartFilters(search = "pandora paradoxxx", difficulties = setOf("remaster"), regions = setOf("intl")),
            ChartSort.LEVEL,
            SortOrder.DESCENDING,
            emptyMap(),
        ).single()
        assertEquals("PANDORA PARADOXXX", chart.title)
        assertEquals("削除", chart.artist)
        assertEquals("15", chart.level)
        assertEquals(1165, chart.noteCounts.tap)
        assertTrue(chart.chartVersion in catalog.options.versions)
        val name = chart.imageUrl.substringAfterLast('/').removeSuffix(".png")
        assertTrue(Res.readBytes("files/jackets/$name.webp").isNotEmpty())
    }
}
