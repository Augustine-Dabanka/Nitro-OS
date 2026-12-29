package dev.nitroos

import android.content.Context

/**
 * Durable preferences shared by onboarding, settings and the launcher.
 * Every value is normalised before use so corrupt or unknown stored data can never
 * leave the app in an invalid visual state.
 */
object NitroSetupPreferences {
    const val PREFS_NAME = "nitro_setup_preferences"
    const val KEY_COMPLETE = "setup_complete"
    const val KEY_THEME = "theme_mode"
    const val KEY_LAYOUT = "home_layout"
    const val KEY_ICON_STYLE = "icon_style"
    const val KEY_CLOCK_STYLE = "clock_style"
    const val KEY_ACCENT = "accent_family"
    const val KEY_HOME_STYLE = "home_style"
    const val KEY_FONT = "font_family"

    const val THEME_SYSTEM = "System"
    const val THEME_LIGHT = "Light"
    const val THEME_DARK = "Dark"
    const val LAYOUT_MINIMAL = "Minimal"
    const val LAYOUT_BALANCED = "Balanced"
    const val LAYOUT_DENSE = "Dense"
    const val ICON_ADAPTIVE = "Adaptive"
    const val ICON_CIRCULAR = "Circular"
    const val ICON_GLASS = "Glass"
    const val CLOCK_DIGITAL = "Digital"
    const val HOME_SMART = "Smart"
    const val HOME_CLASSIC = "Classic"

    val themes = listOf(THEME_SYSTEM, THEME_LIGHT, THEME_DARK)
    val layouts = listOf(LAYOUT_MINIMAL, LAYOUT_BALANCED, LAYOUT_DENSE)
    val iconStyles = listOf(ICON_ADAPTIVE, ICON_CIRCULAR, ICON_GLASS)
    val homeStyles = listOf(HOME_SMART, HOME_CLASSIC)
    val fonts = NitroFonts.families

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
        val safeTheme = normalizeTheme(theme)
        val safeLayout = normalizeLayout(layout)
        val safeIcon = normalizeIconStyle(iconStyle)
        val safeClock = CLOCK_DIGITAL
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_THEME, safeTheme)
            .putString(KEY_LAYOUT, safeLayout)
            .putString(KEY_ICON_STYLE, safeIcon)
            .putString(KEY_CLOCK_STYLE, safeClock)
            .putBoolean(KEY_COMPLETE, true)
            .commit()
    }

    fun theme(context: Context): String = normalizeTheme(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_THEME, THEME_SYSTEM)
    )

    fun layout(context: Context): String = normalizeLayout(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LAYOUT, LAYOUT_BALANCED)
    )

    fun iconStyle(context: Context): String = normalizeIconStyle(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_ICON_STYLE, ICON_ADAPTIVE)
    )

    fun homeStyle(context: Context): String = normalizeHomeStyle(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_HOME_STYLE, HOME_SMART)
    )

    fun font(context: Context): String = NitroFonts.normalize(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_FONT, NitroFonts.SYSTEM)
    )

    fun setHomeStyle(context: Context, style: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_HOME_STYLE, normalizeHomeStyle(style)).commit()

    fun setFont(context: Context, font: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_FONT, NitroFonts.normalize(font)).commit()

    fun accent(context: Context): String = NitroAccents.normalize(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_ACCENT, NitroAccents.DEFAULT)
    )

    fun setAccent(context: Context, accentId: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_ACCENT, NitroAccents.normalize(accentId)).commit()

    fun setTheme(context: Context, theme: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_THEME, normalizeTheme(theme)).commit()

    fun setLayout(context: Context, layout: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_LAYOUT, normalizeLayout(layout)).commit()

    fun setIconStyle(context: Context, style: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_ICON_STYLE, normalizeIconStyle(style)).commit()

    fun normalizeTheme(value: String?): String = when (value) {
        THEME_LIGHT -> THEME_LIGHT
        THEME_DARK -> THEME_DARK
        else -> THEME_SYSTEM
    }

    fun normalizeLayout(value: String?): String = when (value) {
        LAYOUT_MINIMAL -> LAYOUT_MINIMAL
        LAYOUT_DENSE -> LAYOUT_DENSE
        else -> LAYOUT_BALANCED
    }

    fun normalizeIconStyle(value: String?): String = when (value) {
        ICON_CIRCULAR -> ICON_CIRCULAR
        ICON_GLASS -> ICON_GLASS
        else -> ICON_ADAPTIVE
    }

    fun normalizeHomeStyle(value: String?): String =
        if (value == HOME_CLASSIC) HOME_CLASSIC else HOME_SMART

    fun columnsForLayout(layout: String?, widthDp: Int): Int =
        DeviceLayoutPolicy.columnsForLayout(layout, widthDp)
}
