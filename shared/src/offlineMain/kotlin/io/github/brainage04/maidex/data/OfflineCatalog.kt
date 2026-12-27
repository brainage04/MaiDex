package io.github.brainage04.maidex.data

import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal expect suspend fun <T> withCatalogFile(read: (String) -> T): T

internal suspend fun loadOfflineCatalog(): CatalogSnapshot = withContext(Dispatchers.Default) {
    withCatalogFile { path ->
        BundledSQLiteDriver().open(path, SQLITE_OPEN_READONLY).use { db ->
            val metadata = db.prepare("SELECT key, value FROM metadata").use { rows ->
                buildMap { while (rows.step()) put(rows.getText(0), rows.getText(1)) }
            }
            fun options(key: String, field: String) = Json.parseToJsonElement(metadata.getValue(key))
                .jsonArray.map { it.jsonObject.getValue(field).jsonPrimitive.content }
            val info = CatalogInfo(
                updateTime = metadata.getValue("catalog_update_time"),
                songCount = metadata.getValue("song_count").toInt(),
                chartCount = metadata.getValue("chart_count").toInt(),
                sourceUrl = metadata.getValue("source_url"),
            )
            val charts = db.prepare(ChartReader.sql).use { rows ->
                val reader = ChartReader()
                val row = OfflineRow(rows)
                buildList(info.chartCount) { while (rows.step()) add(reader.read(row)) }
            }
            check(charts.isNotEmpty() && charts.size == info.chartCount) { "Incomplete bundled catalog" }
            CatalogSnapshot(
                charts,
                FilterOptions(
                    categories = options("categories", "category"),
                    versions = options("versions", "version").asReversed(),
                    difficulties = options("difficulties", "difficulty"),
                    types = options("types", "type"),
                    regions = options("regions", "region"),
                ),
                info,
            )
        }
    }
}

private class OfflineRow(private val rows: SQLiteStatement) : ChartRow {
    override fun getString(index: Int) = rows.getText(index)
    override fun getLong(index: Int) = rows.getLong(index)
    override fun getInt(index: Int) = rows.getLong(index).toInt()
    override fun nullableString(index: Int) = if (rows.isNull(index)) null else getString(index)
    override fun nullableInt(index: Int) = if (rows.isNull(index)) null else getInt(index)
    override fun nullableDouble(index: Int) = if (rows.isNull(index)) null else rows.getDouble(index)
}
