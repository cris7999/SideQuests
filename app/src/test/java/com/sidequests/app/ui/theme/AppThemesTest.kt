package com.sidequests.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemesTest {

    @Test
    fun `all themes have unique non-blank display names and valid color schemes`() {
        val themes = AppThemeId.entries
        assertEquals(9, themes.size)
        assertEquals(AppThemeId.IOS_LIQUID, themes.first())
        assertEquals(themes.size, themes.map { it.displayName }.distinct().size)

        themes.forEach { theme ->
            assertTrue(theme.displayName.isNotBlank())
            val scheme = theme.toColorScheme()
            assertFalse(scheme.primary == scheme.background)
        }
    }

    @Test
    fun `includes both dark and light pastel or brown themes`() {
        assertTrue(AppThemeId.entries.any { it.isDark })
        assertTrue(AppThemeId.entries.any { !it.isDark })
        assertTrue(AppThemeId.entries.any { it.displayName.contains("Pastel") })
        assertTrue(AppThemeId.entries.any { it == AppThemeId.ESPRESSO_CREMA || it == AppThemeId.LATTE_ARENA })
    }
}
