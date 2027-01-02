package io.github.brainage04.maidex.ui

import io.github.brainage04.maidex.data.AccountRegion
import io.github.brainage04.maidex.data.ClassBattleMetadata
import io.github.brainage04.maidex.data.DanCourse
import io.github.brainage04.maidex.data.DanCourseMetadata
import io.github.brainage04.maidex.data.SongChart
import io.github.brainage04.maidex.data.UnlockGuideEntry
import io.github.brainage04.maidex.data.UserScore
import io.github.brainage04.maidex.data.normalizeLevelKey
import io.github.brainage04.maidex.data.normalizeSearch

/**
 * Chiho and Class Battle entries whose title, romanised title, unlock songs (original or romanised)
 * or Class Battle boss songs contain [query]. Matching uses the catalog's [normalizeSearch], so case,
 * width and punctuation are ignored the same way as in the catalog search.
 */
internal fun filterUnlockGuideEntries(
    entries: List<UnlockGuideEntry>,
    query: String,
    romanizedTitles: Map<String, String>,
): List<UnlockGuideEntry> {
    val normalized = normalizeSearch(query)
    if (normalized.isEmpty()) return entries
    return entries.filter { entry ->
        val milestones = ClassBattleMetadata.byVersion[entry.title].orEmpty()
        val haystack = buildList {
            add(entry.title)
            add(entry.titleRomanized)
            entry.songs.forEach { song ->
                add(song.title)
                add(romanizedTitles.guideRomanization(song.title))
            }
            milestones.forEach { milestone ->
                add(milestone.songTitle)
                add(romanizedTitles.guideRomanization(milestone.songTitle))
            }
        }
        haystack.any { normalizeSearch(it).contains(normalized) }
    }
}

/**
 * Dan courses (already limited to one version) whose name, English name or tracks for [region]
 * contain [query]. Track titles are matched in their original and romanised forms.
 */
internal fun filterDanCourses(
    courses: List<DanCourse>,
    query: String,
    region: AccountRegion,
    chartLookup: Map<String, SongChart>,
): List<DanCourse> {
    val normalized = normalizeSearch(query)
    if (normalized.isEmpty()) return courses
    return courses.filter { course ->
        val haystack = buildList {
            add(course.name)
            add(course.nameEnglish)
            course.tracks.indices.forEach { index ->
                val track = course.track(index, region)
                add(track.title)
                add(chartLookup[DanCourseMetadata.chartKey(track)]?.titleRomanized.orEmpty())
            }
        }
        haystack.any { normalizeSearch(it).contains(normalized) }
    }
}

/**
 * The chart a guide song row opens: the player's best-scored chart of that song, otherwise its
 * MASTER chart (DX before standard), otherwise its hardest chart. Null when the catalog lacks the song.
 */
internal fun guideSongChart(
    songTitle: String,
    charts: List<SongChart>,
    scores: Map<String, UserScore>,
    level: String? = null,
): SongChart? {
    val songCharts = charts.filter { it.sourceSongId == songTitle || it.title == songTitle }.ifEmpty {
        val key = guideSongKey(songTitle)
        val type = guideChartType(songTitle)
        charts.filter { chart ->
            (type == null || chart.type == type) && key in guideSongKeys(chart)
        }
    }
    if (songCharts.isEmpty()) return null
    if (level != null) {
        val requestedLevel = normalizeLevelKey(level)
        songCharts
            .filter { chart -> chart.level?.let { normalizeLevelKey(it) } == requestedLevel }
            .maxWithOrNull(compareBy({ scores[it.chartKey]?.achievement ?: -1.0 }, { it.type == "dx" }))
            ?.let { return it }
    }
    songCharts
        .filter { scores[it.chartKey] != null }
        .maxByOrNull { scores.getValue(it.chartKey).achievement }
        ?.let { return it }
    return songCharts
        .filter { it.difficulty == "master" }
        .maxByOrNull { if (it.type == "dx") 1 else 0 }
        ?: songCharts.maxByOrNull { it.effectiveLevel ?: 0.0 }
}

/** The charts [guideSongChart] can pick from for a guide title, found without walking the whole catalog. */
internal class GuideChartIndex(charts: List<SongChart>) {
    private val chartsByKey: Map<String, List<SongChart>> = buildMap<String, MutableList<SongChart>> {
        charts.forEach { chart -> guideSongKeys(chart).forEach { getOrPut(it) { mutableListOf() }.add(chart) } }
    }

    operator fun get(songTitle: String): List<SongChart> =
        setOf(normalizeSearch(songTitle), guideSongKey(songTitle)).flatMap { chartsByKey[it].orEmpty() }.distinct()
}

/** A guide names the chart type of a boss song that has both, as in "Grip & Break down !! (STD)". */
private val chartTypeSuffix = Regex("""\s*[（(]\s*(STD|DX)\s*[)）]\s*$""", RegexOption.IGNORE_CASE)

internal fun Map<String, String>.guideRomanization(title: String): String =
    this[title] ?: this[title.replace(chartTypeSuffix, "")].orEmpty()

/** The guide can still open a related chart when the historical level no longer exists. Its score is not the boss's. */
internal fun milestoneScore(chart: SongChart?, level: String, scores: Map<String, UserScore>): UserScore? {
    val chartLevel = chart?.level ?: return null
    return if (normalizeLevelKey(chartLevel) == normalizeLevelKey(level)) scores[chart.chartKey] else null
}

private fun guideChartType(songTitle: String): String? =
    chartTypeSuffix.find(songTitle)?.groupValues?.get(1)?.lowercase()

private fun guideSongKey(songTitle: String): String = normalizeSearch(songTitle.replace(chartTypeSuffix, ""))

private fun guideSongKeys(chart: SongChart): Set<String> =
    setOf(normalizeSearch(chart.sourceSongId), normalizeSearch(chart.title)).filterTo(mutableSetOf()) { it.isNotEmpty() }
