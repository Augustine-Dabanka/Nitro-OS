package dev.nitroos

import android.app.Activity
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * NITRO Settings on glass. Appearance, Home layout, icons, widget editing, weather city,
 * hidden-app recovery and Android role requests all write real preferences or open real
 * system surfaces. Nothing on this screen is a mock switch.
 */
class NitroSettingsActivity : NitroBaseActivity() {
    private lateinit var overlayHost: FrameLayout
    private lateinit var content: LinearLayout
    private lateinit var auraView: NitroAuraView
    private lateinit var scrollView: ScrollView
    private var wallpaperTint: Int = NitroTints.clock
    private var widgetEditor: NitroWidgetEditor? = null
    private var restoreScroll = 0
    private var justCreated = false

    private val updateExecutor = Executors.newSingleThreadExecutor()
    private val updateHandler = Handler(Looper.getMainLooper())
    private var updateBusy = false
    private var updateError = false
    private var updateInfo: NitroUpdateInfo? = null
    private var updateFile: File? = null
    private var updateTask = 0
    private var updateStatus = "Not checked yet."
    private var updateStatusView: TextView? = null

    private val editorCallbacks = object : OverlayCallbacks {
        override fun onClosed() {
            widgetEditor = null
            renderContent()
        }

        override fun onEditWidgets() {}
        override fun onOpenSettings() {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoreScroll = savedInstanceState?.getInt(KEY_SCROLL, 0) ?: 0
        val backdrop = NitroBackdrop.load(this, darkTheme)
        wallpaperTint = backdrop.tint
        buildRoot(backdrop)
        justCreated = true
        renderContent()
        if (restoreScroll > 0) {
            scrollView.post { scrollView.scrollTo(0, restoreScroll) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_SCROLL, scrollView.scrollY)
        super.onSaveInstanceState(outState)
    }

    private fun buildRoot(backdrop: NitroBackdrop.Backdrop) {
        val root = NitroRootLayout(this)
        val image = ImageView(this)
        NitroBackdrop.applyTo(image, backdrop, darkTheme)
        root.addView(image, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(View(this).apply { background = NitroBackdrop.scrimDrawable(darkTheme) },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        auraView = NitroAuraView(this).apply {
            setColors(palette.accent, palette.accentSecond, wallpaperTint, darkTheme)
        }
        root.addView(auraView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.onTouchPoint = { x, y -> auraView.nudge(x, y) }
        overlayHost = FrameLayout(this)
        root.addView(overlayHost, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        val overlay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        applyInsets(overlay)
        overlayHost.addView(overlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(18), dp(8))
        }
        top.addView(NitroUi.iconButton(this, darkTheme, palette, NitroIcon.BACK, "Back") { finish() },
            LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(8) })
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(NitroUi.text(this, "Settings", 22f, palette.ink, medium = true))
        titles.addView(NitroUi.text(
            this,
            if (NitroEdition.isTvOnly) "Appearance, TV library and default apps"
            else "Appearance, Home and default apps",
            12f, palette.soft
        ).apply {
            setPadding(0, dp(2), 0, 0)
        })
        top.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        overlay.addView(top)

        scrollView = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(6), dp(18), dp(26))
        }
        scrollView.addView(content, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        overlay.addView(scrollView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun renderContent() {
        val previousScroll = scrollView.scrollY
        content.removeAllViews()
        renderAppearance()
        if (NitroEdition.isTvOnly) {
            renderTvLibrary()
        } else {
            renderHomeAndLibrary()
            renderWidgets()
        }
        renderWeather()
        renderDefaultApps()
        renderUpdates()
        renderAbout()
        if (previousScroll > 0) {
            scrollView.post { scrollView.scrollTo(0, previousScroll) }
        }
    }

    private fun sectionCard(title: String, tint: Int? = null): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(
                this@NitroSettingsActivity, darkTheme, tint ?: wallpaperTint,
                if (tint != null) 0.2f else 0.14f, 28, 0.98f
            )
            setPadding(dp(17), dp(15), dp(17), dp(16))
        }
        card.addView(NitroUi.text(this, title, 10.5f, palette.soft, medium = true).apply {
            letterSpacing = 0.14f
        })
        content.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })
        return card
    }

    private fun cardTitle(card: LinearLayout, text: String) {
        card.addView(NitroUi.text(this, text, 20f, palette.ink, medium = true).apply {
            setPadding(0, dp(7), 0, dp(4))
        })
    }

    private fun cardNote(card: LinearLayout, text: String, top: Int = 10) {
        card.addView(NitroUi.text(this, text, 12f, palette.soft).apply {
            setPadding(0, dp(top), 0, 0)
            setLineSpacing(dpF(2f), 1f)
        })
    }

    private fun label(card: LinearLayout, text: String) {
        card.addView(NitroUi.text(this, text, 12.5f, palette.soft, medium = true).apply {
            setPadding(dp(2), dp(12), 0, dp(6))
        })
    }

    private fun chipRow(options: List<String>, selected: String, onSelect: (String) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        options.forEachIndexed { index, option ->
            val chip = NitroUi.chip(this, darkTheme, palette, option, option == selected) { onSelect(option) }
            chip.maxLines = 1
            chip.ellipsize = TextUtils.TruncateAt.END
            row.addView(chip, LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                leftMargin = if (index == 0) 0 else dp(4)
                rightMargin = if (index == options.lastIndex) 0 else dp(4)
            })
        }
        return row
    }

    private fun renderAppearance() {
        val card = sectionCard("APPEARANCE")
        cardTitle(card, "Colour & theme")
        label(card, "Colour family")
        cardNote(card, "Tints buttons, selected chips, the live island and the ambient light aura.", top = 0)
        card.addView(accentRow(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })
        label(card, "Theme")
        cardNote(card, "Follow your phone or choose an appearance for every NITRO screen.", top = 0)
        val current = NitroSetupPreferences.theme(this)
        card.addView(chipRow(NitroSetupPreferences.themes, current) { value ->
            if (value == current) return@chipRow
            if (NitroSetupPreferences.setTheme(this, value)) {
                recreate()
            } else {
                toast("Couldn't save the theme. Please try again.")
            }
        })
        cardNote(card, "Glass cards are translucent and pick up colour from your wallpaper, weather and active controls. The bottom of this screen reports the resolved appearance.")
        val resolved = if (darkTheme) "Dark" else "Light"
        val accent = NitroAccents.current(this)
        card.addView(NitroUi.text(this, "Resolved appearance: $resolved · ${accent.label}", 11.5f, palette.faint).apply {
            setPadding(0, dp(8), 0, 0)
        })
    }

    private fun accentRow(): LinearLayout {
        val current = NitroSetupPreferences.accent(this)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        NitroAccents.all.forEach { accent ->
            val selected = accent.id == current
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isClickable = true
                isFocusable = true
                contentDescription = "Colour family ${accent.label}${if (selected) ", selected" else ""}"
                background = NitroUi.rippleWrap(
                    NitroUi.solid(this@NitroSettingsActivity, Color.TRANSPARENT, 18),
                    NitroUi.withAlpha(palette.ink, 34)
                )
                setPadding(dp(2), dp(6), dp(2), dp(4))
                setOnClickListener {
                    if (!selected) {
                        if (NitroSetupPreferences.setAccent(this@NitroSettingsActivity, accent.id)) {
                            recreate()
                        } else {
                            toast("Couldn't save the colour family.")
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
                    val stroke = if (selected) dp(3) else dp(1)
                    setStroke(stroke, if (selected) Color.WHITE else NitroUi.argb(96, 255, 255, 255))
                }
                if (selected) elevation = dpF(6f)
            }
            item.addView(swatch, LinearLayout.LayoutParams(dp(38), dp(38)))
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

    private fun renderHomeAndLibrary() {
        val card = sectionCard("HOME & APP LIBRARY")
        cardTitle(card, "Home style & typeface")
        label(card, "Home screen style")
        val homeStyle = NitroSetupPreferences.homeStyle(this)
        card.addView(chipRow(NitroSetupPreferences.homeStyles, homeStyle) { value ->
            if (value == homeStyle) return@chipRow
            if (NitroSetupPreferences.setHomeStyle(this, value)) recreate()
            else toast("Couldn't save the home style. Please try again.")
        })
        cardNote(
            card,
            "Smart is wallpaper-first: a large clock with live weather and your next alarm, then a 4-column app grid. Classic keeps the separate glass widgets and pinned row.",
            top = 6
        )
        label(card, "Typeface")
        val font = NitroSetupPreferences.font(this)
        card.addView(chipRow(NitroSetupPreferences.fonts, font) { value ->
            if (value == font) return@chipRow
            if (NitroSetupPreferences.setFont(this, value)) recreate()
            else toast("Couldn't save the typeface. Please try again.")
        })
        cardNote(card, "Metropolis is a bundled geometric sans-serif released into the public domain. System keeps your device font.", top = 6)

        label(card, "Layout & icons")
        label(card, "App grid density")
        val layout = NitroSetupPreferences.layout(this)
        card.addView(chipRow(NitroSetupPreferences.layouts, layout) { value ->
            if (value == layout) return@chipRow
            if (NitroSetupPreferences.setLayout(this, value)) renderContent()
            else toast("Couldn't save the layout. Please try again.")
        })
        val width = resources.configuration.screenWidthDp
        val columns = GridPolicy.columns(width, layout)
        card.addView(NitroUi.text(this, "App library grid: $columns columns at your current width", 11.5f, palette.faint).apply {
            setPadding(dp(2), dp(7), 0, 0)
        })
        label(card, "App icon style")
        val iconStyle = NitroSetupPreferences.iconStyle(this)
        card.addView(chipRow(NitroSetupPreferences.iconStyles, iconStyle) { value ->
            if (value == iconStyle) return@chipRow
            if (NitroSetupPreferences.setIconStyle(this, value)) renderContent()
            else toast("Couldn't save the icon style. Please try again.")
        })
        cardNote(card, "Adaptive keeps each app's own icon. Circular and Glass place the same artwork on a frosted mask; NITRO never redraws app logos.", top = 6)

        label(card, "Wallpaper")
        card.addView(NitroUi.pillButton(this, darkTheme, palette, "Change wallpaper") {
            openWallpaperPicker()
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(46)
        ))
        cardNote(card, "Opens Android's own wallpaper picker. Smart Home shows the wallpaper sharp; glass cards stay frosted on top. A new wallpaper is picked up as soon as you return.", top = 6)

        val hidden = NitroHomeStore.hidden(this)
        val pinned = NitroHomeStore.pinned(this)
        label(card, "Home apps")
        card.addView(NitroUi.text(
            this,
            "${pinned.size} pinned · ${hidden.size} hidden from NITRO",
            12.5f, palette.ink, medium = true
        ).apply { setPadding(dp(2), 0, 0, dp(8)) })
        if (pinned.isNotEmpty() || hidden.isNotEmpty()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
            }
            if (pinned.isNotEmpty()) {
                row.addView(NitroUi.pillButton(this, darkTheme, palette, "Clear pinned") {
                    if (NitroHomeStore.clearPinned(this)) renderContent()
                    else toast("Couldn't clear pinned apps.")
                }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { rightMargin = dp(5) })
            }
            if (hidden.isNotEmpty()) {
                row.addView(NitroUi.pillButton(this, darkTheme, palette, "Restore hidden apps") {
                    if (NitroHomeStore.clearHidden(this)) renderContent()
                    else toast("Couldn't restore hidden apps.")
                }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = dp(5) })
            }
            card.addView(row)
        }
        cardNote(card, "Pin, hide or open app info by long-pressing any app on Home or in the App library. Hidden apps can always be restored here.")
    }

    /** TV editions have no grid/grid-density or phone widget stack, only the TV app library. */
    private fun renderTvLibrary() {
        val card = sectionCard("APPS ON THIS TV")
        cardTitle(card, "Hidden apps")
        val hidden = NitroHomeStore.hidden(this)
        card.addView(NitroUi.text(
            this,
            if (hidden.isEmpty()) "Every installed TV app is visible." else "${hidden.size} hidden from NITRO",
            13f, palette.ink, medium = true
        ).apply { setPadding(dp(2), dp(2), 0, 0) })
        if (hidden.isNotEmpty()) {
            card.addView(NitroUi.pillButton(this, darkTheme, palette, "Restore hidden apps") {
                if (NitroHomeStore.clearHidden(this)) renderContent()
                else toast("Couldn't restore hidden apps.")
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)).apply { topMargin = dp(10) })
        }
        cardNote(card, "NITRO TV shows the apps Android exposes to the TV launcher. Hidden apps can always be restored here.")
    }

    private fun renderWidgets() {
        val card = sectionCard("HOME WIDGETS", NitroTints.controls)
        cardTitle(card, "Widgets")
        val visible = WidgetLayout.visible(NitroHomeStore.widgetOrder(this), NitroHomeStore.disabledWidgets(this))
        val summary = visible.joinToString(" · ") { it.title }.ifEmpty { "All hidden" }
        label(card, "Visible now")
        card.addView(NitroUi.text(this, summary, 15f, palette.ink, medium = true).apply {
            setPadding(dp(2), 0, 0, dp(4))
        })
        card.addView(NitroUi.pillButton(this, darkTheme, palette, "Edit widgets", primary = false, tint = NitroTints.controls) {
            openWidgetEditor()
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ).apply { topMargin = dp(10) })
        cardNote(card, "Drag the handle to reorder, hide a widget with Show, or move widgets one step with the arrow buttons in the editor.")
    }

    private fun renderWeather() {
        val card = sectionCard("LIVE WEATHER", NitroTints.weather)
        cardTitle(card, "Weather city")
        val city = NitroHomeStore.city(this)
        card.addView(NitroUi.text(this, city?.displayName() ?: "No city chosen", 15.5f, palette.ink, medium = true).apply {
            setPadding(dp(2), dp(4), 0, 0)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        })
        cardNote(card, "Live conditions come from Open-Meteo for the city you pick. NITRO never requests your device location, and the last forecast stays available offline.", top = 6)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
            setPadding(0, dp(10), 0, 0)
        }
        row.addView(NitroUi.pillButton(
            this, darkTheme, palette,
            if (city == null) "Choose city" else "Change city",
            primary = true, tint = NitroTints.weather
        ) {
            openScreenForResult(Intent(this@NitroSettingsActivity, NitroWeatherCityActivity::class.java), REQUEST_CITY)
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = if (city != null) dp(5) else 0 })
        if (city != null) {
            row.addView(NitroUi.pillButton(this, darkTheme, palette, "Remove") {
                if (NitroHomeStore.clearCity(this)) renderContent()
                else toast("Couldn't remove the saved city.")
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(5) })
        }
        card.addView(row)
    }

    private fun renderDefaultApps() {
        val tvOnly = NitroEdition.isTvOnly
        val card = sectionCard("DEFAULT APPS")
        cardTitle(card, if (tvOnly) "Roles on this TV" else "Roles on this phone")
        cardNote(card, "Android grants these roles. You can change or remove them at any time in Android settings.", top = 2)

        val homeDefault = NitroHostControls.isDefaultHome(this)
        roleRow(
            card, "Home app",
            if (homeDefault) "NITRO is your default Home app." else "Not set. Your current Home app stays in charge.",
            if (homeDefault) "Open Home" else "Set default",
            NitroTints.clock
        ) {
            if (homeDefault) {
                safeStart(Intent(
                    this@NitroSettingsActivity,
                    if (tvOnly) NitroTvActivity::class.java else NitroHomeActivity::class.java
                ))
            } else {
                NitroHostControls.requestRole(this, RoleManager.ROLE_HOME)
                    .onFailure { toast(it.message ?: "This device didn't offer the Home role.") }
            }
        }

        // TV editions ship without the dialer, call screen or InCallService, so the
        // phone-role row must not be offered there.
        if (!tvOnly) {
            val dialerDefault = NitroHostControls.isDefaultDialer(this)
            roleRow(
                card, "Phone app",
                if (dialerDefault) "NITRO is your default phone app. Incoming calls open the NITRO call screen."
                else "Not set. Incoming calls stay with your current phone app; the NITRO dialer still places calls.",
                if (dialerDefault) "Open Phone" else "Set default",
                NitroTints.phone
            ) {
                if (dialerDefault) {
                    safeStart(Intent(this@NitroSettingsActivity, NitroDialerActivity::class.java))
                } else {
                    NitroHostControls.requestRole(this, RoleManager.ROLE_DIALER)
                        .onFailure { toast(it.message ?: "This device didn't offer the phone role.") }
                }
            }
        }
    }

    private fun roleRow(
        card: LinearLayout,
        title: String,
        status: String,
        actionLabel: String,
        tint: Int,
        onClick: () -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, 0)
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(NitroUi.text(this, title, 15.5f, palette.ink, medium = true))
        texts.addView(NitroUi.text(this, status, 12f, palette.soft).apply {
            setPadding(0, dp(3), 0, 0)
            setLineSpacing(dpF(1.5f), 1f)
        })
        row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = dp(10)
        })
        row.addView(NitroUi.pillButton(this, darkTheme, palette, actionLabel, primary = false, tint = tint) {
            onClick()
        }, LinearLayout.LayoutParams(dp(116), dp(44)))
        card.addView(row)
    }

    private fun openWallpaperPicker() {
        runCatching { openScreen(Intent(Intent.ACTION_SET_WALLPAPER)) }.onFailure {
            runCatching { openScreen(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
                .onFailure { toast("This device doesn't provide a wallpaper picker.") }
        }
    }

    // ---------------------------------------------------------------------------------
    // Direct update channel (NITRO app only — never an OS/firmware update)
    // ---------------------------------------------------------------------------------

    private fun renderUpdates() {
        val card = sectionCard("UPDATES & SECURITY", NitroTints.battery)
        cardTitle(card, "NITRO update channel")
        card.addView(NitroUi.text(
            this,
            "Installed: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${NitroEdition.productName}",
            13.5f, palette.ink, medium = true
        ).apply { setPadding(dp(2), dp(2), 0, 0) })
        card.addView(NitroUi.text(this, "Channel: ${NitroUpdates.CHANNEL_LABEL}", 12f, palette.soft).apply {
            setPadding(dp(2), dp(4), 0, 0)
        })
        val status = NitroUi.text(this, updateStatus, 12.5f, if (updateError) palette.danger else palette.ink).apply {
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setLineSpacing(dpF(2f), 1f)
            background = NitroUi.glass(
                this@NitroSettingsActivity, darkTheme,
                if (updateError) palette.danger else palette.accent, 0.14f, 18, 0.94f
            )
        }
        updateStatusView = status
        card.addView(status, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) })

        val info = updateInfo
        if (info != null) {
            card.addView(NitroUi.text(this, "What's new in ${info.versionName}", 13f, palette.ink, medium = true).apply {
                setPadding(dp(2), dp(12), 0, 0)
            })
            card.addView(NitroUi.text(this, info.notes.ifEmpty { "Bug fixes and improvements." }, 12.5f, palette.soft).apply {
                setPadding(dp(2), dp(4), 0, 0)
                setLineSpacing(dpF(2f), 1f)
            })
            val sizeLabel = if (info.sizeBytes > 0) " · ${(info.sizeBytes + 1023) / 1024} KB" else ""
            card.addView(NitroUi.text(
                this, "SHA-256 ${info.sha256.take(16)}…$sizeLabel", 11f, palette.faint
            ).apply {
                setPadding(dp(2), dp(6), 0, 0)
                typeface = android.graphics.Typeface.MONOSPACE
            })
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
            setPadding(0, dp(12), 0, 0)
        }
        val checkLabel = when {
            updateBusy && (info == null || updateFile == null) -> "Working…"
            else -> "Check for updates"
        }
        row.addView(NitroUi.pillButton(
            this, darkTheme, palette, checkLabel,
            primary = info == null && updateFile == null, tint = NitroTints.battery
        ) {
            if (!updateBusy) checkForUpdates()
        }, LinearLayout.LayoutParams(0, dp(46), 1f))
        if (info != null && updateFile == null) {
            row.addView(NitroUi.pillButton(this, darkTheme, palette, "Download & verify", primary = true) {
                if (!updateBusy) downloadUpdate()
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(8) })
        } else if (updateFile != null) {
            row.addView(NitroUi.pillButton(this, darkTheme, palette, "Install update", primary = true) {
                installUpdate()
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(8) })
        }
        card.addView(row)

        if (info != null || updateFile != null) {
            card.addView(NitroUi.pillButton(this, darkTheme, palette, "Open download page", primary = false) {
                openExternalUrl(NitroUpdates.RELEASES_PAGE)
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44)
            ).apply { topMargin = dp(8) })
        }

        cardNote(
            card,
            "Direct updates, no store needed: NITRO reads the signed manifest published with the project, downloads the APK for this edition over HTTPS, verifies its SHA-256 and opens Android's own installer. NITRO updates the NITRO app and its security hardening only — it cannot install Android OS security patches, which still come from your device maker. On a TV, open download links with Downloader or ADB.",
            top = 12
        )
    }

    private fun checkForUpdates() {
        if (updateBusy) return
        updateBusy = true
        updateError = false
        updateInfo = null
        updateFile = null
        updateStatus = "Checking GitHub for NITRO updates…"
        updateTask++
        val token = updateTask
        renderContent()
        updateExecutor.execute {
            val result = runCatching { NitroUpdates.checkForUpdate(BuildConfig.EDITION, BuildConfig.VERSION_CODE) }
            updateHandler.post {
                if (isFinishing || isDestroyed || token != updateTask) return@post
                updateBusy = false
                result.onSuccess { check ->
                    val info = check.update
                    if (info == null) {
                        updateError = false
                        updateStatus = "NITRO is up to date: ${check.latestVersionName} (versionCode ${check.latestVersionCode})."
                    } else {
                        updateError = false
                        updateInfo = info
                        updateStatus = "NITRO ${info.versionName} is ready to download for ${NitroEdition.productName}."
                    }
                }.onFailure { error ->
                    updateError = true
                    updateStatus = "Couldn't check for updates: ${friendlyUpdateError(error)}"
                }
                renderContent()
            }
        }
    }

    private fun downloadUpdate() {
        val info = updateInfo ?: return
        if (updateBusy) return
        updateBusy = true
        updateError = false
        updateStatus = "Downloading NITRO ${info.versionName}… 0%"
        updateTask++
        val token = updateTask
        renderContent()
        val dir = NitroUpdates.updatesDir(this)
        updateExecutor.execute {
            val result = runCatching {
                NitroUpdates.downloadAndVerify(info, dir) { percent ->
                    updateHandler.post {
                        if (token != updateTask || isFinishing || isDestroyed) return@post
                        updateStatus = "Downloading NITRO ${info.versionName}… $percent%"
                        updateStatusView?.text = updateStatus
                    }
                }
            }
            updateHandler.post {
                if (isFinishing || isDestroyed || token != updateTask) return@post
                updateBusy = false
                result.onSuccess { file ->
                    updateError = false
                    updateFile = file
                    updateStatus = "Downloaded and SHA-256 verified. Tap Install update to hand it to Android's installer."
                }.onFailure { error ->
                    updateError = true
                    updateStatus = "Download failed: ${friendlyUpdateError(error)}"
                }
                renderContent()
            }
        }
    }

    private fun installUpdate() {
        val file = updateFile ?: return
        val info = updateInfo
        if (info != null && !NitroUpdates.verifyDownloaded(file, info)) {
            updateFile = null
            updateError = true
            updateStatus = "The downloaded file no longer matches its SHA-256 hash. Please download it again."
            runCatching { file.delete() }
            renderContent()
            return
        }
        val result = NitroUpdates.install(this, file)
        if (result.isFailure) {
            val message = result.exceptionOrNull()?.message ?: "Couldn't open Android's installer."
            updateError = true
            updateStatus = message
            toast(message)
            renderContent()
        }
    }

    private fun friendlyUpdateError(error: Throwable): String {
        val raw = (error.message ?: error.javaClass.simpleName).trim()
        val lower = raw.lowercase(Locale.US)
        return when {
            lower.contains("unable to resolve host") || lower.contains("unknownhost") -> "no internet connection, or GitHub can't be reached."
            lower.contains("timed out") || lower.contains("timeout") -> "the update server took too long to answer. Try again."
            lower.contains("http 404") -> "the update manifest isn't published yet. Use Open download page instead."
            else -> raw.take(160)
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching { openScreen(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { toast("No browser is available to open that link.") }
    }

    override fun onDestroy() {
        updateTask++
        updateHandler.removeCallbacksAndMessages(null)
        updateExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun renderAbout() {
        val card = sectionCard("ABOUT", null)
        cardTitle(card, NitroEdition.productName)
        val buildLabel = BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ") · " +
            if (BuildConfig.DEBUG) "debug build" else "release build"
        card.addView(NitroUi.text(this, buildLabel, 13f, palette.ink, medium = true).apply {
            setPadding(dp(2), dp(2), 0, 0)
        })
        card.addView(NitroUi.text(this, "Edition: ${BuildConfig.EDITION}", 12f, palette.soft).apply {
            setPadding(dp(2), dp(4), 0, 0)
        })
        val device = "${Build.MANUFACTURER.trim().replaceFirstChar { it.uppercase() }} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        card.addView(NitroUi.text(this, device, 12f, palette.soft).apply {
            setPadding(dp(2), dp(3), 0, 0)
        })
        card.addView(NitroUi.text(this, "Package: $packageName", 12f, palette.soft).apply {
            setPadding(dp(2), dp(3), 0, 0)
        })
        cardNote(
            card,
            if (NitroEdition.isTvOnly) {
                "NITRO TV is an app shell that runs on Android TV, not a ROM or firmware replacement. " +
                    "Protected controls open Android TV's own surfaces, and device-only paths such as D-pad focus, " +
                    "Home-role prompts and quick controls must be verified on a real TV or box."
            } else {
                "This remaster is built from source with honest host integration. Protected controls open Android's own surfaces, " +
                    "and device-only paths such as role prompts, incoming calls, flashlight and brightness must be verified on a real phone."
            },
            top = 10
        )
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
            setPadding(0, dp(12), 0, 0)
        }
        row.addView(NitroUi.pillButton(this, darkTheme, palette, "Android settings") {
            safeStart(Intent(android.provider.Settings.ACTION_SETTINGS))
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(5) })
        row.addView(NitroUi.pillButton(this, darkTheme, palette, "App info") {
            NitroApps.openAppInfo(this, packageName)
                .onFailure { toast("Couldn't open app info.") }
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(5) })
        card.addView(row)
    }

    private fun openWidgetEditor() {
        if (widgetEditor != null) return
        val editor = NitroWidgetEditor(this, darkTheme, palette, editorCallbacks)
        widgetEditor = editor
        editor.open(overlayHost)
    }

    @Deprecated("Activity results for the city picker and role requests")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CITY || requestCode == REQUEST_ROLE) {
            renderContent()
        }
    }

    @Deprecated("Back handling for the widget editor overlay")
    override fun onBackPressed() {
        val editor = widgetEditor
        if (editor != null) {
            editor.dismiss()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        if (justCreated) {
            justCreated = false
            return
        }
        if (::content.isInitialized) renderContent()
    }

    private fun safeStart(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure { toast("This device does not provide that destination.") }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val KEY_SCROLL = "settings_scroll"
        private const val REQUEST_CITY = 4301
        private const val REQUEST_ROLE = 7001
    }
}
