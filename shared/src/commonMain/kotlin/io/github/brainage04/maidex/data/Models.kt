package io.github.brainage04.maidex.data

internal expect fun normalizeWidth(value: String): String

data class NoteCounts(
    val tap: Int?,
    val hold: Int?,
    val slide: Int?,
    val touch: Int?,
    val breakNotes: Int?,
    val total: Int?,
)

data class Regions(
    val jp: Boolean,
    val international: Boolean,
    val usa: Boolean,
    val china: Boolean,
) {
    fun codes(): Set<String> = buildSet {
        if (jp) add("jp")
        if (international) add("intl")
        if (usa) add("usa")
        if (china) add("cn")
    }

    fun matchesAny(selected: Set<String>): Boolean =
        (jp && "jp" in selected) ||
            (international && "intl" in selected) ||
            (usa && "usa" in selected) ||
            (china && "cn" in selected)
}
enum class UnlockGuideSection(val label: String) {
    CHIHOS("Chihos"),
    CLASS_BATTLES("Class battles"),
}

data class UnlockGuideSong(
    val title: String,
    val requirement: String = "",
)

data class UnlockGuideEntry(
    val id: String,
    val section: UnlockGuideSection,
    val title: String,
    val titleRomanized: String = "",
    val subtitle: String,
    val songs: List<UnlockGuideSong>,
    val sourceUrl: String,
)

data class ClassBattleMilestone(
    val className: String,
    val songTitle: String,
    val level: String,
    val opponentStrength: String,
)

data class SongUnlockInfo(
    val label: String,
    val summary: String,
    val details: String,
    val sourceUrl: String,
    val guideEntryId: String? = null,
)


data class SongChart(
    val id: Long,
    val chartKey: String,
    val sourceSongId: String,
    val category: String,
    val title: String,
    val titleRomanized: String,
    val titleAliases: String,
    val artist: String,
    val artistRomanized: String,
    val bpm: Int?,
    val imageUrl: String,
    val songVersion: String,
    val releaseDate: String?,
    val comment: String?,
    val type: String,
    val difficulty: String,
    val level: String?,
    val levelValue: Double?,
    val constant: Double?,
    val noteDesigner: String?,
    val noteDesignerRomanized: String,
    val noteCounts: NoteCounts,
    val regions: Regions,
    val chartVersion: String?,
    val isSpecial: Boolean,
    val unlockInfo: List<SongUnlockInfo> = emptyList(),
    val searchableText: String = normalizeSearch(
        listOf(
            title,
            titleRomanized,
            titleAliases.replace('\u001e', ' '),
            artist,
            artistRomanized,
            noteDesigner.orEmpty(),
            noteDesignerRomanized,
        ).joinToString(" "),
    ),
    val artistSearchText: String = normalizeSearch("$artist $artistRomanized"),
    val designerSearchText: String =
        normalizeSearch("${noteDesigner.orEmpty()} $noteDesignerRomanized"),
    val titleSortKey: String = title.lowercase(),
) {

    val displayType: String
        get() = when (type) {
            "dx" -> "DX"
            "std" -> "STD"
            "utage" -> "宴"
            else -> type.uppercase()
        }

    val displayDifficulty: String
        get() = when (difficulty) {
            "basic" -> "BASIC"
            "advanced" -> "ADVANCED"
            "expert" -> "EXPERT"
            "master" -> "MASTER"
            "remaster" -> "Re:MASTER"
            else -> difficulty.uppercase()
        }

    val effectiveLevel: Double?
        get() = constant ?: levelValue

    /** Older charts have no per-chart version and were introduced with their song's version. */
    val effectiveChartVersion: String?
        get() = chartVersion?.takeIf(String::isNotBlank) ?: songVersion.takeIf(String::isNotBlank)

    val titleMeaning: String
        get() = TitleMeaningMetadata.forSong(sourceSongId)
}

data class FilterOptions(
    val categories: List<String> = emptyList(),
    val versions: List<String> = emptyList(),
    val difficulties: List<String> = emptyList(),
    val types: List<String> = emptyList(),
    val regions: List<String> = listOf("jp", "intl", "usa", "cn"),
)

/** A level or constant typed into a filter field; NaN and infinities are not filter values. */
internal fun parseFilterValue(text: String): Double? =
    text.toDoubleOrNull()?.takeIf(Double::isFinite)

/** Level keys distinguish 13 from 13+ and 13? while ignoring width and whitespace. */
internal fun normalizeLevelKey(level: String): String =
    normalizeWidth(level).filterNot(Char::isWhitespace).lowercase()

data class ChartFilters(
    val search: String = "",
    val artist: String = "",
    val noteDesigner: String = "",
    val categories: Set<String> = emptySet(),
    val difficulties: Set<String> = emptySet(),
    val versions: Set<String> = emptySet(),
    val types: Set<String> = emptySet(),
    val showUtage: Boolean = true,
    val regions: Set<String> = emptySet(),
    val minLevel: Double? = null,
    val maxLevel: Double? = null,
    val minBpm: Int? = null,
    val maxBpm: Int? = null,
    val constantAvailability: ConstantAvailability = ConstantAvailability.BOTH,
    val grades: Set<Grade> = emptySet(),
    val comboMedals: Set<ComboMedal> = emptySet(),
    val syncMedals: Set<SyncMedal> = emptySet(),
    val scoredOnly: Boolean = false,
) {
    val activeCount: Int
        get() = listOf(
            artist.isNotBlank(),
            noteDesigner.isNotBlank(),
            categories.isNotEmpty(),
            difficulties.isNotEmpty(),
            versions.isNotEmpty(),
            types.isNotEmpty(),
            !showUtage,
            regions.isNotEmpty(),
            minLevel != null,
            maxLevel != null,
            minBpm != null,
            maxBpm != null,
            constantAvailability != ConstantAvailability.BOTH,
            grades.isNotEmpty(),
            comboMedals.isNotEmpty(),
            syncMedals.isNotEmpty(),
            scoredOnly,
        ).count { it }
}

enum class ConstantAvailability(val label: String) {
    BOTH("Both"),
    KNOWN("Known constants only"),
    UNKNOWN("Unknown constants only"),
}

enum class ChartSort(val label: String) {
    LEVEL("Level"),
    TITLE("Title"),
    RATING("Rating"),
    ACHIEVEMENT("Achievement"),
    GRADE("Rank"),
    DX_SCORE("DX score"),
    RELEASE("Release"),
    BPM("BPM"),
}

enum class SortOrder(val label: String) {
    ASCENDING("Ascending"),
    DESCENDING("Descending"),
}

data class FilterPreset(
    val id: String,
    val name: String,
    val filters: ChartFilters,
    val sort: ChartSort,
    val sortOrder: SortOrder,
    val isBuiltIn: Boolean = false,
)

fun builtInFilterPresets(latestVersion: String?): List<FilterPreset> = listOf(
    FilterPreset(
        id = "latest-version",
        name = "Latest version",
        filters = ChartFilters(versions = latestVersion?.let(::setOf).orEmpty()),
        sort = ChartSort.RELEASE,
        sortOrder = SortOrder.DESCENDING,
        isBuiltIn = true,
    ),
    FilterPreset(
        id = "level-13-ap",
        name = "13 AP or above",
        filters = ChartFilters(
            minLevel = 13.0,
            comboMedals = setOf(ComboMedal.AP, ComboMedal.AP_PLUS),
        ),
        sort = ChartSort.ACHIEVEMENT,
        sortOrder = SortOrder.DESCENDING,
        isBuiltIn = true,
    ),
    FilterPreset(
        id = "level-13-plus-ap",
        name = "13+ AP or above",
        filters = ChartFilters(
            minLevel = 13.6,
            comboMedals = setOf(ComboMedal.AP, ComboMedal.AP_PLUS),
        ),
        sort = ChartSort.ACHIEVEMENT,
        sortOrder = SortOrder.DESCENDING,
        isBuiltIn = true,
    ),
    FilterPreset(
        id = "level-14-ap",
        name = "14 AP or above",
        filters = ChartFilters(
            minLevel = 14.0,
            comboMedals = setOf(ComboMedal.AP, ComboMedal.AP_PLUS),
        ),
        sort = ChartSort.ACHIEVEMENT,
        sortOrder = SortOrder.DESCENDING,
        isBuiltIn = true,
    ),
    FilterPreset(
        id = "level-14-plus-sss-plus",
        name = "14+ SSS+ or above",
        filters = ChartFilters(
            minLevel = 14.6,
            grades = setOf(Grade.SSS_PLUS),
        ),
        sort = ChartSort.ACHIEVEMENT,
        sortOrder = SortOrder.DESCENDING,
        isBuiltIn = true,
    ),
    FilterPreset(
        id = "level-15",
        name = "15",
        filters = ChartFilters(minLevel = 15.0, maxLevel = 15.0),
        sort = ChartSort.ACHIEVEMENT,
        sortOrder = SortOrder.DESCENDING,
        isBuiltIn = true,
    ),
)

data class CatalogInfo(
    val updateTime: String,
    val songCount: Int,
    val chartCount: Int,
    val sourceUrl: String,
    val lastCheckedAt: Long = 0L,
)

private fun Char.isIgnoredInSearch(): Boolean =
    this in '!'..'/' ||
        this in ':'..'@' ||
        this in '['..'`' ||
        this in '{'..'~' ||
        when (category) {
            CharCategory.SPACE_SEPARATOR,
            CharCategory.LINE_SEPARATOR,
            CharCategory.PARAGRAPH_SEPARATOR,
            -> true
            else -> false
        }

fun normalizeSearch(value: String): String {
    val normalized = normalizeWidth(value)
        .lowercase()
    return buildString(normalized.length) {
        normalized.forEach { character ->
            if (!character.isIgnoredInSearch()) append(character)
        }
    }
}
