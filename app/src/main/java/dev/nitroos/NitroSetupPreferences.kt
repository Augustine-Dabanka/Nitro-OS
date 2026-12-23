package dev.nitroos

import android.content.Context

/**
 * Durable first-run preferences shared by onboarding and the launcher.
 * Values are deliberately constrained to capabilities implemented in this milestone.
 */
object NitroSetupPreferences {
    const val PREFS_NAME = "nitro_setup_preferences"
    const val KEY_COMPLETE = "setup_complete"
    const val KEY_THEME = "theme_mode"
    const val KEY_LAYOUT = "home_layout"
    const val KEY_ICON_STYLE = "icon_style"
    const val KEY_CLOCK_STYLE = "clock_style"

    const val THEME_SYSTEM = "System"
    const val LAYOUT_MINIMAL = "Minimal"
    const val LAYOUT_BALANCED = "Balanced"
    const val LAYOUT_DENSE = "Dense"
    const val ICON_ADAPTIVE = "Adaptive"
    const val ICON_CIRCULAR = "Circular"
    const val CLOCK_DIGITAL = "Digital"

    fun isComplete(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMPLETE, false)

    fun complete(
        context: Context,
        theme: String,
        layout: String,
        iconStyle: String,
        clockStyle: String
    ): Boolean {
        val safeTheme = if (theme == THEME_SYSTEM) THEME_SYSTEM else THEME_SYSTEM
        val safeLayout = normalizeLayout(layout)
        val safeIcon = if (iconStyle == ICON_CIRCULAR) ICON_CIRCULAR else ICON_ADAPTIVE
        val safeClock = CLOCK_DIGITAL
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_THEME, safeTheme)
            .putString(KEY_LAYOUT, safeLayout)
            .putString(KEY_ICON_STYLE, safeIcon)
            .putString(KEY_CLOCK_STYLE, safeClock)
            .putBoolean(KEY_COMPLETE, true)
            .commit()
    }

    fun normalizeLayout(value: String?): String = when (value) {
        LAYOUT_MINIMAL -> LAYOUT_MINIMAL
        LAYOUT_DENSE -> LAYOUT_DENSE
        else -> LAYOUT_BALANCED
    }

    fun columnsForLayout(layout: String?, widthDp: Int): Int {
        val widthTier = when {
            widthDp < 360 -> 0
            widthDp < 600 -> 1
            widthDp < 840 -> 2
            else -> 3
        }
        return when (normalizeLayout(layout)) {
            LAYOUT_MINIMAL -> intArrayOf(3, 3, 4, 5)[widthTier]
            LAYOUT_DENSE -> intArrayOf(4, 5, 6, 6)[widthTier]
            else -> intArrayOf(3, 4, 5, 6)[widthTier]
        }
    }
}
