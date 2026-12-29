package dev.nitroos

import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * NITRO Mobile remaster: wallpaper-led glass home with live clock, live Open-Meteo
 * weather, real quick controls, reorderable widgets and a categorised app library entry.
 * Android stays responsible for system UI, calls and app execution.
 */
class NitroHomeActivity : NitroBaseActivity() {
    private lateinit var root: NitroRootLayout
    private lateinit var overlayHost: FrameLayout
    private lateinit var backdropImage: ImageView
    private lateinit var auraView: NitroAuraView
    private var island: NitroIsland? = null
    private var pinnedEntrancePlayed = false
    private lateinit var widgetColumn: LinearLayout
    private lateinit var pinnedSection: LinearLayout
    private lateinit var pinnedRow: LinearLayout
    private lateinit var pinnedGrid: LinearLayout
    private lateinit var pinnedScroll: HorizontalScrollView
    private lateinit var pinnedHeaderTitle: TextView
    private lateinit var pinnedHeaderHint: TextView
    private lateinit var homeLayer: LinearLayout

    private var clockTimeText: TextView? = null
    private var clockDateText: TextView? = null
    private var clockCard: LinearLayout? = null
    private var weatherContainer: LinearLayout? = null
    private var smartHeroWeatherTemp: TextView? = null
    private var smartHeroWeatherCondition: TextView? = null
    private var smartHeroWeatherIcon: NitroIconView? = null
    private var smartAlarmText: TextView? = null
    private var quickFlash: QuickItem? = null
    private var quickDnd: QuickItem? = null

    private var smartStyle = true
    private var pinnedGridSignature = ""
    private var wallpaperId: Int = -1
    private var entranceCounter = 0

    private var wallpaperTint: Int = NitroTints.clock
    private var apps: List<NitroApp> = emptyList()
    private var appsLoading = false
    private var appsError: String? = null

    private lateinit var weatherRepo: NitroWeatherRepository
    private var weatherCity: WeatherCity? = null
    private var weatherSnapshot: WeatherSnapshot? = null
    private var weatherLoading = false
    private var weatherError: String? = null
    private var weatherToken = 0

    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var controlsPanel: NitroControlsPanel? = null
    private var widgetEditor: NitroWidgetEditor? = null

    private var appliedThemeSignature = ""
    private var homeSignatureValue = ""
    private var citySignatureValue = ""

    private val clockTicker = object : Runnable {
        override fun run() {
            updateClockText()
            handler.postDelayed(this, 15_000L)
        }
    }
    private val torchListener: () -> Unit = { refreshQuickControls() }

    private val controlsCallbacks = object : OverlayCallbacks {
        override fun onClosed() {
            controlsPanel = null
        }

        override fun onEditWidgets() {
            openWidgetEditor()
        }

        override fun onOpenSettings() {
            openScreen(Intent(this@NitroHomeActivity, NitroSettingsActivity::class.java))
        }
    }

    private val editorCallbacks = object : OverlayCallbacks {
        override fun onClosed() {
            widgetEditor = null
            homeSignatureValue = computeHomeSignature()
            renderWidgets()
        }

        override fun onEditWidgets() {}
        override fun onOpenSettings() {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isTelevision()) {
            startActivity(Intent(this, NitroTvActivity::class.java))
            finish()
            return
        }
        if (!NitroSetupPreferences.isComplete(this)) {
            startActivity(Intent(this, NitroOnboardingActivity::class.java))
            finish()
            return
        }
        NitroHostControls.init(applicationContext)
        smartStyle = NitroSetupPreferences.homeStyle(this) == NitroSetupPreferences.HOME_SMART
        wallpaperId = currentWallpaperId()
        weatherRepo = NitroWeatherRepository(this)
        weatherCity = NitroHomeStore.city(this)
        weatherSnapshot = NitroHomeStore.weather(this)
        val backdrop = NitroBackdrop.load(this, darkTheme, crisp = smartStyle)
        wallpaperTint = backdrop.tint
        appliedThemeSignature = NitroTheme.signature(this)
        buildRoot(backdrop)
        homeSignatureValue = computeHomeSignature()
        citySignatureValue = computeCitySignature()
        renderWidgets()
        renderPinnedSection()
        updateClockText()
        refreshWeather(force = false)
        loadApps()
    }

    private fun computeHomeSignature(): String {
        val widgets = WidgetLayout.encodeOrder(NitroHomeStore.widgetOrder(this)) + "|" +
            WidgetLayout.encodeDisabled(NitroHomeStore.disabledWidgets(this))
        val pinned = NitroHomeStore.pinned(this).sorted().joinToString(",")
        val hidden = NitroHomeStore.hidden(this).sorted().joinToString(",")
        return listOf(
            NitroTheme.signature(this),
            NitroSetupPreferences.layout(this),
            NitroSetupPreferences.iconStyle(this),
            NitroSetupPreferences.homeStyle(this),
            widgets, pinned, hidden
        ).joinToString("#")
    }

    private fun currentWallpaperId(): Int =
        runCatching { WallpaperManager.getInstance(this).getWallpaperId(WallpaperManager.FLAG_SYSTEM) }
            .getOrDefault(-1)

    private fun computeCitySignature(): String {
        val city = NitroHomeStore.city(this) ?: return "none"
        return "${city.name}|${city.latitude}|${city.longitude}"
    }

    private fun buildRoot(backdrop: NitroBackdrop.Backdrop) {
        root = NitroRootLayout(this)
        backdropImage = ImageView(this).apply {
            contentDescription = null
            scaleX = 1.09f
            scaleY = 1.09f
        }
        NitroBackdrop.applyTo(backdropImage, backdrop, darkTheme)
        root.addView(backdropImage, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        val scrim = View(this).apply {
            background = NitroBackdrop.scrimDrawable(darkTheme)
            alpha = if (smartStyle) 0.58f else 1f
        }
        root.addView(scrim, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        auraView = NitroAuraView(this).apply {
            setColors(palette.accent, palette.accentSecond, wallpaperTint, darkTheme)
        }
        root.addView(auraView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        overlayHost = FrameLayout(this)
        root.addView(overlayHost, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.onTouchPoint = { x, y ->
            auraView.nudge(x, y)
            val w = root.width.coerceAtLeast(1)
            val h = root.height.coerceAtLeast(1)
            val nx = (x / w - 0.5f).coerceIn(-0.5f, 0.5f)
            val ny = (y / h - 0.5f).coerceIn(-0.5f, 0.5f)
            backdropImage.translationX = -nx * dpF(20f)
            backdropImage.translationY = -ny * dpF(16f)
        }
        root.onSwipeUpFromBottom = { openLibrary(focusSearch = false) }
        root.onEdgeSwipeRight = { openLibrary(focusSearch = false) }
        applyInsets(overlayHost)
        homeLayer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        overlayHost.addView(homeLayer, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        installIsland()

        // Top bar
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(6))
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.glass(this@NitroHomeActivity, darkTheme, null, 0f, 24, 0.95f)
            setPadding(dp(7), dp(6), dp(14), dp(6))
        }
        val monogram = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(palette.accent, palette.accentSecond)
            ).apply {
                cornerRadius = dpF(14f)
                setStroke(dp(1), NitroUi.argb(110, 255, 255, 255))
            }
            addView(NitroUi.text(this@NitroHomeActivity, "N", 13f, palette.onAccent, medium = true, gravity = Gravity.CENTER),
                FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
        }
        brand.addView(monogram)
        brand.addView(NitroUi.text(this, "NITRO", 12.5f, palette.ink, medium = true).apply {
            letterSpacing = 0.16f
            setPadding(dp(9), 0, 0, 0)
        })
        top.addView(brand, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)
        ))
        top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        val editButton = NitroUi.iconButton(this, darkTheme, palette, NitroIcon.EDIT, "Edit widgets") { openWidgetEditor() }
        top.addView(editButton, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(6) })
        val controlsButton = NitroUi.iconButton(this, darkTheme, palette, NitroIcon.SETTINGS, "Open control panel") { openControls() }
        top.addView(controlsButton, LinearLayout.LayoutParams(dp(48), dp(48)))
        top.alpha = 0f
        homeLayer.addView(top)
        top.post { NitroMotion.enter(top, delay = 0L, fromY = -10f, fromScale = 1f, duration = 420L) }

        // Scroll area
        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = false
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(14))
        }
        widgetColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(widgetColumn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        pinnedSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        val pinnedHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(8))
        }
        pinnedHeaderTitle = NitroUi.text(this, "Pinned", 13f, palette.soft, medium = true)
        pinnedHeader.addView(pinnedHeaderTitle,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        pinnedHeaderHint = NitroUi.text(this, "Library → long-press to edit", 11.5f, palette.faint, gravity = Gravity.END)
        pinnedHeader.addView(pinnedHeaderHint)
        pinnedSection.addView(pinnedHeader)
        pinnedScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
        }
        pinnedRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        pinnedScroll.addView(pinnedRow, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        pinnedSection.addView(pinnedScroll)
        pinnedGrid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        pinnedSection.addView(pinnedGrid, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        body.addView(pinnedSection, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2) })

        scroll.addView(body, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        homeLayer.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        // Search pill opens the categorised app library
        val searchPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(14), 0)
            background = NitroUi.rippleWrap(
                NitroUi.glass(this@NitroHomeActivity, darkTheme, palette.accent, 0.16f, 26, 1.0f),
                NitroUi.withAlpha(palette.ink, 36)
            )
            contentDescription = if (smartStyle) "Smart search: search apps and categories" else "Search apps in the library"
            isClickable = true
            isFocusable = true
            setOnClickListener { openLibrary(focusSearch = true) }
            NitroMotion.press(this, scale = 0.975f)
        }
        searchPill.addView(NitroIconView(this).apply { icon = NitroIcon.SEARCH; tint = palette.soft },
            LinearLayout.LayoutParams(dp(20), dp(20)))
        searchPill.addView(NitroUi.text(this, if (smartStyle) "Smart search" else "Search apps", 14.5f, palette.soft).apply {
            setPadding(dp(10), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        searchPill.addView(NitroUi.text(this, if (smartStyle) "Apps · Categories" else "Library", 12f, palette.soft, medium = true))
        searchPill.alpha = 0f
        homeLayer.addView(searchPill, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ).apply {
            leftMargin = dp(18); rightMargin = dp(18); topMargin = dp(4)
        })
        searchPill.post { NitroMotion.enter(searchPill, delay = 210L, fromY = 14f, fromScale = 0.98f, duration = 460L) }

        // Dock
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(7), dp(6), dp(7))
            background = NitroUi.glass(this@NitroHomeActivity, darkTheme, wallpaperTint, 0.18f, 34, 1.2f)
        }
        dock.addView(dockItem("Phone", NitroIcon.PHONE, NitroTints.phone) { openDialer() },
            LinearLayout.LayoutParams(0, dp(74), 1f))
        dock.addView(dockItem("Messages", NitroIcon.MESSAGE, NitroTints.messages) {
            launchShortcut("Messages", NitroApps.smsIntent())
        }, LinearLayout.LayoutParams(0, dp(74), 1f))
        dock.addView(dockItem("Browser", NitroIcon.GLOBE, NitroTints.browser) {
            launchShortcut("Browser", NitroApps.browserIntent())
        }, LinearLayout.LayoutParams(0, dp(74), 1f))
        dock.addView(dockItem("Camera", NitroIcon.CAMERA, NitroTints.camera) {
            launchShortcut("Camera", NitroApps.cameraIntent())
        }, LinearLayout.LayoutParams(0, dp(74), 1f))
        val dockItems = (0 until dock.childCount).map { dock.getChildAt(it) }
        dock.post {
            dockItems.forEachIndexed { index, item ->
                NitroMotion.enter(item, delay = 180L + index * 55L, fromY = 18f, fromScale = 0.94f)
            }
        }
        homeLayer.addView(dock, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(88)
        ).apply {
            leftMargin = dp(18); rightMargin = dp(18); topMargin = dp(8); bottomMargin = dp(10)
        })
        setContentView(root)
    }

    private fun installIsland() {
        if (island != null) return
        val controller = NitroIsland(this, overlayHost, darkTheme, palette)
        with(controller.callbacks) {
            weather = { weatherSnapshot }
            onChooseCity = { openWeatherCityPicker() }
            onOpenControls = { openControls() }
            onOpenSettings = { runCatching { openScreen(Intent(this@NitroHomeActivity, NitroSettingsActivity::class.java)) } }
            onOpenLibrary = { openLibrary(focusSearch = false) }
            onOpenWidgetEditor = { openWidgetEditor() }
            onOpenDialer = { openDialer() }
            onOpenBatterySettings = {
                launchShortcut("Battery settings", Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
            }
        }
        controller.install()
        island = controller
    }

    private fun dockItem(label: String, icon: NitroIcon, tint: Int, onClick: () -> Unit): LinearLayout {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            contentDescription = "Open $label"
            isClickable = true
            isFocusable = true
            background = NitroUi.rippleWrap(
                NitroUi.solid(this@NitroHomeActivity, Color.TRANSPARENT, 22),
                NitroUi.withAlpha(palette.ink, 36)
            )
            setOnClickListener { onClick() }
            NitroMotion.press(this, scale = 0.9f)
        }
        val tile = FrameLayout(this).apply {
            background = vividTile(tint, 17)
            addView(NitroIconView(this@NitroHomeActivity).apply {
                this.icon = icon
                this.tint = Color.WHITE
            }, FrameLayout.LayoutParams(dp(25), dp(25), Gravity.CENTER))
        }
        item.addView(tile, LinearLayout.LayoutParams(dp(48), dp(48)))
        item.addView(NitroUi.text(this, label, 10.5f, palette.soft, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(4), 0, 0)
        })
        return item
    }

    private fun vividTile(tint: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                NitroUi.blend(tint, Color.WHITE, 0.22f),
                NitroUi.blend(tint, Color.BLACK, 0.14f)
            )
        ).apply {
            cornerRadius = dpF(radiusDp.toFloat())
            setStroke(dp(1), NitroUi.argb(120, 255, 255, 255))
        }

    // ---------------------------------------------------------------------------------
    // Widgets
    // ---------------------------------------------------------------------------------

    private fun renderWidgets() {
        widgetColumn.removeAllViews()
        clockTimeText = null
        clockDateText = null
        clockCard = null
        weatherContainer = null
        smartHeroWeatherTemp = null
        smartHeroWeatherCondition = null
        smartHeroWeatherIcon = null
        smartAlarmText = null
        quickFlash = null
        quickDnd = null
        val visible = WidgetLayout.visible(NitroHomeStore.widgetOrder(this), NitroHomeStore.disabledWidgets(this))
        if (visible.isEmpty()) {
            val hint = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(18), dp(18), dp(18))
                background = NitroUi.rippleWrap(
                    NitroUi.glass(this@NitroHomeActivity, darkTheme, wallpaperTint, 0.25f, 26, 1.0f),
                    NitroUi.withAlpha(palette.ink, 36)
                )
                isClickable = true
                isFocusable = true
                contentDescription = "All widgets are hidden. Open widget editor."
                setOnClickListener { openWidgetEditor() }
            }
            hint.addView(NitroUi.text(this, "All widgets are hidden.", 16f, palette.ink, medium = true))
            hint.addView(NitroUi.text(this, "Tap to open the widget editor and bring one back.", 12.5f, palette.soft).apply {
                setPadding(0, dp(4), 0, 0)
            })
            hint.alpha = 0f
            widgetColumn.addView(hint, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            widgetColumn.post { NitroMotion.enter(hint, fromY = 24f) }
            updateClockText()
            return
        }
        val cards = mutableListOf<View>()
        if (smartStyle && WidgetKind.CLOCK in visible) {
            // Smart Home: one wallpaper-first hero merges clock, date, weather and the next alarm.
            cards.add(buildSmartHero(includeWeather = WidgetKind.WEATHER in visible))
            visible.forEach { kind ->
                if (kind == WidgetKind.CLOCK || kind == WidgetKind.WEATHER) return@forEach
                cards.add(buildHomeWidget(kind))
            }
        } else {
            visible.forEach { kind -> cards.add(buildHomeWidget(kind)) }
        }
        cards.forEachIndexed { index, card ->
            card.alpha = 0f
            widgetColumn.addView(card, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) })
            widgetColumn.post { NitroMotion.enter(card, delay = index * 85L, fromY = 28f) }
        }
        refreshQuickControls()
        updateClockText()
        updateSmartHero()
    }

    private fun buildHomeWidget(kind: WidgetKind): View = when (kind) {
        WidgetKind.CLOCK -> buildClockWidget()
        WidgetKind.WEATHER -> buildWeatherWidget()
        WidgetKind.CONTROLS -> buildControlsWidget()
    }

    /** Wallpaper-first Smart Launcher style hero: big clock + date, weather and next alarm. */
    private fun buildSmartHero(includeWeather: Boolean): LinearLayout {
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(4))
        }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isBaselineAligned = false
        }
        val clockBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            isFocusable = true
            contentDescription = "Clock. Opens alarm clock."
            background = NitroUi.rippleWrap(
                NitroUi.solid(this@NitroHomeActivity, Color.TRANSPARENT, 24),
                NitroUi.withAlpha(palette.ink, 30)
            )
            setPadding(dp(4), dp(2), dp(10), dp(2))
            setOnClickListener { launchShortcut("Clock", Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
            NitroMotion.press(this, scale = 0.97f)
        }
        val time = NitroUi.text(this, "00:00", 72f, palette.ink, light = true).apply {
            letterSpacing = -0.04f
        }
        val date = NitroUi.text(this, "", 15.5f, palette.ink, medium = true).apply {
            setPadding(dp(4), dp(2), 0, 0)
        }
        clockBlock.addView(time)
        clockBlock.addView(date)
        clockCard = clockBlock
        clockTimeText = time
        clockDateText = date
        topRow.addView(clockBlock, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        if (includeWeather) {
            topRow.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            val weatherBlock = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
                isClickable = true
                isFocusable = true
                background = NitroUi.rippleWrap(
                    NitroUi.glass(this@NitroHomeActivity, darkTheme, wallpaperTint, 0.22f, 22, 0.95f),
                    NitroUi.withAlpha(palette.ink, 30)
                )
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener { openWeatherCityPicker() }
                NitroMotion.press(this, scale = 0.96f)
            }
            val tempRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isBaselineAligned = false
            }
            val temp = NitroUi.text(this, "--°", 26f, palette.ink, medium = true)
            val icon = NitroIconView(this).apply {
                this.icon = NitroIcon.PARTLY_CLOUDY
                tint = palette.ink
            }
            tempRow.addView(temp)
            tempRow.addView(icon, LinearLayout.LayoutParams(dp(30), dp(30)).apply { leftMargin = dp(4) })
            val condition = NitroUi.text(this, "", 11.5f, palette.soft, gravity = Gravity.END)
            weatherBlock.addView(tempRow)
            weatherBlock.addView(condition)
            smartHeroWeatherTemp = temp
            smartHeroWeatherCondition = condition
            smartHeroWeatherIcon = icon
            topRow.addView(weatherBlock)
        }
        hero.addView(topRow)

        val alarmRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            background = NitroUi.rippleWrap(
                NitroUi.glass(this@NitroHomeActivity, darkTheme, palette.accent, 0.14f, 22, 0.95f),
                NitroUi.withAlpha(palette.ink, 30)
            )
            setPadding(dp(14), dp(7), dp(12), dp(7))
            setOnClickListener { launchShortcut("Clock", Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
            NitroMotion.press(this, scale = 0.98f)
        }
        val dot = View(this).apply { background = NitroUi.solid(this@NitroHomeActivity, palette.accent, 4) }
        alarmRow.addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)).apply { rightMargin = dp(8) })
        val alarm = NitroUi.text(this, "No alarm set", 12.5f, palette.ink, medium = true)
        alarmRow.addView(alarm, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        alarmRow.addView(NitroUi.text(this, "Alarms ›", 12f, palette.soft, medium = true))
        smartAlarmText = alarm
        hero.addView(alarmRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) })
        return hero
    }

    private fun updateSmartHero() {
        val temp = smartHeroWeatherTemp
        if (temp == null) {
            updateAlarmText()
            return
        }
        val snapshot = weatherSnapshot
        val city = weatherCity
        val condition = snapshot?.let { WeatherCodes.condition(it.weatherCode) }
        temp.text = if (snapshot != null) WeatherCodes.temperature(snapshot.temperatureC) else "--°"
        smartHeroWeatherCondition?.text = when {
            snapshot != null -> (condition?.label ?: "Weather") + if (weatherLoading) " · updating" else ""
            city == null -> "Add city"
            weatherLoading -> "Updating…"
            else -> "Tap to update"
        }
        smartHeroWeatherIcon?.icon = condition?.let { weatherIcon(it) } ?: NitroIcon.PARTLY_CLOUDY
        updateAlarmText()
    }

    private fun updateAlarmText() {
        val alarm = smartAlarmText ?: return
        val trigger = runCatching {
            (getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.nextAlarmClock?.triggerTime
        }.getOrNull()
        if (trigger != null) {
            val pattern = if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm a"
            val label = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(trigger))
            alarm.text = "Next alarm · $label"
            alarm.contentDescription = "Next alarm at $label. Opens alarm clock."
        } else {
            alarm.text = "No alarm set · tap to add"
            alarm.contentDescription = "No alarm set. Opens alarm clock."
        }
    }

    private fun buildClockWidget(): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = NitroUi.rippleWrap(
                NitroUi.glass(this@NitroHomeActivity, darkTheme, wallpaperTint, 0.34f, 30, 1.02f),
                NitroUi.withAlpha(palette.ink, 36)
            )
            isClickable = true
            isFocusable = true
            setOnClickListener {
                launchShortcut("Clock", Intent(AlarmClock.ACTION_SHOW_ALARMS))
            }
            NitroMotion.press(this, scale = 0.975f)
        }
        val time = NitroUi.text(this, "00:00", 66f, palette.ink, light = true).apply {
            letterSpacing = -0.03f
        }
        val date = NitroUi.text(this, "", 15f, palette.soft, medium = true).apply {
            setPadding(0, dp(2), 0, 0)
        }
        card.addView(time)
        card.addView(date)
        clockCard = card
        clockTimeText = time
        clockDateText = date
        return card
    }

    private fun buildWeatherWidget(): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(18))
            isClickable = true
            isFocusable = true
            setOnClickListener { openWeatherCityPicker() }
            NitroMotion.press(this, scale = 0.985f)
        }
        weatherContainer = card
        renderWeatherInto(card)
        return card
    }

    private fun renderWeatherInto(card: LinearLayout) {
        card.removeAllViews()
        val snapshot = weatherSnapshot
        val condition = snapshot?.let { WeatherCodes.condition(it.weatherCode) } ?: WeatherCondition.UNKNOWN
        val tint = if (snapshot != null) NitroTints.weather(condition, snapshot.isDay) else NitroTints.weather
        val strength = if (snapshot != null) 0.55f else 0.34f
        card.background = NitroUi.rippleWrap(
            NitroUi.glass(this, darkTheme, tint, strength, 30, 1.06f),
            NitroUi.withAlpha(if (darkTheme) Color.WHITE else Color.BLACK, 36)
        )
        val city = weatherCity

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = snapshot?.cityName ?: city?.displayName() ?: "Weather"
        header.addView(NitroUi.text(this, title, 13.5f, palette.ink, medium = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (city != null) {
            header.addView(NitroUi.iconButton(
                this, darkTheme, palette, NitroIcon.REFRESH,
                if (weatherLoading) "Updating weather" else "Refresh weather", 44
            ) { refreshWeather(force = true) })
        }
        card.addView(header)

        when {
            city == null -> {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(6), 0, 0)
                }
                row.addView(NitroIconView(this).apply { icon = NitroIcon.PARTLY_CLOUDY; this.tint = palette.ink },
                    LinearLayout.LayoutParams(dp(52), dp(52)))
                val texts = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(14), 0, 0, 0)
                }
                texts.addView(NitroUi.text(this, "Choose a city", 22f, palette.ink, medium = true))
                texts.addView(NitroUi.text(this, "Live conditions from Open-Meteo. NITRO never asks for your location.", 12.5f, palette.soft).apply {
                    setPadding(0, dp(4), 0, 0)
                })
                row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                card.addView(row)
                val button = NitroUi.pillButton(this, darkTheme, palette, "Choose city", primary = true) {
                    openWeatherCityPicker()
                }
                card.addView(button, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)
                ).apply { topMargin = dp(10) })
            }
            snapshot == null && weatherLoading -> {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(16), 0, dp(16))
                }
                val progress = ProgressBar(this).apply {
                    isIndeterminate = true
                    indeterminateTintList = ColorStateList.valueOf(palette.ink)
                }
                row.addView(progress, LinearLayout.LayoutParams(dp(30), dp(30)))
                row.addView(NitroUi.text(this, "Updating weather for ${city.displayName()}…", 14F, palette.ink, medium = true).apply {
                    setPadding(dp(12), 0, 0, 0)
                })
                card.addView(row)
            }
            snapshot == null -> {
                val error = weatherError
                if (error != null) {
                    card.addView(NitroUi.text(this, "Couldn't load weather", 19f, palette.ink, medium = true).apply {
                        setPadding(0, dp(8), 0, 0)
                    })
                    card.addView(NitroUi.text(this, error, 12.5f, palette.soft).apply {
                        setPadding(0, dp(4), 0, 0)
                    })
                    val button = NitroUi.pillButton(this, darkTheme, palette, "Retry", primary = true) {
                        refreshWeather(force = true)
                    }
                    card.addView(button, LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)
                    ).apply { topMargin = dp(10) })
                } else {
                    card.addView(NitroUi.text(this, "Weather is ready to update.", 16f, palette.ink, medium = true).apply {
                        setPadding(0, dp(10), 0, 0)
                    })
                    val button = NitroUi.pillButton(this, darkTheme, palette, "Update", primary = true) {
                        refreshWeather(force = true)
                    }
                    card.addView(button, LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)
                    ).apply { topMargin = dp(10) })
                }
            }
            else -> {
                val hero = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(2), 0, 0)
                }
                val left = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                }
                left.addView(NitroUi.text(this, WeatherCodes.temperature(snapshot.temperatureC), 58f, palette.ink, light = true))
                left.addView(NitroUi.text(this, condition.label, 15f, palette.ink, medium = true))
                left.addView(NitroUi.text(
                    this,
                    "H ${WeatherCodes.temperature(snapshot.highC)} · L ${WeatherCodes.temperature(snapshot.lowC)} · Feels ${WeatherCodes.temperature(snapshot.feelsLikeC)}",
                    12.5f, palette.soft
                ).apply { setPadding(0, dp(5), 0, 0) })
                hero.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                hero.addView(NitroIconView(this).apply {
                    icon = weatherIcon(condition); this.tint = palette.ink
                }, LinearLayout.LayoutParams(dp(64), dp(64)))
                card.addView(hero)
                val footer = when {
                    weatherLoading -> "Updating…"
                    weatherError != null -> "Updated ${timeOf(snapshot.updatedAt)} · ${weatherError}"
                    else -> "Wind ${WeatherCodes.wind(snapshot.windKmh)} · Updated ${timeOf(snapshot.updatedAt)}"
                }
                card.addView(NitroUi.text(this, footer, 11.5f, palette.soft).apply {
                    setPadding(0, dp(8), 0, 0)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                })
            }
        }
        card.contentDescription = when {
            city == null -> "Weather. Choose a city to see live conditions."
            snapshot != null -> "Weather for ${snapshot.cityName}. ${WeatherCodes.temperature(snapshot.temperatureC)}, ${condition.label}."
            weatherLoading -> "Weather. Updating."
            else -> "Weather. ${weatherError ?: "Ready to update."}"
        }
    }

    private fun weatherIcon(condition: WeatherCondition): NitroIcon = when (condition) {
        WeatherCondition.CLEAR -> NitroIcon.SUN
        WeatherCondition.PARTLY_CLOUDY -> NitroIcon.PARTLY_CLOUDY
        WeatherCondition.CLOUDY -> NitroIcon.CLOUD
        WeatherCondition.FOG -> NitroIcon.FOG
        WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> NitroIcon.RAIN
        WeatherCondition.SNOW -> NitroIcon.SNOW
        WeatherCondition.THUNDER -> NitroIcon.THUNDER
        WeatherCondition.UNKNOWN -> NitroIcon.UNKNOWN
    }

    private fun timeOf(timestamp: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))

    private data class QuickItem(
        val box: LinearLayout,
        val iconBox: FrameLayout,
        val glyph: NitroIconView,
        val label: TextView,
        val tint: Int
    )

    private fun buildControlsWidget(): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = NitroUi.glass(this@NitroHomeActivity, darkTheme, wallpaperTint, 0.28f, 30, 1.0f)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(4))
        }
        header.addView(NitroUi.text(this, "Quick controls", 12.5f, palette.soft, medium = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(NitroUi.text(this, "Tap to toggle or open", 11f, palette.faint))
        card.addView(header)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isBaselineAligned = false
        }
        val flash = buildQuickItem("Flashlight", NitroIcon.FLASHLIGHT, NitroTints.flashlight) {
            if (!NitroHostControls.torchAvailable) {
                toastMessage("This device has no available flashlight.")
            } else {
                NitroHostControls.setTorch(!NitroHostControls.torchOn).onFailure {
                    toastMessage(it.message ?: "Couldn't switch the flashlight.")
                    refreshQuickControls()
                }
            }
        }
        val dnd = buildQuickItem("Do Not Disturb", NitroIcon.MOON, NitroTints.dnd) {
            if (!NitroHostControls.dndAccessGranted(this)) {
                NitroHostControls.openDndAccessSettings(this).onFailure { toastMessage("Couldn't open notification access settings.") }
                toastMessage("Allow NITRO notification access, then return.")
            } else {
                NitroHostControls.setDnd(this, !NitroHostControls.dndActive(this)).onFailure {
                    toastMessage(it.message ?: "Couldn't change Do Not Disturb.")
                }
                refreshQuickControls()
            }
        }
        val wifi = buildQuickItem("Wi-Fi", NitroIcon.WIFI, NitroTints.wifi) {
            NitroHostControls.openWifi(this).onFailure { toastMessage("Couldn't open Wi-Fi controls.") }
        }
        val controls = buildQuickItem("Controls", NitroIcon.SETTINGS, NitroTints.controls) {
            openControls()
        }
        quickFlash = flash
        quickDnd = dnd
        row.addView(flash.box, LinearLayout.LayoutParams(0, dp(76), 1f))
        row.addView(dnd.box, LinearLayout.LayoutParams(0, dp(76), 1f))
        row.addView(wifi.box, LinearLayout.LayoutParams(0, dp(76), 1f))
        row.addView(controls.box, LinearLayout.LayoutParams(0, dp(76), 1f))
        card.addView(row)
        refreshQuickControls()
        return card
    }

    private fun buildQuickItem(label: String, icon: NitroIcon, tint: Int, onClick: () -> Unit): QuickItem {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = NitroUi.rippleWrap(
                NitroUi.solid(this@NitroHomeActivity, Color.TRANSPARENT, 20),
                NitroUi.withAlpha(palette.ink, 34)
            )
            setOnClickListener { onClick() }
            NitroMotion.press(this, scale = 0.9f)
        }
        val iconBox = FrameLayout(this).apply {
            background = NitroUi.solid(this@NitroHomeActivity, NitroUi.withAlpha(tint, 135), 16,
                NitroUi.withAlpha(Color.WHITE, 80))
        }
        val glyph = NitroIconView(this).apply {
            this.icon = icon
            this.tint = Color.WHITE
        }
        iconBox.addView(glyph, FrameLayout.LayoutParams(dp(23), dp(23), Gravity.CENTER))
        val labelView = NitroUi.text(this, label, 11f, palette.soft, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(6), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        box.addView(iconBox, LinearLayout.LayoutParams(dp(44), dp(44)))
        box.addView(labelView)
        return QuickItem(box, iconBox, glyph, labelView, tint)
    }

    private fun refreshQuickControls() {
        val flash = quickFlash
        if (flash != null) {
            val supported = NitroHostControls.torchAvailable
            val on = supported && NitroHostControls.torchOn
            styleQuickItem(flash, on, if (!supported) "Unavailable" else if (on) "On" else "Off")
            flash.box.contentDescription = "Flashlight. ${flash.label.text}"
        }
        val dnd = quickDnd
        if (dnd != null) {
            val granted = NitroHostControls.dndAccessGranted(this)
            val active = granted && NitroHostControls.dndActive(this)
            styleQuickItem(dnd, active, if (!granted) "Allow access" else if (active) "On" else "Off")
            dnd.box.contentDescription = "Do Not Disturb. ${dnd.label.text}"
        }
    }

    private fun styleQuickItem(item: QuickItem, active: Boolean, labelText: String) {
        item.label.text = labelText
        item.label.setTextColor(if (active) palette.ink else palette.soft)
        item.iconBox.background = if (active) {
            NitroUi.solid(this, NitroUi.withAlpha(item.tint, 240), 16, NitroUi.withAlpha(Color.WHITE, 170))
        } else {
            NitroUi.solid(this, NitroUi.withAlpha(item.tint, 135), 16, NitroUi.withAlpha(Color.WHITE, 80))
        }
        item.glyph.tint = Color.WHITE
    }

    private fun updateClockText() {
        val time = SimpleDateFormat(if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm", Locale.getDefault()).format(Date())
        val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
        clockTimeText?.text = time
        clockDateText?.text = date
        clockCard?.contentDescription = "Clock. $time, $date. Opens alarm clock."
        updateAlarmText()
    }

    // ---------------------------------------------------------------------------------
    // Weather
    // ---------------------------------------------------------------------------------

    private fun refreshWeather(force: Boolean) {
        val city = weatherCity ?: return
        if (weatherLoading) return
        val cached = weatherSnapshot
        if (!force && cached != null && !WeatherCodes.stale(cached.updatedAt, System.currentTimeMillis())) {
            renderWeatherOnly()
            return
        }
        weatherLoading = true
        weatherError = null
        weatherToken++
        val token = weatherToken
        renderWeatherOnly()
        weatherRepo.refresh(city) { result ->
            if (isFinishing || isDestroyed || token != weatherToken) return@refresh
            weatherLoading = false
            result.onSuccess {
                weatherSnapshot = it
                weatherError = null
            }.onFailure {
                weatherError = NitroWeatherRepository.friendlyError(it)
                if (weatherSnapshot == null) weatherSnapshot = weatherRepo.cached()
            }
            renderWeatherOnly()
            refreshQuickControls()
        }
    }

    private fun renderWeatherOnly() {
        weatherContainer?.let { renderWeatherInto(it) }
        updateSmartHero()
        island?.refresh()
    }

    private fun openWeatherCityPicker() {
        openScreenForResult(Intent(this, NitroWeatherCityActivity::class.java), REQUEST_CITY)
    }

    @Deprecated("Activity result for the weather city picker and role requests")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CITY && resultCode == Activity.RESULT_OK) {
            weatherCity = NitroHomeStore.city(this)
            weatherSnapshot = null
            weatherError = null
            weatherLoading = false
            weatherToken++
            citySignatureValue = computeCitySignature()
            renderWeatherOnly()
            refreshWeather(force = true)
        }
    }

    // ---------------------------------------------------------------------------------
    // Apps, pinned row and actions
    // ---------------------------------------------------------------------------------

    private fun loadApps() {
        if (appsLoading) return
        appsLoading = true
        appsError = null
        renderPinnedSection()
        NitroApps.loadAsync(applicationContext, executor, handler) { result ->
            if (isFinishing || isDestroyed) return@loadAsync
            appsLoading = false
            result.onSuccess {
                apps = it
                appsError = null
            }.onFailure {
                appsError = it.message ?: "Android didn't return an app list."
            }
            renderPinnedSection()
        }
    }

    private fun renderPinnedSection() {
        val pinned = NitroHomeStore.pinned(this)
        val hidden = NitroHomeStore.hidden(this)
        val iconStyle = NitroSetupPreferences.iconStyle(this)
        if (smartStyle) {
            renderSmartGrid(pinned, hidden, iconStyle)
            return
        }
        pinnedGrid.visibility = View.GONE
        pinnedScroll.visibility = View.VISIBLE
        pinnedHeaderTitle.text = "Pinned"
        pinnedHeaderHint.text = "Library → long-press to edit"
        if (pinned.isEmpty()) {
            pinnedSection.visibility = View.GONE
            return
        }
        pinnedSection.visibility = View.VISIBLE
        pinnedRow.removeAllViews()
        if (appsLoading && apps.isEmpty()) {
            pinnedRow.addView(NitroUi.text(this, "Loading pinned apps…", 12.5f, palette.soft).apply {
                setPadding(dp(4), dp(10), dp(4), dp(10))
            })
            return
        }
        val error = appsError
        if (error != null && apps.isEmpty()) {
            val wrap = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(4), dp(8), dp(4))
                background = NitroUi.glass(this@NitroHomeActivity, darkTheme, null, 0f, 22, 0.95f)
            }
            wrap.addView(NitroUi.text(this, "Couldn't load pinned apps.", 12.5f, palette.ink).apply {
                setPadding(0, dp(10), dp(10), dp(10))
            })
            val retry = NitroUi.pillButton(this, darkTheme, palette, "Retry", primary = false) { loadApps() }
            wrap.addView(retry, LinearLayout.LayoutParams(dp(84), dp(44)))
            pinnedRow.addView(wrap)
            return
        }
        val visibleApps = pinned.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
            .filterNot { it.packageName in hidden }
        if (visibleApps.isEmpty()) {
            pinnedRow.addView(NitroUi.text(this, "Pinned apps are hidden or no longer installed.", 12.5f, palette.soft).apply {
                setPadding(dp(4), dp(10), dp(4), dp(10))
            })
            return
        }
        visibleApps.forEach { app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(4), dp(6), dp(4), dp(4))
                isClickable = true
                isFocusable = true
                contentDescription = "Open ${app.label}. Long press for options."
                background = NitroUi.rippleWrap(
                    NitroUi.solid(this@NitroHomeActivity, Color.TRANSPARENT, 20),
                    NitroUi.withAlpha(palette.ink, 36)
                )
                setOnClickListener { launchApp(app) }
                setOnLongClickListener { showAppActions(this@NitroHomeActivity, app) { renderPinnedSection() }; true }
                NitroMotion.press(this, scale = 0.86f)
            }
            tile.addView(appIconView(this, app, 46, iconStyle, darkTheme))
            tile.addView(NitroUi.text(this, app.label, 11.5f, palette.ink, medium = true, gravity = Gravity.CENTER).apply {
                setPadding(0, dp(5), 0, 0)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(dp(70), LinearLayout.LayoutParams.WRAP_CONTENT))
            pinnedRow.addView(tile, LinearLayout.LayoutParams(dp(78), LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        if (!pinnedEntrancePlayed) {
            pinnedRow.post {
                pinnedEntrancePlayed = true
                (0 until pinnedRow.childCount).forEach { index ->
                    NitroMotion.pop(pinnedRow.getChildAt(index), delay = 60L + index * 34L)
                }
            }
        }
    }

    /** Smart Home: pinned apps (or a suggested starter set) in a 4-column icon grid. */
    private fun renderSmartGrid(pinned: Set<String>, hidden: Set<String>, iconStyle: String) {
        pinnedSection.visibility = View.VISIBLE
        pinnedScroll.visibility = View.GONE
        pinnedGrid.visibility = View.VISIBLE
        pinnedGrid.removeAllViews()
        val suggested = pinned.isEmpty()
        pinnedHeaderTitle.text = if (suggested) "Suggested apps" else "Home apps"
        pinnedHeaderHint.text = if (suggested) "Long-press to pin" else "4 columns · long-press to edit"
        if (appsLoading && apps.isEmpty()) {
            pinnedGridSignature = ""
            pinnedGrid.addView(NitroUi.text(this, "Loading apps…", 12.5f, palette.soft).apply {
                setPadding(dp(6), dp(10), 0, dp(10))
            })
            return
        }
        val error = appsError
        if (error != null && apps.isEmpty()) {
            pinnedGridSignature = ""
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(6), dp(6), dp(2), dp(6))
            }
            row.addView(NitroUi.text(this, "Couldn't load apps.", 12.5f, palette.ink).apply {
                setPadding(0, dp(8), dp(10), dp(8))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(NitroUi.pillButton(this, darkTheme, palette, "Retry", primary = false) { loadApps() },
                LinearLayout.LayoutParams(dp(92), dp(44)))
            pinnedGrid.addView(row)
            return
        }
        val gridApps = if (suggested) suggestedApps(hidden) else pinned
            .mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
            .filterNot { it.packageName in hidden }
        if (gridApps.isEmpty()) {
            pinnedGridSignature = ""
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = NitroUi.glass(this@NitroHomeActivity, darkTheme, wallpaperTint, 0.2f, 26, 0.98f)
            }
            empty.addView(NitroUi.text(this, "Your home grid is ready for apps.", 15f, palette.ink, medium = true))
            empty.addView(NitroUi.text(this, "Pin apps from the library and they appear here in a 4-column grid.", 12f, palette.soft).apply {
                setPadding(0, dp(4), 0, dp(10))
                setLineSpacing(dpF(2f), 1f)
            })
            empty.addView(NitroUi.pillButton(this, darkTheme, palette, "Open app library", primary = true) {
                openLibrary(focusSearch = false)
            }, LinearLayout.LayoutParams(dp(176), dp(44)))
            pinnedGrid.addView(empty)
            return
        }
        val signature = (if (suggested) "suggested:" else "pinned:") +
            gridApps.joinToString(",") { it.packageName } + "#" + iconStyle
        val animate = signature != pinnedGridSignature
        pinnedGridSignature = signature
        val tiles = mutableListOf<View>()
        gridApps.chunked(4).forEach { rowApps ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
            }
            rowApps.forEach { app ->
                val tile = buildGridTile(app, iconStyle)
                row.addView(tile, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                tiles.add(tile)
            }
            repeat(4 - rowApps.size) {
                row.addView(View(this).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO },
                    LinearLayout.LayoutParams(0, dp(1), 1f))
            }
            pinnedGrid.addView(row)
        }
        if (animate) {
            pinnedGrid.post {
                tiles.forEachIndexed { index, tile ->
                    NitroMotion.pop(tile, delay = 40L + index * 28L)
                }
            }
        }
    }

    private fun suggestedApps(hidden: Set<String>): List<NitroApp> {
        val counts = NitroHomeStore.launchCounts(this)
        val ranked = LaunchCounts.top(counts, 8).mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
        val fallback = apps.sortedBy { it.label.lowercase(Locale.getDefault()) }
        return (ranked + fallback).distinctBy { it.packageName }
            .filterNot { it.packageName in hidden }
            .take(8)
    }

    private fun buildGridTile(app: NitroApp, iconStyle: String): LinearLayout {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(10), dp(4), dp(8))
            isClickable = true
            isFocusable = true
            contentDescription = "Open ${app.label}. Long press for options."
            background = NitroUi.rippleWrap(
                NitroUi.solid(this@NitroHomeActivity, Color.TRANSPARENT, 24),
                NitroUi.withAlpha(palette.ink, 36)
            )
            setOnClickListener { launchApp(app) }
            setOnLongClickListener { showAppActions(this@NitroHomeActivity, app) { renderPinnedSection() }; true }
            NitroMotion.press(this, scale = 0.86f)
        }
        val holder = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
        }
        holder.addView(appIconView(this, app, 54, iconStyle, darkTheme),
            FrameLayout.LayoutParams(dp(54), dp(54), Gravity.CENTER))
        tile.addView(holder)
        tile.addView(NitroUi.text(this, app.label, 11.5f, palette.ink, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(6), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        return tile
    }

    private fun launchApp(app: NitroApp) {
        NitroApps.launch(this, app).onSuccess {
            NitroHomeStore.recordLaunch(this, app.packageName)
        }.onFailure {
            toastMessage("Couldn't open ${app.label}.")
        }
    }

    private fun launchShortcut(name: String, intent: Intent) {
        NitroApps.launchIntent(this, intent).onFailure {
            toastMessage("No app is available for ${name.lowercase(Locale.getDefault())}.")
        }
    }

    private fun openDialer() {
        runCatching { openScreen(Intent(this, NitroDialerActivity::class.java)) }
            .onFailure { toastMessage("Couldn't open the dialer.") }
    }

    private fun openLibrary(focusSearch: Boolean) {
        val intent = Intent(this, NitroLibraryActivity::class.java)
        if (focusSearch) intent.putExtra(NitroLibraryActivity.EXTRA_FOCUS_SEARCH, true)
        runCatching { openScreen(intent) }.onFailure { toastMessage("Couldn't open the app library.") }
    }

    // ---------------------------------------------------------------------------------
    // Overlays and lifecycle
    // ---------------------------------------------------------------------------------

    private fun openControls() {
        if (controlsPanel != null || widgetEditor != null) return
        val panel = NitroControlsPanel(this, darkTheme, palette, controlsCallbacks)
        controlsPanel = panel
        panel.open(overlayHost)
    }

    private fun openWidgetEditor() {
        if (widgetEditor != null) return
        val editor = NitroWidgetEditor(this, darkTheme, palette, editorCallbacks)
        widgetEditor = editor
        editor.open(overlayHost)
    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Back handling for overlays")
    override fun onBackPressed() {
        val editor = widgetEditor
        val panel = controlsPanel
        when {
            editor != null -> editor.dismiss()
            panel != null -> panel.dismiss()
            island?.collapseIfExpanded() == true -> {}
            else -> {
                @Suppress("DEPRECATION")
                super.onBackPressed()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!NitroSetupPreferences.isComplete(this)) return
        if (NitroTheme.signature(this) != appliedThemeSignature) {
            recreate()
            return
        }
        if (currentWallpaperId() != wallpaperId) {
            recreate()
            return
        }
        val signature = computeHomeSignature()
        if (signature != homeSignatureValue) {
            homeSignatureValue = signature
            renderWidgets()
            renderPinnedSection()
        }
        val citySignature = computeCitySignature()
        if (citySignature != citySignatureValue) {
            citySignatureValue = citySignature
            weatherCity = NitroHomeStore.city(this)
            weatherSnapshot = weatherRepo.cached()
            weatherError = null
            weatherLoading = false
            weatherToken++
            renderWeatherOnly()
            refreshWeather(force = true)
        } else if (weatherCity != null && (weatherSnapshot == null ||
                WeatherCodes.stale(weatherSnapshot!!.updatedAt, System.currentTimeMillis()))) {
            refreshWeather(force = false)
        }
        controlsPanel?.refreshFromHost()
        refreshQuickControls()
        renderPinnedSection()
        island?.setActive(true)
        island?.refresh()
        updateClockText()
        handler.removeCallbacks(clockTicker)
        handler.post(clockTicker)
    }

    override fun onPause() {
        island?.setActive(false)
        handler.removeCallbacks(clockTicker)
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        NitroHostControls.addTorchListener(torchListener)
    }

    override fun onStop() {
        NitroHostControls.removeTorchListener(torchListener)
        super.onStop()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        if (::weatherRepo.isInitialized) weatherRepo.shutdown()
        island?.destroy()
        island = null
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_CITY = 4102
    }
}

/** Shared app icon treatment that respects the Adaptive / Circular / Glass icon preference. */
internal fun appIconView(context: Context, app: NitroApp, sizeDp: Int, iconStyle: String, dark: Boolean): ImageView {
    val fallback = context.getDrawable(android.R.drawable.sym_def_app_icon)
    val view = ImageView(context).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        setImageDrawable(app.icon ?: fallback)
        contentDescription = null
    }
    when (iconStyle) {
        NitroSetupPreferences.ICON_CIRCULAR -> {
            view.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(NitroUi.argb(if (dark) 72 else 210, 255, 255, 255))
                setStroke(context.dp(1), NitroUi.argb(140, 255, 255, 255))
            }
            view.clipToOutline = true
            view.setPadding(context.dp(6), context.dp(6), context.dp(6), context.dp(6))
        }
        NitroSetupPreferences.ICON_GLASS -> {
            view.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    NitroUi.argb(if (dark) 96 else 236, 255, 255, 255),
                    NitroUi.argb(if (dark) 40 else 190, 232, 240, 255)
                )
            ).apply {
                cornerRadius = context.dpF(sizeDp * 0.27f)
                setStroke(context.dp(1), NitroUi.argb(if (dark) 92 else 172, 255, 255, 255))
            }
            view.clipToOutline = true
            val inset = context.dp((sizeDp * 0.16f).roundToInt().coerceAtLeast(4))
            view.setPadding(inset, inset, inset, inset)
        }
    }
    view.layoutParams = LinearLayout.LayoutParams(context.dp(sizeDp), context.dp(sizeDp))
    return view
}

/** Long-press action sheet shared by Home pinned apps and the App library. */
internal fun showAppActions(activity: Activity, app: NitroApp, onChanged: () -> Unit) {
    val pinned = app.packageName in NitroHomeStore.pinned(activity)
    val hidden = NitroHomeStore.isHidden(activity, app.packageName)
    val labels = arrayOf(
        if (pinned) "Unpin from Home" else "Pin to Home",
        if (hidden) "Show in library" else "Hide from NITRO",
        "App info",
        "Open app"
    )
    AlertDialog.Builder(activity).setTitle(app.label).setItems(labels) { _, which ->
        when (which) {
            0 -> {
                val updated = NitroHomeStore.pinned(activity).toMutableSet()
                if (pinned) updated.remove(app.packageName) else updated.add(app.packageName)
                if (NitroHomeStore.setPinned(activity, updated)) onChanged()
                else Toast.makeText(activity, "Couldn't save pinned apps.", Toast.LENGTH_SHORT).show()
            }
            1 -> {
                if (NitroHomeStore.setHidden(activity, app.packageName, !hidden)) onChanged()
                else Toast.makeText(activity, "Couldn't save hidden apps.", Toast.LENGTH_SHORT).show()
            }
            2 -> NitroApps.openAppInfo(activity, app.packageName)
                .onFailure { Toast.makeText(activity, "Couldn't open app info.", Toast.LENGTH_SHORT).show() }
            3 -> NitroApps.launch(activity, app)
                .onSuccess { NitroHomeStore.recordLaunch(activity, app.packageName) }
                .onFailure { Toast.makeText(activity, "Couldn't open ${app.label}.", Toast.LENGTH_SHORT).show() }
        }
    }.show()
}
