package io.github.brainage04.maidex.data

import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccountPublicationTest {
    private fun repository() = UserDataRepository(RuntimeEnvironment.getApplication())
    private val at = Instant.parse("2026-08-03T07:10:00Z").toEpochMilli()

    private fun profile(time: Long, count: Int) = PlayerProfile(
        name = "Player", officialRating = 16000, region = AccountRegion.INTERNATIONAL,
        currentVersionPlayCount = count, totalPlayCount = 1000 + count, importedAt = time,
        completedChihoNames = setOf("Area $count"), friendClass = "S$count",
        titleBackgroundUrl = "file:///title", ratingBaseUrl = "file:///rating", starIconUrl = "file:///star",
    )

    private fun circle(time: Long, points: Int) = CircleData(
        month = "2026-08", name = "Test Circle", code = "test", totalPoints = points, importedAt = time,
    )

    private fun full(count: Int) = ImportResult(
        profile(at, count), listOf(UserScore("chart-$count", 99.0, Grade.SS, ComboMedal.NONE, SyncMedal.NONE, 10, 20, at)),
        emptyList(), 0, circle(at, count),
    )

    @Test fun clearingAnAccountInvalidatesInFlightImportsTrackingAndStatusWrites() {
        val worker = repository()
        val version = worker.beginAccountRequest()
        val app = repository()
        app.clear()
        assertThrows(CancellationException::class.java) { worker.saveImport(full(1), version) }
        assertThrows(CancellationException::class.java) { worker.saveTrackingSnapshot(profile(at, 1), circle(at, 1), version) }
        assertThrows(CancellationException::class.java) { worker.recordTrackingFailure(version, "obsolete") }
        assertNull(app.loadProfile())
        assertTrue(app.loadScores().isEmpty())
        assertTrue(app.loadCircleHistory().isEmpty())
        assertEquals(TrackingSettings(), app.loadTrackingSettings())
        app.saveImport(full(2), app.beginAccountRequest())
        assertEquals(setOf("chart-2"), repository().loadScores().keys)
    }

    @Test fun lateFullImportCannotRevertANewerScoreSet() {
        val old = repository()
        val late = old.beginAccountRequest()
        val current = repository()
        current.saveImport(full(2), current.beginAccountRequest())
        assertThrows(CancellationException::class.java) { old.saveImport(full(1), late) }
        assertEquals(setOf("chart-2"), old.loadScores().keys)
        assertEquals(2, old.loadProfile()?.currentVersionPlayCount)
    }

    @Test fun olderTrackingPreservesNewerDailyAndMonthlyValuesButCanFillAMissingDay() {
        val tracker = repository()
        val newer = repository()
        val old = tracker.beginAccountRequest()
        newer.saveTrackingSnapshot(profile(at, 3), circle(at, 300), newer.beginAccountRequest())
        tracker.saveTrackingSnapshot(profile(at - 1, 2), circle(at - 1, 200), old)
        val yesterday = at - 86_400_000
        tracker.saveTrackingSnapshot(profile(yesterday, 1), circle(yesterday, 100), tracker.beginAccountRequest())
        val loaded = repository()
        assertEquals(listOf(100, 300), loaded.loadCircleSnapshots().map { it.circle.totalPoints })
        assertEquals(300, loaded.loadCircleHistory().single().totalPoints)
        assertEquals(listOf(1, 3), loaded.loadPlayCountSnapshots().map { it.currentVersionPlayCount })
        val latest = requireNotNull(loaded.loadProfile())
        assertEquals(3, latest.currentVersionPlayCount)
        assertEquals("S3", latest.friendClass)
        assertEquals(setOf("Area 1", "Area 2", "Area 3"), latest.completedChihoNames)
    }

    @Test fun switchingRegionsDoesNotInheritProgressFromTheOtherProfile() {
        val app = repository()
        app.saveImport(full(1), app.beginAccountRequest())
        val japan = profile(at + 1, 2).copy(region = AccountRegion.JAPAN, friendClass = "")
        app.saveImport(full(2).copy(profile = japan), app.beginAccountRequest())
        assertEquals(japan, repository().loadProfile())
    }
}
