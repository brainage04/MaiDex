package io.github.brainage04.maidex.data

data class CatalogSnapshot(
    val charts: List<SongChart>,
    val options: FilterOptions,
    val info: CatalogInfo,
) {
    val newVersions = options.versions.take(2).toSet()
}

interface ChartRow {
    fun getString(index: Int): String
    fun getLong(index: Int): Long
    fun getInt(index: Int): Int
    fun nullableString(index: Int): String?
    fun nullableInt(index: Int): Int?
    fun nullableDouble(index: Int): Double?
}

class ChartReader {
    private val songSearchMetadata = HashMap<String, SongSearchMetadata>(2_048)
    private val designerSearchableTexts = HashMap<String, String>(256)

    fun read(row: ChartRow): SongChart = with(row) {
        val sourceSongId = getString(2)
        val songVersion = getString(11)
        val title = getString(4)
        val titleRomanized = getString(5)
        val titleAliases = getString(6)
        val artist = getString(7)
        val artistRomanized = getString(8)
        val noteDesigner = nullableString(19)
        val noteDesignerRomanized = getString(20)
        val songSearch = songSearchMetadata.getOrPut(sourceSongId) {
            SongSearchMetadata(
                searchableText = normalizeSearch(
                    listOf(
                        title,
                        titleRomanized,
                        titleAliases.replace('\u001e', ' '),
                        artist,
                        artistRomanized,
                    ).joinToString(" "),
                ),
                artistSearchText = normalizeSearch("$artist $artistRomanized"),
                titleSortKey = title.lowercase(),
            )
        }
        val designerSearchableText =
            if (noteDesigner.isNullOrBlank() && noteDesignerRomanized.isBlank()) {
                ""
            } else {
                val designerKey = "${noteDesigner.orEmpty()}\u001f$noteDesignerRomanized"
                designerSearchableTexts.getOrPut(designerKey) {
                    normalizeSearch("${noteDesigner.orEmpty()} $noteDesignerRomanized")
                }
            }

        SongChart(
            id = getLong(0),
            chartKey = getString(1),
            sourceSongId = sourceSongId,
            category = getString(3),
            title = title,
            titleRomanized = titleRomanized,
            titleAliases = titleAliases,
            artist = artist,
            artistRomanized = artistRomanized,
            bpm = nullableInt(9),
            imageUrl = getString(10),
            songVersion = songVersion,
            releaseDate = nullableString(12),
            comment = nullableString(13),
            type = getString(14),
            difficulty = getString(15),
            level = nullableString(16),
            levelValue = nullableDouble(17),
            constant = nullableDouble(18),
            noteDesigner = noteDesigner,
            noteDesignerRomanized = noteDesignerRomanized,
            noteCounts = NoteCounts(
                tap = nullableInt(21),
                hold = nullableInt(22),
                slide = nullableInt(23),
                touch = nullableInt(24),
                breakNotes = nullableInt(25),
                total = nullableInt(26),
            ),
            regions = Regions(
                jp = getInt(27) == 1,
                international = getInt(28) == 1,
                usa = getInt(29) == 1,
                china = getInt(30) == 1,
            ),
            chartVersion = nullableString(31)?.takeIf(String::isNotBlank)
                ?: songVersion.takeIf(String::isNotBlank),
            isSpecial = getInt(32) == 1,
            unlockInfo = UnlockMetadata.forSong(sourceSongId),
            searchableText = songSearch.searchableText + designerSearchableText,
            artistSearchText = songSearch.artistSearchText,
            designerSearchText = designerSearchableText,
            titleSortKey = songSearch.titleSortKey,
        )
    }

    companion object {
        val sql = """
            SELECT
                c.id, c.chart_key, s.source_id, s.category, s.title, s.title_romanized,
                s.title_aliases, s.artist, s.artist_romanized, s.bpm, s.image_url,
                s.version, s.release_date, s.comment, c.type, c.difficulty, c.level,
                c.level_value, c.internal_level, c.note_designer,
                c.note_designer_romanized, c.tap_count, c.hold_count, c.slide_count,
                c.touch_count, c.break_count, c.total_count, c.region_jp,
                c.region_intl, c.region_usa, c.region_cn, c.version, c.is_special
            FROM charts c
            JOIN songs s ON s.id = c.song_id
        """.trimIndent()
    }
}

private data class SongSearchMetadata(
    val searchableText: String,
    val artistSearchText: String,
    val titleSortKey: String,
)
