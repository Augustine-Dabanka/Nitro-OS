package dev.nitroos

/**
 * Conservative device classification and width-first layout policy.
 *
 * OEM detection is informational only: no private/vendor APIs or privileged permissions
 * are assumed. Layout always follows the actual available dp width so split-screen,
 * rotation and display scaling remain safe.
 */
object DeviceLayoutPolicy {
    enum class Family { SAMSUNG_PHONE, SAMSUNG_TABLET, HONOR_PHONE, OTHER_PHONE, OTHER_TABLET }

    fun family(manufacturer: String?, model: String?, widthDp: Int, smallestWidthDp: Int): Family {
        val maker = manufacturer.orEmpty().trim().lowercase()
        val deviceModel = model.orEmpty().trim().lowercase()
        val tablet = smallestWidthDp >= 600 || widthDp >= 600
        return when {
            maker.contains("samsung") && tablet -> Family.SAMSUNG_TABLET
            maker.contains("samsung") -> Family.SAMSUNG_PHONE
            (maker == "honor" || maker.contains("honor")) && !tablet &&
                (deviceModel.contains("rea-nx9") || deviceModel.contains("honor") || deviceModel.isNotBlank()) ->
                Family.HONOR_PHONE
            tablet -> Family.OTHER_TABLET
            else -> Family.OTHER_PHONE
        }
    }

    fun columnsForLayout(layout: String?, widthDp: Int): Int {
        val width = widthDp.coerceAtLeast(280)
        val tier = when {
            width < 360 -> 0
            width < 420 -> 1
            width < 600 -> 2
            width < 840 -> 3
            else -> 4
        }
        val normalized = NitroSetupPreferences.normalizeLayout(layout)
        val values = when (normalized) {
            NitroSetupPreferences.LAYOUT_MINIMAL -> intArrayOf(3, 3, 4, 5, 6)
            NitroSetupPreferences.LAYOUT_DENSE -> intArrayOf(4, 5, 6, 7, 8)
            else -> intArrayOf(3, 4, 5, 6, 7)
        }
        return values[tier]
    }
}
