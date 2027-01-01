package io.github.brainage04.maidex.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FilterEncodingTest {
    @Test
    fun `filter encoding leaves out non-finite level limits`() {
        val encoded = encodeFilters(
            ChartFilters(minLevel = Double.NaN, maxLevel = Double.POSITIVE_INFINITY, minBpm = 120),
        )

        assertFalse(encoded.has("minLevel"))
        assertFalse(encoded.has("maxLevel"))
        assertEquals(120, encoded.getInt("minBpm"))

        val decoded = decodeFilters(encoded)
        assertNull(decoded.minLevel)
        assertNull(decoded.maxLevel)
        assertEquals(120, decoded.minBpm)
    }

    @Test
    fun `finite level limits round trip through preset JSON`() {
        val decoded = decodeFilters(encodeFilters(ChartFilters(minLevel = 14.5, maxLevel = 15.0)))

        assertEquals(14.5, decoded.minLevel!!, 0.0)
        assertEquals(15.0, decoded.maxLevel!!, 0.0)
    }
}
