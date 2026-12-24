package dev.nitroos

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceLayoutPolicyTest {
    @Test fun identifiesGalaxyA16AsSamsungPhone() {
        assertEquals(DeviceLayoutPolicy.Family.SAMSUNG_PHONE,
            DeviceLayoutPolicy.family("samsung", "SM-A165F", 384, 384))
    }

    @Test fun identifiesGalaxyTabS7AsSamsungTablet() {
        assertEquals(DeviceLayoutPolicy.Family.SAMSUNG_TABLET,
            DeviceLayoutPolicy.family("samsung", "SM-T870", 800, 800))
    }

    @Test fun identifiesHonor90AsHonorPhone() {
        assertEquals(DeviceLayoutPolicy.Family.HONOR_PHONE,
            DeviceLayoutPolicy.family("HONOR", "REA-NX9", 393, 393))
    }

    @Test fun tabletGetsWiderGridThanPhone() {
        assertEquals(4, DeviceLayoutPolicy.columnsForLayout("Balanced", 393))
        assertEquals(6, DeviceLayoutPolicy.columnsForLayout("Balanced", 800))
        assertEquals(7, DeviceLayoutPolicy.columnsForLayout("Balanced", 1000))
    }

    @Test fun splitScreenWidthUsesCurrentAvailableSpace() {
        assertEquals(3, DeviceLayoutPolicy.columnsForLayout("Balanced", 340))
        assertEquals(5, DeviceLayoutPolicy.columnsForLayout("Balanced", 440))
    }

    @Test fun balancedLayoutChangesAtEveryWidthBreakpoint() {
        assertEquals(3, DeviceLayoutPolicy.columnsForLayout("Balanced", 359))
        assertEquals(4, DeviceLayoutPolicy.columnsForLayout("Balanced", 360))
        assertEquals(4, DeviceLayoutPolicy.columnsForLayout("Balanced", 419))
        assertEquals(5, DeviceLayoutPolicy.columnsForLayout("Balanced", 420))
        assertEquals(5, DeviceLayoutPolicy.columnsForLayout("Balanced", 599))
        assertEquals(6, DeviceLayoutPolicy.columnsForLayout("Balanced", 600))
        assertEquals(6, DeviceLayoutPolicy.columnsForLayout("Balanced", 839))
        assertEquals(7, DeviceLayoutPolicy.columnsForLayout("Balanced", 840))
    }

    @Test fun narrowAndInvalidWidthsUseTheSafeMinimumTier() {
        assertEquals(3, DeviceLayoutPolicy.columnsForLayout("Balanced", 0))
        assertEquals(3, DeviceLayoutPolicy.columnsForLayout("Balanced", -100))
        assertEquals(3, DeviceLayoutPolicy.columnsForLayout("Balanced", 280))
    }

    @Test fun layoutDensityRemainsConsistentAcrossResponsiveTiers() {
        assertEquals(3, DeviceLayoutPolicy.columnsForLayout("Minimal", 360))
        assertEquals(4, DeviceLayoutPolicy.columnsForLayout("Minimal", 420))
        assertEquals(6, DeviceLayoutPolicy.columnsForLayout("Minimal", 840))

        assertEquals(5, DeviceLayoutPolicy.columnsForLayout("Dense", 360))
        assertEquals(6, DeviceLayoutPolicy.columnsForLayout("Dense", 420))
        assertEquals(8, DeviceLayoutPolicy.columnsForLayout("Dense", 840))
    }
}
