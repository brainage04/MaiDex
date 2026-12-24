package io.github.brainage04.maidex.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiTagsTest {
    private val tagPattern = Regex("^maidex\\.[a-z0-9_-]+\\.[a-z0-9_-]+(\\.[A-Za-z0-9_:+-]+)*$")

    @Test
    fun `tag without an id is screen and role`() {
        assertEquals("maidex.catalog.menu", uiTagId("catalog", "menu"))
        assertEquals("maidex.catalog.menu", uiTagId("catalog", "menu", ""))
    }

    @Test
    fun `ids with spaces and separators stay inside the automation id alphabet`() {
        val id = uiTagId("filters", "chip", "Our Fighting|dx|master")
        assertEquals("maidex.filters.chip.Our_Fighting_dx_master", id)
        assertTrue(tagPattern.matches(id))
    }

    @Test
    fun `different non-ASCII labels never share an id`() {
        val a = uiTagId("filters", "chip", "Version:舞")
        val b = uiTagId("filters", "chip", "Version:華")
        assertNotEquals(a, b)
        assertEquals("maidex.filters.chip.Version:_u821e_", a)
        assertTrue(tagPattern.matches(a))
    }
}
