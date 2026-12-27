package com.enzo.liquidglass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassThemeTest {

    @Test
    fun `default theme is SLATE matching reference screenshot`() {
        assertEquals(GlassThemeId.SLATE, GlassThemeId.fromKey(null))
        assertEquals(GlassThemeId.SLATE, GlassThemeId.fromKey("unknown"))
    }

    @Test
    fun `theme next cycles through all themes`() {
        var current = GlassThemeId.SLATE
        val visited = mutableSetOf<GlassThemeId>()
        repeat(GlassThemeId.entries.size) {
            visited.add(current)
            current = current.next()
        }
        assertEquals(GlassThemeId.entries.toSet(), visited)
        assertEquals(GlassThemeId.SLATE, current)
    }

    @Test
    fun `all palettes have valid border gradient arrays`() {
        for (theme in GlassThemeId.entries) {
            for (clarity in GlassClarity.entries) {
                val p = GlassPreferences.paletteFor(theme, clarity)
                assertTrue(p.panelBorderColors.size >= 2)
                assertTrue(p.pillBorderColors.size >= 2)
            }
        }
        assertFalse(GlassPreferences.paletteFor(GlassThemeId.SLATE).isLight)
        assertTrue(GlassPreferences.paletteFor(GlassThemeId.FROST).isLight)
    }

    @Test
    fun `one hand mode cycles cleanly`() {
        assertEquals(OneHandMode.LEFT, OneHandMode.OFF.next())
        assertEquals(OneHandMode.RIGHT, OneHandMode.LEFT.next())
        assertEquals(OneHandMode.OFF, OneHandMode.RIGHT.next())
    }
}
