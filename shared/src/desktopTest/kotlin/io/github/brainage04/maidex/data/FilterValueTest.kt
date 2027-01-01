package io.github.brainage04.maidex.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FilterValueTest {
    @Test
    fun `non-finite typed values are not filter limits`() {
        assertNull(parseFilterValue("NaN"))
        assertNull(parseFilterValue("Infinity"))
        assertNull(parseFilterValue("-Infinity"))
        assertNull(parseFilterValue(""))
        assertNull(parseFilterValue("not a number"))
    }

    @Test
    fun `finite typed values are parsed`() {
        assertEquals(14.5, parseFilterValue("14.5"))
        assertEquals(-1.0, parseFilterValue("-1"))
    }
}
