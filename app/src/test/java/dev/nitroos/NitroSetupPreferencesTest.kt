package dev.nitroos

import org.junit.Assert.assertEquals
import org.junit.Test

class NitroSetupPreferencesTest {
    @Test
    fun unknownLayoutFallsBackToBalanced() {
        assertEquals(NitroSetupPreferences.LAYOUT_BALANCED, NitroSetupPreferences.normalizeLayout("Unexpected"))
        assertEquals(NitroSetupPreferences.LAYOUT_BALANCED, NitroSetupPreferences.normalizeLayout(null))
    }

    @Test
    fun themeNormalizesSupportedOverridesAndFallsBackToSystem() {
        assertEquals(NitroSetupPreferences.THEME_SYSTEM, NitroSetupPreferences.normalizeTheme(null))
        assertEquals(NitroSetupPreferences.THEME_SYSTEM, NitroSetupPreferences.normalizeTheme("Sepia"))
        assertEquals(NitroSetupPreferences.THEME_LIGHT, NitroSetupPreferences.normalizeTheme("Light"))
        assertEquals(NitroSetupPreferences.THEME_DARK, NitroSetupPreferences.normalizeTheme("Dark"))
    }

    @Test
    fun iconStyleNormalizesToAdaptiveUnlessCircular() {
        assertEquals(NitroSetupPreferences.ICON_ADAPTIVE, NitroSetupPreferences.normalizeIconStyle(null))
        assertEquals(NitroSetupPreferences.ICON_ADAPTIVE, NitroSetupPreferences.normalizeIconStyle("Original"))
        assertEquals(NitroSetupPreferences.ICON_CIRCULAR, NitroSetupPreferences.normalizeIconStyle("Circular"))
    }

    @Test
    fun offeredChoicesMatchSupportedValues() {
        assertEquals(
            listOf(NitroSetupPreferences.THEME_SYSTEM, NitroSetupPreferences.THEME_LIGHT, NitroSetupPreferences.THEME_DARK),
            NitroSetupPreferences.themes
        )
        assertEquals(
            listOf(NitroSetupPreferences.LAYOUT_MINIMAL, NitroSetupPreferences.LAYOUT_BALANCED, NitroSetupPreferences.LAYOUT_DENSE),
            NitroSetupPreferences.layouts
        )
        assertEquals(
            listOf(NitroSetupPreferences.ICON_ADAPTIVE, NitroSetupPreferences.ICON_CIRCULAR),
            NitroSetupPreferences.iconStyles
        )
    }

    @Test
    fun balancedLayoutAdaptsToWidth() {
        assertEquals(3, NitroSetupPreferences.columnsForLayout("Balanced", 340))
        assertEquals(4, NitroSetupPreferences.columnsForLayout("Balanced", 400))
        assertEquals(6, NitroSetupPreferences.columnsForLayout("Balanced", 700))
        assertEquals(7, NitroSetupPreferences.columnsForLayout("Balanced", 900))
    }

    @Test
    fun minimalLayoutUsesFewerColumns() {
        assertEquals(3, NitroSetupPreferences.columnsForLayout("Minimal", 400))
        assertEquals(5, NitroSetupPreferences.columnsForLayout("Minimal", 700))
    }

    @Test
    fun denseLayoutUsesMoreColumnsWithinSupportedBounds() {
        assertEquals(5, NitroSetupPreferences.columnsForLayout("Dense", 400))
        assertEquals(7, NitroSetupPreferences.columnsForLayout("Dense", 700))
        assertEquals(8, NitroSetupPreferences.columnsForLayout("Dense", 900))
    }
}
