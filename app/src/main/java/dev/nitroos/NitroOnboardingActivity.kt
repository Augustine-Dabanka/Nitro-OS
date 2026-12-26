package dev.nitroos

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * First-run personalisation on glass. Every choice here is applied by this build:
 * light/dark override, adaptive/circular icons, layout density, and optional live weather city.
 */
class NitroOnboardingActivity : NitroBaseActivity() {
    private var step = 0
    private var theme = NitroSetupPreferences.THEME_SYSTEM
    private var layout = NitroSetupPreferences.LAYOUT_BALANCED
    private var iconStyle = NitroSetupPreferences.ICON_ADAPTIVE
    private var accent = NitroAccents.DEFAULT
    private var weatherCityName: String? = null
    private var wallpaperTint: Int = NitroTints.clock

    private lateinit var root: NitroRootLayout
    private lateinit var overlay: LinearLayout
    private lateinit var backdropImage: ImageView
    private lateinit var scrim: View
    private lateinit var auraView: NitroAuraView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val draft = getSharedPreferences(NitroSetupPreferences.PREFS_NAME, MODE_PRIVATE)
        if (NitroSetupPreferences.isComplete(this)) {
            openHome()
            return
        }
        step = savedInstanceState?.getInt(KEY_STEP)
            ?: draft.getInt("draft_step", 0).coerceIn(0, LAST_STEP)
        theme = NitroSetupPreferences.normalizeTheme(
            draft.getString("draft_theme", NitroSetupPreferences.theme(this))
        )
        layout = NitroSetupPreferences.normalizeLayout(
            draft.getString("draft_layout", NitroSetupPreferences.layout(this))
        )
        iconStyle = NitroSetupPreferences.normalizeIconStyle(
            draft.getString("draft_icon_style", NitroSetupPreferences.iconStyle(this))
        )
        accent = NitroAccents.normalize(
            draft.getString("draft_accent", NitroSetupPreferences.accent(this))
        )
        weatherCityName = NitroHomeStore.city(this)?.displayName()
        val backdrop = NitroBackdrop.load(this, darkTheme)
        wallpaperTint = backdrop.tint
        buildRoot(backdrop)
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_STEP, step)
        super.onSaveInstanceState(outState)
    }

    private fun buildRoot(backdrop: NitroBackdrop.Backdrop) {
        root = NitroRootLayout(this)
        backdropImage = ImageView(this).apply {
            scaleX = 1.08f
            scaleY = 1.08f
        }
        NitroBackdrop.applyTo(backdropImage, backdrop, darkTheme)
        root.addView(backdropImage, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        scrim = View(this).apply { background = NitroBackdrop.scrimDrawable(darkTheme) }
        root.addView(scrim, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        auraView = NitroAuraView(this).apply {
            setColors(palette.accent, palette.accentSecond, wallpaperTint, darkTheme)
        }
        root.addView(auraView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.onTouchPoint = { x, y ->
            auraView.nudge(x, y)
            val w = root.width.coerceAtLeast(1)
            val h = root.height.coerceAtLeast(1)
            backdropImage.translationX = -((x / w - 0.5f).coerceIn(-0.5f, 0.5f)) * dpF(16f)
            backdropImage.translationY = -((y / h - 0.5f).coerceIn(-0.5f, 0.5f)) * dpF(12f)
        }
        overlay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        applyInsets(overlay)
        root.addView(overlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)
    }

    private fun render() {
        overlay.removeAllViews()
        window.decorView.setBackgroundColor(Color.TRANSPARENT)

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(8), dp(18), dp(6))
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.glass(this@NitroOnboardingActivity, darkTheme, null, 0f, 24, 0.95f)
            setPadding(dp(7), dp(6), dp(14), dp(6))
        }
        brand.addView(FrameLayout(this).apply {
            background = NitroUi.solid(this@NitroOnboardingActivity, palette.ink, 14)
            addView(NitroUi.text(this@NitroOnboardingActivity, "N", 13f, palette.onAccent, medium = true, gravity = Gravity.CENTER),
                FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
        })
        brand.addView(NitroUi.text(this, "NITRO", 12.5f, palette.ink, medium = true).apply {
            letterSpacing = 0.16f
            setPadding(dp(9), 0, 0, 0)
        })
        header.addView(brand, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        val skip = NitroUi.pillButton(this, darkTheme, palette, "Skip setup") { finishWithDefaults() }
        header.addView(skip, LinearLayout.LayoutParams(dp(112), dp(44)))
        overlay.addView(header)

        // Progress segments
        val progress = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(22), dp(14), dp(22), dp(6))
        }
        repeat(TOTAL_STEPS) { index ->
            val active = index <= step
            val segment = View(this).apply {
                background = NitroUi.solid(
                    this@NitroOnboardingActivity,
                    if (active) palette.ink else NitroUi.withAlpha(palette.ink, 46),
                    3
                )
                alpha = if (active) 1f else 0.7f
            }
            progress.addView(segment, LinearLayout.LayoutParams(0, dp(4), 1f).apply {
                if (index > 0) leftMargin = dp(6)
            })
        }
        overlay.addView(progress)

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(14), dp(22), dp(18))
        }
        when (step) {
            STEP_APPEARANCE -> renderAppearance(content)
            STEP_LAYOUT -> renderLayout(content)
            STEP_ICONS -> renderIcons(content)
            STEP_WEATHER -> renderWeather(content)
            else -> renderReview(content)
        }
        scroll.addView(content, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        overlay.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        // Footer
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(16))
        }
        if (step > 0) {
            val back = NitroUi.pillButton(this, darkTheme, palette, "Back") {
                step--
                saveDraft()
                render()
            }
            footer.addView(back, LinearLayout.LayoutParams(0, dp(52), 1f).apply { rightMargin = dp(8) })
        }
        val primary = NitroUi.pillButton(
            this, darkTheme, palette,
            when (step) {
                LAST_STEP -> "Finish setup"
                STEP_WEATHER -> if (weatherCityName == null) "Continue without weather" else "Continue"
                else -> "Continue"
            },
            primary = true
        ) {
            if (step == LAST_STEP) finishSetup() else {
                step = (step + 1).coerceAtMost(LAST_STEP)
                saveDraft()
                render()
            }
        }
        footer.addView(primary, LinearLayout.LayoutParams(
            if (step > 0) 0 else LinearLayout.LayoutParams.MATCH_PARENT, dp(52), if (step > 0) 1.6f else 1f
        ).apply { if (step == 0) { /* full width */ } })
        overlay.addView(footer)
        header.alpha = 0f
        progress.alpha = 0f
        scroll.alpha = 0f
        footer.alpha = 0f
        overlay.post {
            NitroMotion.enter(header, delay = 0L, fromY = -8f, fromScale = 1f, duration = 380L)
            NitroMotion.enter(progress, delay = 40L, fromY = 6f, fromScale = 1f, duration = 380L)
            NitroMotion.enter(scroll, delay = 80L, fromY = 22f, duration = 460L)
            NitroMotion.enter(footer, delay = 140L, fromY = 14f, fromScale = 1f, duration = 420L)
        }
    }

    private fun heading(title: String, subtitle: String, target: LinearLayout) {
        target.addView(NitroUi.text(this, title, 31f, palette.ink, light = true).apply {
            letterSpacing = -0.02f
        })
        target.addView(NitroUi.text(this, subtitle, 14.5f, palette.soft).apply {
            setPadding(0, dp(9), 0, dp(22))
            setLineSpacing(dpF(3f), 1f)
        })
    }

    private fun renderAppearance(target: LinearLayout) {
        heading(
            "Make NITRO yours.",
            "Pick a colour family, then how NITRO follows your device. Glass cards pick up colour from your wallpaper and the live weather.",
            target
        )
        target.addView(NitroUi.text(this, "Colour family", 12f, palette.soft, medium = true).apply {
            setPadding(dp(4), 0, 0, dp(8))
        })
        target.addView(accentRow(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })
        target.addView(NitroUi.text(this, "Theme", 12f, palette.soft, medium = true).apply {
            setPadding(dp(4), dp(2), 0, dp(8))
        })
        cityOption(
            target,
            "System", "Follows your phone's light or dark appearance.",
            theme == NitroSetupPreferences.THEME_SYSTEM, NitroTints.controls
        ) {
            selectTheme(NitroSetupPreferences.THEME_SYSTEM)
        }
        cityOption(
            target,
            "Light", "Bright frosted glass with dark ink.",
            theme == NitroSetupPreferences.THEME_LIGHT, NitroTints.weatherAmber
        ) {
            selectTheme(NitroSetupPreferences.THEME_LIGHT)
        }
        cityOption(
            target,
            "Dark", "Deep tinted glass for low light.",
            theme == NitroSetupPreferences.THEME_DARK, NitroTints.weatherNight
        ) {
            selectTheme(NitroSetupPreferences.THEME_DARK)
        }
        note(target, "Theme applies immediately across every NITRO screen. You can change it later in Settings.")
    }

    private fun accentRow(): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        NitroAccents.all.forEach { accent ->
            val selected = accent.id == this.accent
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isClickable = true
                isFocusable = true
                contentDescription = "Colour family ${accent.label}${if (selected) ", selected" else ""}"
                background = NitroUi.rippleWrap(
                    NitroUi.solid(this@NitroOnboardingActivity, Color.TRANSPARENT, 18),
                    NitroUi.withAlpha(palette.ink, 34)
                )
                setPadding(dp(2), dp(6), dp(2), dp(4))
                setOnClickListener {
                    if (!selected) {
                        if (NitroSetupPreferences.setAccent(this@NitroOnboardingActivity, accent.id)) {
                            this@NitroOnboardingActivity.accent = accent.id
                            saveDraft()
                            recreate()
                        } else {
                            android.widget.Toast.makeText(
                                this@NitroOnboardingActivity, "Couldn't save the colour family.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                NitroMotion.press(this, scale = 0.88f)
            }
            val swatch = View(this).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(accent.primary, accent.secondary)
                ).apply {
                    shape = GradientDrawable.OVAL
                    setStroke(
                        if (selected) dp(3) else dp(1),
                        if (selected) Color.WHITE else NitroUi.argb(96, 255, 255, 255)
                    )
                }
                if (selected) elevation = dpF(6f)
            }
            item.addView(swatch, LinearLayout.LayoutParams(dp(40), dp(40)))
            item.addView(NitroUi.text(
                this, accent.label, 10.5f, if (selected) palette.ink else palette.soft,
                medium = selected, gravity = Gravity.CENTER
            ).apply {
                setPadding(0, dp(6), 0, 0)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            row.addView(item, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        return row
    }

    private fun selectTheme(value: String) {
        if (theme == value) return
        theme = value
        // Persist the appearance mode without marking setup complete so the base
        // activity re-attaches with the chosen light/dark configuration.
        NitroSetupPreferences.setTheme(this, value)
        saveDraft()
        recreate()
    }

    private fun renderLayout(target: LinearLayout) {
        heading(
            "Choose your layout.",
            "Decide how much space your apps should use in the App library grid.",
            target
        )
        val width = resources.configuration.screenWidthDp
        listOf(
            Triple(NitroSetupPreferences.LAYOUT_MINIMAL, "Minimal", "More breathing room. Fewer columns and larger icons."),
            Triple(NitroSetupPreferences.LAYOUT_BALANCED, "Balanced", "A comfortable balance of density and spacing."),
            Triple(NitroSetupPreferences.LAYOUT_DENSE, "Dense", "More apps at once on larger screens and wide layouts.")
        ).forEach { (value, title, desc) ->
            val columns = GridPolicy.columns(width, value)
            cityOption(
                target, title, "$desc · $columns columns at your current width.",
                layout == value, NitroTints.clock
            ) {
                layout = value
                saveDraft()
                render()
            }
        }
        note(target, "The grid adapts to rotation, split-screen and display scaling.")
    }

    private fun renderIcons(target: LinearLayout) {
        heading(
            "Choose your icons.",
            "Pick how installed app icons are presented on Home and in the App library.",
            target
        )
        cityOption(
            target, "Adaptive", "Use each app icon as provided by Android.",
            iconStyle == NitroSetupPreferences.ICON_ADAPTIVE, NitroTints.camera
        ) {
            iconStyle = NitroSetupPreferences.ICON_ADAPTIVE
            saveDraft()
            render()
        }
        cityOption(
            target, "Circular", "Present app icons inside a frosted circular mask.",
            iconStyle == NitroSetupPreferences.ICON_CIRCULAR, NitroTints.phone
        ) {
            iconStyle = NitroSetupPreferences.ICON_CIRCULAR
            saveDraft()
            render()
        }
        note(target, "Icons belong to their apps. NITRO never redraws or replaces app artwork.")
    }

    private fun renderWeather(target: LinearLayout) {
        heading(
            "Add live weather.",
            "NITRO shows real conditions from Open-Meteo for a city you choose. It never asks for your device location.",
            target
        )
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(this@NitroOnboardingActivity, darkTheme, NitroTints.weather, 0.3f, 28, 1.0f)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(NitroIconView(this).apply { icon = NitroIcon.PARTLY_CLOUDY; tint = palette.ink },
            LinearLayout.LayoutParams(dp(34), dp(34)).apply { rightMargin = dp(12) })
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(NitroUi.text(this, weatherCityName ?: "No city chosen yet", 17f, palette.ink, medium = true))
        texts.addView(NitroUi.text(
            this,
            if (weatherCityName == null) "Optional — you can add it later from the weather widget."
            else "Live weather will appear on your Home widget.",
            12.5f, palette.soft
        ).apply { setPadding(0, dp(3), 0, 0) })
        row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(row)
        val choose = NitroUi.pillButton(
            this, darkTheme, palette,
            if (weatherCityName == null) "Choose a city" else "Change city",
            primary = false, tint = NitroTints.weather
        ) { openCityPicker() }
        card.addView(choose, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ).apply { topMargin = dp(14) })
        target.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(14) })
        note(target, "Weather needs an internet connection to update. NITRO keeps the last forecast available offline. No location permission is requested.")
    }

    private fun renderReview(target: LinearLayout) {
        heading(
            "Your NITRO is ready.",
            "Review your choices before entering your new Home Screen.",
            target
        )
        val summary = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(this@NitroOnboardingActivity, darkTheme, wallpaperTint, 0.28f, 28, 1.0f)
            setPadding(dp(18), dp(6), dp(18), dp(6))
        }
        summary.addView(summaryRow("Colour family", NitroAccents.find(accent).label))
        summary.addView(summaryRow("Appearance", theme))
        summary.addView(summaryRow("Home layout", layout))
        summary.addView(summaryRow("Icons", iconStyle))
        summary.addView(summaryRow("Weather city", weatherCityName ?: "Not set"))
        target.addView(summary, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(14) })
        note(target, "You can change all of these later in NITRO Settings. NITRO will not silently move or delete your apps.")
        val buildLabel = "NITRO Mobile · ${BuildConfig.VERSION_NAME}" + if (BuildConfig.DEBUG) " · debug build" else ""
        target.addView(NitroUi.text(this, buildLabel, 11.5f, palette.faint, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(10), 0, 0)
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
    }

    private fun note(target: LinearLayout, message: String) {
        target.addView(NitroUi.text(this, message, 12f, palette.soft).apply {
            setPadding(dp(4), dp(4), dp(4), dp(4))
            setLineSpacing(dpF(2.5f), 1f)
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
    }

    private fun cityOption(
        target: LinearLayout,
        title: String,
        description: String,
        selected: Boolean,
        tint: Int,
        onClick: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.rippleWrap(
                if (selected) {
                    NitroUi.glass(this@NitroOnboardingActivity, darkTheme, tint, 0.5f, 26, 1.08f,
                        stroke = NitroUi.withAlpha(palette.ink, 150))
                } else {
                    NitroUi.glass(this@NitroOnboardingActivity, darkTheme, null, 0f, 26, 0.9f)
                },
                NitroUi.withAlpha(palette.ink, 36)
            )
            setPadding(dp(18), dp(15), dp(16), dp(15))
            isClickable = true
            isFocusable = true
            contentDescription = "$title. $description" + if (selected) " Selected." else ""
            setOnClickListener { onClick() }
            NitroMotion.press(this, scale = 0.975f)
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(NitroUi.text(this, title, 17f, palette.ink, medium = true))
        texts.addView(NitroUi.text(this, description, 12.5f, palette.soft).apply {
            setPadding(0, dp(4), 0, 0)
            setLineSpacing(dpF(2f), 1f)
        })
        card.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = dp(10)
        })
        val marker = FrameLayout(this).apply {
            background = if (selected) NitroUi.solid(this@NitroOnboardingActivity, palette.ink, 14)
            else NitroUi.solid(this@NitroOnboardingActivity, Color.TRANSPARENT, 14,
                NitroUi.withAlpha(palette.ink, 90))
        }
        if (selected) {
            marker.addView(NitroIconView(this).apply { icon = NitroIcon.CHECK; this.tint = palette.onAccent },
                FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER))
        }
        card.addView(marker, LinearLayout.LayoutParams(dp(28), dp(28)))
        target.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })
    }

    private fun summaryRow(title: String, value: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(13), 0, dp(13))
        addView(NitroUi.text(this@NitroOnboardingActivity, title, 13.5f, palette.soft),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        addView(NitroUi.text(this@NitroOnboardingActivity, value, 14.5f, palette.ink, medium = true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
    }

    private fun openCityPicker() {
        startActivityForResult(Intent(this, NitroWeatherCityActivity::class.java), REQUEST_CITY)
    }

    @Deprecated("Activity result for the weather city picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CITY) {
            weatherCityName = NitroHomeStore.city(this)?.displayName()
            render()
        }
    }

    private fun saveDraft() {
        getSharedPreferences(NitroSetupPreferences.PREFS_NAME, MODE_PRIVATE).edit()
            .putInt("draft_step", step)
            .putString("draft_theme", theme)
            .putString("draft_layout", layout)
            .putString("draft_icon_style", iconStyle)
            .putString("draft_accent", accent)
            .commit()
    }

    private fun finishWithDefaults() {
        theme = NitroSetupPreferences.THEME_SYSTEM
        layout = NitroSetupPreferences.LAYOUT_BALANCED
        iconStyle = NitroSetupPreferences.ICON_ADAPTIVE
        accent = NitroAccents.DEFAULT
        NitroSetupPreferences.setAccent(this, accent)
        finishSetup()
    }

    private fun finishSetup() {
        val saved = NitroSetupPreferences.complete(
            this, theme, layout, iconStyle, NitroSetupPreferences.CLOCK_DIGITAL
        )
        if (!saved) {
            android.widget.Toast.makeText(
                this, "NITRO couldn't save your setup. Please try again.",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
        openHome()
    }

    private fun openHome() {
        startActivity(
            Intent(this, NitroHomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    companion object {
        private const val KEY_STEP = "step"
        private const val STEP_APPEARANCE = 0
        private const val STEP_LAYOUT = 1
        private const val STEP_ICONS = 2
        private const val STEP_WEATHER = 3
        private const val LAST_STEP = 4
        private const val TOTAL_STEPS = 5
        private const val REQUEST_CITY = 4201
    }
}
