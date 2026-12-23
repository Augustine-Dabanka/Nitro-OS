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
