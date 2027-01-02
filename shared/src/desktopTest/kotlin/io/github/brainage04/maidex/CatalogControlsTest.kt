package io.github.brainage04.maidex

import io.github.brainage04.maidex.data.ChartFilters
import io.github.brainage04.maidex.data.ClassBattleMetadata
import io.github.brainage04.maidex.data.ChartSort
import io.github.brainage04.maidex.data.ComboMedal
import io.github.brainage04.maidex.data.ConstantAvailability
import io.github.brainage04.maidex.data.Grade
import io.github.brainage04.maidex.data.NoteCounts
import io.github.brainage04.maidex.data.Regions
import io.github.brainage04.maidex.data.SongChart
import io.github.brainage04.maidex.data.SortOrder
import io.github.brainage04.maidex.data.SyncMedal
import io.github.brainage04.maidex.data.UserScore
import io.github.brainage04.maidex.data.builtInFilterPresets
import io.github.brainage04.maidex.ui.chihoIsCompleted
import io.github.brainage04.maidex.ui.classBattleClearedCount
import io.github.brainage04.maidex.ui.titleWithRomanization
import io.github.brainage04.maidex.ui.songIdentityTitle
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogControlsTest {
    private val knownLow = chart(1, "Known low", constant = 1.0)
    private val knownHigh = chart(2, "Known high", constant = 14.9)
    private val unknown = chart(3, "Unknown", constant = null, levelValue = 12.0)
    private val utage = chart(4, "UTAGE", constant = 0.0, type = "utage")
    private val charts = listOf(knownLow, knownHigh, unknown, utage)

    @Test
    fun `level sort supports both orders and uses effective levels`() {
        val withoutUtage = ChartFilters(showUtage = false)

        assertEquals(
            listOf("Known low", "Unknown", "Known high"),
            filterAndSort(charts, withoutUtage, ChartSort.LEVEL, SortOrder.ASCENDING, emptyMap())
                .map(SongChart::title),
        )
        assertEquals(
            listOf("Known high", "Unknown", "Known low"),
            filterAndSort(charts, withoutUtage, ChartSort.LEVEL, SortOrder.DESCENDING, emptyMap())
                .map(SongChart::title),
        )
    }

    @Test
    fun `DX score sort supports both orders and leaves unplayed charts last`() {
        val scores = mapOf(
            knownLow.chartKey to score(knownLow, 2_000),
            knownHigh.chartKey to score(knownHigh, 1_000),
        )
        val withoutUtage = ChartFilters(showUtage = false)

        assertEquals(
            listOf("Known high", "Known low", "Unknown"),
            filterAndSort(charts, withoutUtage, ChartSort.DX_SCORE, SortOrder.ASCENDING, scores)
                .map(SongChart::title),
        )
        assertEquals(
            listOf("Known low", "Known high", "Unknown"),
            filterAndSort(charts, withoutUtage, ChartSort.DX_SCORE, SortOrder.DESCENDING, scores)
                .map(SongChart::title),
        )
    }

    @Test
    fun `version filter falls back to song version for legacy charts`() {
        val legacy = chart(10, "Legacy", 13.0, songVersion = "Old", chartVersion = null)
        val reprint = chart(11, "Reprint", 13.0, songVersion = "Old", chartVersion = "New")

        assertEquals(
            listOf("Legacy"),
            filterAndSort(
                listOf(legacy, reprint),
                ChartFilters(versions = setOf("Old")),
                ChartSort.TITLE,
                SortOrder.ASCENDING,
                emptyMap(),
            ).map(SongChart::title),
        )
        assertEquals(
            listOf("Reprint"),
            filterAndSort(
                listOf(legacy, reprint),
                ChartFilters(versions = setOf("New")),
                ChartSort.TITLE,
                SortOrder.ASCENDING,
                emptyMap(),
            ).map(SongChart::title),
        )
    }

    @Test
    fun `UTAGE visibility toggle excludes every UTAGE chart`() {
        assertEquals(
            listOf("Known high", "Known low", "Unknown"),
            filterAndSort(
                charts,
                ChartFilters(showUtage = false),
                ChartSort.TITLE,
                SortOrder.ASCENDING,
                emptyMap(),
            ).map(SongChart::title),
        )
    }

    @Test
    fun `constant availability selects both known and unknown charts`() {
        fun titles(availability: ConstantAvailability) = filterAndSort(
            charts,
            ChartFilters(constantAvailability = availability),
            ChartSort.TITLE,
            SortOrder.ASCENDING,
            emptyMap(),
        ).map(SongChart::title)

        assertEquals(4, titles(ConstantAvailability.BOTH).size)
        assertEquals(listOf("Known high", "Known low", "UTAGE"), titles(ConstantAvailability.KNOWN))
        assertEquals(listOf("Unknown"), titles(ConstantAvailability.UNKNOWN))
    }

    @Test
    fun `title formatting shows SilentBlue romanisation without duplicating Latin titles`() {
        assertEquals(
            "零號車輛 (Linghao cheliang)",
            titleWithRomanization("零號車輛", "Linghao cheliang"),
        )
        assertEquals(
            "Daredevil Glaive",
            titleWithRomanization("Daredevil Glaive", "Daredevil Glaive"),
        )
        assertEquals("削除 (sakujo)", titleWithRomanization("削除", "sakujo"))
        assertEquals("(no title)", titleWithRomanization("\u3000", "(no title)"))
    }

    @Test
    fun `chart identity combines Japanese reading and quoted meaning`() {
        assertEquals(
            "零號車輛 (Linghao cheliang → \"Vehicle Number Zero\")",
            songIdentityTitle(
                original = "零號車輛",
                romanized = "Linghao cheliang",
                meaning = "Vehicle Number Zero",
            ),
        )
        assertEquals(
            "削除 (sakujo)",
            songIdentityTitle("削除", "sakujo", ""),
        )
        assertEquals(
            "Daredevil Glaive",
            songIdentityTitle("Daredevil Glaive", "Daredevil Glaive", "Daredevil Glaive"),
        )
    }

    @Test
    fun `unlock progress matches completed Chihos and current class`() {
        assertEquals(
            true,
            chihoIsCompleted(
                title = "トリコロちほー",
                romanized = "Tricolo Area",
                completedNames = setOf("トリコロちほー"),
            ),
        )
        assertEquals(
            true,
            chihoIsCompleted(
                title = "トリコロちほー",
                romanized = "Tricolo Area",
                completedNames = setOf("Tricolo Area"),
            ),
        )
        assertEquals(
            false,
            chihoIsCompleted(
                title = "トリコロちほー",
                romanized = "Tricolo Area",
                completedNames = setOf("ONGEKI Area 9"),
            ),
        )

        val currentMilestones = ClassBattleMetadata.byVersion.getValue("CiRCLE PLUS")
        assertEquals(5, classBattleClearedCount(currentMilestones, "S5"))
        assertEquals(5, classBattleClearedCount(currentMilestones, "S"))
        assertEquals(19, classBattleClearedCount(currentMilestones, "SSS1"))
        assertEquals(20, classBattleClearedCount(currentMilestones, "LEGEND"))
    }

    @Test
    fun `built in filter presets keep requested thresholds and sorting`() {
        val presets = builtInFilterPresets("CiRCLE PLUS").associateBy { it.name }

        assertEquals(
            setOf("CiRCLE PLUS"),
            presets.getValue("Latest version").filters.versions,
        )
        assertEquals(
            setOf(ComboMedal.AP, ComboMedal.AP_PLUS),
            presets.getValue("13 AP or above").filters.comboMedals,
        )
        assertEquals(13.0, presets.getValue("13 AP or above").filters.minLevel)
        assertEquals(13.6, presets.getValue("13+ AP or above").filters.minLevel)
        assertEquals(14.0, presets.getValue("14 AP or above").filters.minLevel)
        assertEquals(14.6, presets.getValue("14+ SSS+ or above").filters.minLevel)
        assertEquals(
            setOf(Grade.SSS_PLUS),
            presets.getValue("14+ SSS+ or above").filters.grades,
        )
        assertEquals(15.0, presets.getValue("15").filters.minLevel)
        assertEquals(15.0, presets.getValue("15").filters.maxLevel)
        assertEquals(
            ChartSort.ACHIEVEMENT,
            presets.getValue("15").sort,
        )
        assertEquals(
            SortOrder.DESCENDING,
            presets.getValue("15").sortOrder,
        )
    }

    private fun score(chart: SongChart, dxScore: Int) = UserScore(
        chartKey = chart.chartKey,
        achievement = 100.0,
        grade = Grade.SSS,
        comboMedal = ComboMedal.NONE,
        syncMedal = SyncMedal.NONE,
        dxScore = dxScore,
        maxDxScore = 3_000,
    )

    private fun chart(
        id: Long,
        title: String,
        constant: Double?,
        levelValue: Double? = constant,
        type: String = "dx",
        songVersion: String = "Version",
        chartVersion: String? = "Version",
    ) = SongChart(
        id = id,
        chartKey = title,
        sourceSongId = title,
        category = "maimai",
        title = title,
        titleRomanized = title,
        titleAliases = "",
        artist = "Artist",
        artistRomanized = "Artist",
        bpm = 120,
        imageUrl = "",
        songVersion = songVersion,
        releaseDate = "2026-01-01",
        comment = null,
        type = type,
        difficulty = "master",
        level = "12",
        levelValue = levelValue,
        constant = constant,
        noteDesigner = null,
        noteDesignerRomanized = "",
        noteCounts = NoteCounts(null, null, null, null, null, null),
        regions = Regions(jp = true, international = true, usa = false, china = false),
        chartVersion = chartVersion,
        isSpecial = type == "utage",
    )
}
