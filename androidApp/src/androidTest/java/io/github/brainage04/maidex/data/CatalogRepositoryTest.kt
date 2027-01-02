package io.github.brainage04.maidex.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.brainage04.maidex.BuildConfig
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogRepositoryTest {
    @Test
    fun catalogSearchTextIncludesSongAndChartMetadata() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val charts = CatalogRepository(context).load().charts
        val chart = charts.single { it.noteDesigner == "BLaCK rOSE dIsEASe pATiENT" }

        assertTrue(chart.searchableText.contains(normalizeSearch(chart.title)))
        assertTrue(chart.searchableText.contains(normalizeSearch(chart.artist)))
        assertTrue(chart.searchableText.contains(normalizeSearch(chart.noteDesigner.orEmpty())))
    }

    @Test
    fun reinstallingTheBundleDropsThePreviousDownloadsValidator() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("catalog-update", Context.MODE_PRIVATE)
        val file = File(context.filesDir, "catalog-${BuildConfig.VERSION_CODE}.db")
        file.delete()
        prefs.edit().putString("source_etag", "previous-version").apply()
        val installed = CatalogRepository(context).load()
        assertTrue(installed.charts.isNotEmpty())
        assertFalse(prefs.contains("source_etag"))
    }

    @Test
    fun corruptMetadataInAnOtherwiseReadableDatabaseIsRepairedOffline() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = CatalogRepository(context)
        val file = File(context.filesDir, "catalog-${BuildConfig.VERSION_CODE}.db")
        file.delete()
        val bundled = repository.load()
        for (damage in listOf(
            "DELETE FROM metadata WHERE key = 'source_url'",
            "UPDATE metadata SET value = 'invalid' WHERE key = 'song_count'",
            "UPDATE metadata SET value = 'invalid' WHERE key = 'categories'",
        )) {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { it.execSQL(damage) }
            val repaired = repository.load()
            // lastCheckedAt belongs to the independent background poll, not the installed database.
            assertEquals(bundled.info.sourceUrl, repaired.info.sourceUrl)
            assertEquals(bundled.info.songCount, repaired.info.songCount)
            assertEquals(bundled.info.chartCount, repaired.info.chartCount)
            assertEquals(bundled.info.updateTime, repaired.info.updateTime)
            assertEquals(bundled.options.categories, repaired.options.categories)
            assertEquals(bundled.charts.size, repaired.charts.size)
        }
    }

    @Test
    fun damagedInstalledCatalogFallsBackToTheBundledDatabase() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val installed = java.io.File(
            context.filesDir,
            "catalog-${io.github.brainage04.maidex.BuildConfig.VERSION_CODE}.db",
        )
        installed.writeText("not a SQLite database ".repeat(64))

        val charts = CatalogRepository(context).load().charts

        assertTrue(charts.isNotEmpty())
    }
}
