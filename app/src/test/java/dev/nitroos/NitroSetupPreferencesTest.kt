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
    fun iconStyleNormalizesSupportedStyles() {
        assertEquals(NitroSetupPreferences.ICON_ADAPTIVE, NitroSetupPreferences.normalizeIconStyle(null))
        assertEquals(NitroSetupPreferences.ICON_ADAPTIVE, NitroSetupPreferences.normalizeIconStyle("Original"))
        assertEquals(NitroSetupPreferences.ICON_CIRCULAR, NitroSetupPreferences.normalizeIconStyle("Circular"))
        assertEquals(NitroSetupPreferences.ICON_GLASS, NitroSetupPreferences.normalizeIconStyle("Glass"))
    }

    @Test
    fun homeStyleDefaultsToSmartAndKeepsClassic() {
        assertEquals(NitroSetupPreferences.HOME_SMART, NitroSetupPreferences.normalizeHomeStyle(null))
        assertEquals(NitroSetupPreferences.HOME_SMART, NitroSetupPreferences.normalizeHomeStyle("Unknown"))
        assertEquals(NitroSetupPreferences.HOME_CLASSIC, NitroSetupPreferences.normalizeHomeStyle("Classic"))
        assertEquals(NitroSetupPreferences.HOME_SMART, NitroSetupPreferences.normalizeHomeStyle("Smart"))
    }

    @Test
    fun fontNormalizesToSystemUnlessMetropolis() {
        assertEquals(NitroFonts.SYSTEM, NitroFonts.normalize(null))
        assertEquals(NitroFonts.SYSTEM, NitroFonts.normalize("Comic Sans"))
        assertEquals(NitroFonts.METROPOLIS, NitroFonts.normalize("Metropolis"))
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
            listOf(NitroSetupPreferences.ICON_ADAPTIVE, NitroSetupPreferences.ICON_CIRCULAR, NitroSetupPreferences.ICON_GLASS),
            NitroSetupPreferences.iconStyles
        )
        assertEquals(
            listOf(NitroSetupPreferences.HOME_SMART, NitroSetupPreferences.HOME_CLASSIC),
            NitroSetupPreferences.homeStyles
        )
        assertEquals(listOf(NitroFonts.SYSTEM, NitroFonts.METROPOLIS), NitroSetupPreferences.fonts)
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
