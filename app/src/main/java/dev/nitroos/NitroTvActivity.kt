package dev.nitroos

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** True on Android TV / Google TV devices, including boxes without a touchscreen. */
fun Context.isTelevision(): Boolean {
    val uiMode = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
    return uiMode == Configuration.UI_MODE_TYPE_TELEVISION ||
        packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
}

/**
 * TV app loader. Android TV apps usually expose CATEGORY_LEANBACK_LAUNCHER instead of
 * the phone CATEGORY_LAUNCHER, so both are queried and leanback entries win.
 */
object NitroTvApps {
    fun load(context: Context): List<NitroApp> {
        val pm = context.packageManager
        val byPackage = LinkedHashMap<String, NitroApp>()
        val categories = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        for (category in categories) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            val resolved = pm.queryIntentActivities(intent, 0)
            for (info in resolved) {
                val activity = info.activityInfo ?: continue
                val appInfo = activity.applicationInfo ?: continue
                val pkg = appInfo.packageName ?: continue
                if (pkg == context.packageName || byPackage.containsKey(pkg)) continue
                val label = runCatching { info.loadLabel(pm).toString().trim() }
                    .getOrNull()?.takeIf { it.isNotEmpty() } ?: pkg
                val appCategory = AppClassifier.categorize(pkg, label, appInfo.category)
                byPackage[pkg] = NitroApp(
                    packageName = pkg,
                    activityName = activity.name,
                    label = label,
                    category = appCategory,
                    androidCategory = appInfo.category,
                    icon = runCatching { info.loadIcon(pm) }.getOrNull()
                )
            }
        }
        return byPackage.values.sortedWith { a, b -> a.label.compareTo(b.label, ignoreCase = true) }
    }

    fun loadAsync(
        appContext: Context,
        executor: ExecutorService,
        handler: Handler,
        onResult: (Result<List<NitroApp>>) -> Unit
    ) {
        executor.execute {
            val result = runCatching { load(appContext) }
            handler.post { onResult(result) }
        }
    }
}

/**
 * NITRO TV: a D-pad-first glass launcher for Android TV, Google TV and TV boxes.
 * iPhone-style live capsule + floating dock, HarmonyOS-style large colour cards and an
 * aquamorphic ambient aura. Every tile is focusable, every action is a real host action.
 */
class NitroTvActivity : NitroBaseActivity() {
    private lateinit var root: FrameLayout
    private lateinit var backdropImage: ImageView
    private lateinit var auraView: NitroAuraView
    private lateinit var overlay: LinearLayout
    private lateinit var liveCapsule: LinearLayout
    private lateinit var capsuleTime: TextView
    private lateinit var capsuleMeta: TextView
    private lateinit var capsuleDot: View
    private lateinit var chipTemp: TextView
    private lateinit var chipCity: TextView
    private lateinit var chipIcon: NitroIconView
    private lateinit var heroTime: TextView
    private lateinit var heroSeconds: TextView
    private lateinit var heroDate: TextView
    private lateinit var dayMeter: NitroMeter
    private lateinit var weatherCard: LinearLayout
    private lateinit var appsScroll: HorizontalScrollView
    private lateinit var appsRow: LinearLayout
    private lateinit var appsStatus: TextView
    private lateinit var appsMeta: TextView

    private val appTiles = mutableListOf<View>()
    private val controlTiles = mutableListOf<View>()
    private val controlUpdaters = mutableListOf<() -> Unit>()
    private val dockTiles = mutableListOf<View>()
    private var welcomeLayer: View? = null
    private var welcomeButton: View? = null

    private var apps: List<NitroApp> = emptyList()
    private var appsLoading = false
    private var appsError: String? = null

    private var weatherRepo: NitroWeatherRepository? = null
    private var weatherCity: WeatherCity? = null
    private var weatherSnapshot: WeatherSnapshot? = null
    private var weatherLoading = false
    private var weatherError: String? = null
    private var weatherToken = 0
    private var weatherTint: Int = NitroTints.weather

    private var wallpaperTint: Int = NitroTints.clock
    private var appliedThemeSignature = ""

    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private val torchListener: () -> Unit = { refreshQuickControls() }

    private val clockTicker = object : Runnable {
        override fun run() {
            updateClock()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NitroHostControls.init(applicationContext)
        weatherRepo = NitroWeatherRepository(this)
        weatherCity = NitroHomeStore.city(this)
        weatherSnapshot = NitroHomeStore.weather(this)
        val backdrop = NitroBackdrop.load(this, darkTheme)
        wallpaperTint = backdrop.tint
        appliedThemeSignature = NitroTheme.signature(this)
        buildRoot(backdrop)
        applyShellPresentation()
        maybeShowTvOsWelcome()
        updateClock()
        refreshWeather(force = false)
        loadApps()
        overlay.postDelayed({
            if (isFinishing) return@postDelayed
            val welcome = welcomeButton
            if (welcome != null) {
                if (!welcome.hasFocus()) welcome.requestFocus()
            } else if (welcomeLayer == null && currentFocus == null) {
                dockTiles.firstOrNull()?.requestFocus()
            }
        }, 700L)
    }

    // -------------------------------------------------------------------------
    // TV OS shell presentation (tvos edition only)
    // -------------------------------------------------------------------------

    /**
     * Only the NITRO TV OS Experience build asks for an edge-to-edge, chrome-free
     * presentation. The launcher and mobile builds keep the normal Android TV frame.
     */
    private fun applyShellPresentation() {
        if (!NitroEdition.isTvOs) return
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        }
    }

    private fun maybeShowTvOsWelcome() {
        if (!NitroEdition.isTvOs) return
        val prefs = getSharedPreferences(TV_SHELL_PREFS, MODE_PRIVATE)
        if (prefs.getBoolean(KEY_WELCOME_SEEN, false)) return
        showTvOsWelcome(prefs)
    }

    /**
     * One-time, D-pad-focusable welcome for the TV OS Experience preview. It states
     * plainly that this is an app shell, not firmware, and blocks the launcher
     * behind it from stealing remote focus until the viewer dismisses it.
     */
    private fun showTvOsWelcome(prefs: SharedPreferences) {
        if (welcomeLayer != null || isFinishing) return
        val host = findViewById<ViewGroup>(android.R.id.content) ?: return
        val shellPalette = NitroAccents.apply(NitroPalettes.dark, NitroAccents.current(this))
        val scrim = FrameLayout(this).apply {
            setBackgroundColor(NitroUi.argb(226, 6, 7, 12))
            isClickable = true
            isFocusable = true
            setPadding(dp(48), dp(30), dp(48), dp(30))
            contentDescription = "NITRO TV OS Experience preview welcome"
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(this@NitroTvActivity, true, palette.accent, 0.34f, 34, 1.08f)
            setPadding(dp(34), dp(28), dp(34), dp(26))
        }
        card.addView(NitroUi.text(
            this, "NITRO TV OS EXPERIENCE · PREVIEW", 10.5f,
            NitroUi.blend(palette.accent, Color.WHITE, 0.35f), medium = true
        ).apply { letterSpacing = 0.16f })
        card.addView(NitroUi.text(this, "Welcome to your TV shell", 31f, Color.WHITE, light = true).apply {
            letterSpacing = -0.02f
            setPadding(0, dp(10), 0, 0)
        })
        card.addView(NitroUi.text(
            this,
            "NITRO TV OS is an OS-style glass shell that runs as an app on Android TV. It is not a replacement ROM, firmware or kernel - Android TV stays underneath, so your apps, Play Store and remote keep working.",
            14f, NitroUi.argb(228, 255, 255, 255)
        ).apply {
            setPadding(0, dp(12), 0, 0)
            setLineSpacing(dpF(3f), 1f)
        })
        card.addView(NitroUi.text(
            this,
            "Move with the arrow keys, press OK to open, and Back to return. The dock, live capsule, weather, controls and Settings are all real Android actions.",
            13f, NitroUi.argb(190, 255, 255, 255)
        ).apply {
            setPadding(0, dp(12), 0, 0)
            setLineSpacing(dpF(2.5f), 1f)
        })
        val button = NitroUi.pillButton(
            this, true, shellPalette, "Start exploring", primary = true, tint = palette.accent
        ) {
            dismissTvOsWelcome(markSeen = true, prefs = prefs)
        }.apply {
            contentDescription = "Start exploring. Dismisses this welcome and opens the TV shell."
            setOnFocusChangeListener { view, focused ->
                animate().cancel()
                view.animate().scaleX(if (focused) 1.04f else 1f).scaleY(if (focused) 1.04f else 1f)
                    .setDuration(if (focused) 180L else 140L)
                    .setInterpolator(if (focused) NitroMotion.SPRING else NitroMotion.EASE_OUT).start()
            }
        }
        card.addView(button, LinearLayout.LayoutParams(dp(230), dp(54)).apply {
            topMargin = dp(22)
            gravity = Gravity.END
        })
        scrim.addView(card, FrameLayout.LayoutParams(
            dp(680), FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        ))
        // Keep the D-pad inside the welcome layer while it is open.
        root.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        host.addView(scrim, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        welcomeLayer = scrim
        welcomeButton = button
        scrim.post { if (welcomeLayer != null && !isFinishing) button.requestFocus() }
    }

    private fun dismissTvOsWelcome(markSeen: Boolean = true, prefs: SharedPreferences? = null): Boolean {
        val layer = welcomeLayer ?: return false
        if (markSeen) {
            val store = prefs ?: getSharedPreferences(TV_SHELL_PREFS, MODE_PRIVATE)
            store.edit().putBoolean(KEY_WELCOME_SEEN, true).apply()
        }
        welcomeLayer = null
        welcomeButton = null
        (layer.parent as? ViewGroup)?.removeView(layer)
        root.descendantFocusability = ViewGroup.FOCUS_BEFORE_DESCENDANTS
        root.post {
            if (!isFinishing && !isDestroyed && currentFocus == null) {
                dockTiles.firstOrNull()?.requestFocus()
            }
        }
        return true
    }

    // -------------------------------------------------------------------------
    // Layout
    // -------------------------------------------------------------------------

    private fun buildRoot(backdrop: NitroBackdrop.Backdrop) {
        root = FrameLayout(this)
        backdropImage = ImageView(this).apply {
            contentDescription = null
            scaleX = 1.12f
            scaleY = 1.12f
        }
        NitroBackdrop.applyTo(backdropImage, backdrop, darkTheme)
        root.addView(backdropImage, FrameLayout.LayoutParams(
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
        overlay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        applyInsets(overlay)
        root.addView(overlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        overlay.addView(buildTopBar(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val main = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
            clipChildren = false
            clipToPadding = false
            setPadding(dp(26), dp(8), dp(26), dp(2))
        }
        overlay.addView(main, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        main.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
            rightMargin = dp(16)
        })
        left.addView(buildClockCard(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        left.addView(buildWeatherCardHost(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(12) })

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        main.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.9f))
        right.addView(buildAppsHeader(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        right.addView(buildAppsArea(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        right.addView(buildControlsHeader(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(4) })
        right.addView(buildControlsRow(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(84)
        ).apply { bottomMargin = dp(2) })

        overlay.addView(buildDock(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(84)
        ).apply {
            leftMargin = dp(26)
            rightMargin = dp(26)
            topMargin = dp(4)
            bottomMargin = dp(10)
        })
        wireFocusGraph()
        setContentView(root)
    }

    private fun buildTopBar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(26), dp(10), dp(26), dp(6))
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.glass(this@NitroTvActivity, darkTheme, palette.accent, 0.14f, 24, 0.96f)
            setPadding(dp(6), dp(6), dp(14), dp(6))
        }
        val monogram = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(palette.accent, palette.accentSecond)
            ).apply {
                cornerRadius = dpF(12f)
                setStroke(dp(1), NitroUi.argb(120, 255, 255, 255))
            }
            addView(NitroUi.text(this@NitroTvActivity, "N", 14f, palette.onAccent, medium = true, gravity = Gravity.CENTER),
                FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER))
        }
        brand.addView(monogram, LinearLayout.LayoutParams(dp(30), dp(30)))
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(9), 0, 0, 0)
        }
        brandText.addView(NitroUi.text(this, "NITRO", 13f, palette.ink, medium = true).apply {
            letterSpacing = 0.18f
        })
        brandText.addView(NitroUi.text(this, NitroEdition.tvBadge, 8f, palette.soft, medium = true).apply {
            letterSpacing = 0.12f
            setPadding(0, dp(2), 0, 0)
        })
        brand.addView(brandText)
        left.addView(brand, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)
        ))
        bar.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        liveCapsule = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), 0, dp(14), 0)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            contentDescription = "Live capsule. Press OK to update weather or choose a city."
            setOnClickListener { weatherChipAction() }
            setOnFocusChangeListener { _, focused -> styleCapsule(focused) }
        }
        capsuleDot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.accent)
                setStroke(dp(1), NitroUi.argb(190, 255, 255, 255))
            }
        }
        liveCapsule.addView(capsuleDot, LinearLayout.LayoutParams(dp(8), dp(8)).apply { rightMargin = dp(8) })
        capsuleTime = NitroUi.text(this, "--:--", 13f, Color.WHITE, medium = true).apply {
            letterSpacing = 0.04f
        }
        liveCapsule.addView(capsuleTime)
        liveCapsule.addView(NitroUi.text(this, "  |  ", 11f, NitroUi.argb(110, 255, 255, 255)))
        capsuleMeta = NitroUi.text(this, "", 12f, NitroUi.argb(224, 255, 255, 255), medium = true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        liveCapsule.addView(capsuleMeta)
        styleCapsule(false)
        bar.addView(liveCapsule, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(42)
        ).apply { leftMargin = dp(8); rightMargin = dp(8) })

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
        }
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(5), dp(14), dp(5))
            background = NitroUi.rippleWrap(
                NitroUi.glass(this@NitroTvActivity, darkTheme, NitroTints.weather, 0.16f, 24, 0.96f),
                NitroUi.withAlpha(palette.ink, 36)
            )
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            contentDescription = "Weather. Press OK to refresh or choose a city."
            setOnClickListener { weatherChipAction() }
            setOnFocusChangeListener { _, focused ->
                animate().cancel()
                animate().scaleX(if (focused) 1.05f else 1f).scaleY(if (focused) 1.05f else 1f)
                    .setDuration(if (focused) 180L else 140L)
                    .setInterpolator(if (focused) NitroMotion.SPRING else NitroMotion.EASE_OUT).start()
                if (focused) reactToFocus(this)
            }
        }
        chipIcon = NitroIconView(this).apply {
            icon = NitroIcon.PARTLY_CLOUDY
            tint = palette.ink
        }
        chip.addView(chipIcon, LinearLayout.LayoutParams(dp(20), dp(20)).apply { rightMargin = dp(8) })
        val chipText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        chipTemp = NitroUi.text(this, "Weather", 12.5f, palette.ink, medium = true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        chipCity = NitroUi.text(this, "Choose a city", 9.5f, palette.soft).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(2), 0, 0)
        }
        chipText.addView(chipTemp)
        chipText.addView(chipCity)
        chip.addView(chipText, LinearLayout.LayoutParams(dp(110), LinearLayout.LayoutParams.WRAP_CONTENT))
        right.addView(chip, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)
        ))
        bar.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return bar
    }

    private fun buildClockCard(): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(16), dp(22), dp(15))
            background = NitroUi.glass(this@NitroTvActivity, darkTheme, palette.accent, 0.30f, 30, 1.02f)
            clipChildren = false
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(NitroUi.text(this, "TODAY", 9.5f, NitroUi.blend(palette.accent, palette.ink, if (darkTheme) 0.12f else 0.35f), medium = true).apply {
            letterSpacing = 0.18f
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(NitroUi.text(this, "LIVE CLOCK", 9f, palette.soft, medium = true).apply {
            letterSpacing = 0.14f
        })
        card.addView(top)

        val timeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            isBaselineAligned = false
            setPadding(0, dp(4), 0, 0)
        }
        heroTime = NitroUi.text(this, "--:--", 60f, palette.ink, light = true).apply {
            letterSpacing = -0.03f
        }
        heroSeconds = NitroUi.text(this, "00", 18f, palette.accent, medium = true)
        timeRow.addView(heroTime)
        timeRow.addView(heroSeconds, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = dp(7)
            bottomMargin = dp(10)
            gravity = Gravity.BOTTOM
        })
        card.addView(timeRow)
        heroDate = NitroUi.text(this, "", 14.5f, palette.soft, medium = true).apply {
            setPadding(0, dp(1), 0, 0)
        }
        card.addView(heroDate)
        dayMeter = NitroMeter(this).apply {
            fillColor = palette.accent
            secondColor = palette.accentSecond
            trackColor = NitroUi.withAlpha(palette.ink, 38)
        }
        card.addView(dayMeter, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(8)
        ).apply { topMargin = dp(13) })
        card.addView(NitroUi.text(this, "Share of today elapsed", 10.5f, palette.soft).apply {
            setPadding(0, dp(6), 0, 0)
        })
        return card
    }

    private fun buildWeatherCardHost(): LinearLayout {
        weatherCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            clipChildren = false
            setOnClickListener { weatherChipAction() }
            setOnFocusChangeListener { _, focused ->
                styleWeatherCard(focused)
                if (focused) reactToFocus(weatherCard)
            }
        }
        renderWeatherCard()
        return weatherCard
    }

    private fun buildAppsHeader(): LinearLayout {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(4))
        }
        header.addView(NitroUi.text(this, "Apps on this TV", 21f, palette.ink, light = true).apply {
            letterSpacing = -0.01f
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        appsMeta = NitroUi.text(this, "Loading apps...", 11f, palette.soft, medium = true, gravity = Gravity.END).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        header.addView(appsMeta)
        return header
    }

    private fun buildAppsArea(): FrameLayout {
        val area = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }
        appsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isBaselineAligned = false
            clipChildren = false
            clipToPadding = false
            setPadding(dp(2), dp(4), dp(2), dp(4))
        }
        appsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            clipToPadding = false
            isFillViewport = true
            addView(appsRow, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT
            ))
        }
        area.addView(appsScroll, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        appsStatus = NitroUi.text(this, "Loading apps from Android...", 14f, palette.soft, gravity = Gravity.CENTER).apply {
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setLineSpacing(dpF(2f), 1f)
        }
        area.addView(appsStatus, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        ))
        return area
    }

    private fun buildControlsHeader(): LinearLayout {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(3))
        }
        header.addView(NitroUi.text(this, "QUICK CONTROLS", 9.5f, NitroUi.blend(palette.accent, palette.ink, if (darkTheme) 0.10f else 0.35f), medium = true).apply {
            letterSpacing = 0.16f
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(NitroUi.text(this, "Real Android actions", 10f, palette.soft, gravity = Gravity.END))
        return header
    }

    private fun buildControlsRow(): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isBaselineAligned = false
            clipChildren = false
            clipToPadding = false
            setPadding(dp(2), dp(4), dp(2), dp(4))
        }
        addControlTile(row, "Flashlight", NitroIcon.FLASHLIGHT, NitroTints.flashlight, { torchState() }) {
            if (!NitroHostControls.torchAvailable) {
                toast("This TV has no available flashlight.")
            } else {
                NitroHostControls.setTorch(!NitroHostControls.torchOn).onFailure {
                    toast(it.message ?: "Couldn't switch the flashlight.")
                }
                refreshQuickControls()
            }
        }
        addControlTile(row, "Do Not Disturb", NitroIcon.MOON, NitroTints.dnd, { dndState() }) {
            if (!NitroHostControls.dndAccessGranted(this)) {
                NitroHostControls.openDndAccessSettings(this).onFailure { toast("Couldn't open notification access settings.") }
                toast("Allow NITRO notification access, then return.")
            } else {
                NitroHostControls.setDnd(this, !NitroHostControls.dndActive(this)).onFailure {
                    toast(it.message ?: "Couldn't change Do Not Disturb.")
                }
                refreshQuickControls()
            }
        }
        addControlTile(row, "Wi-Fi", NitroIcon.WIFI, NitroTints.wifi, { "Open" }) {
            NitroHostControls.openWifi(this).onFailure { toast(it.message ?: "Couldn't open Wi-Fi controls.") }
        }
        addControlTile(row, "Bluetooth", NitroIcon.BLUETOOTH, NitroTints.bluetooth, { "Open" }) {
            NitroHostControls.openBluetooth(this).onFailure { toast(it.message ?: "Couldn't open Bluetooth controls.") }
        }
        addControlTile(row, "Battery", NitroIcon.BATTERY, NitroTints.battery, { "Status" }) {
            NitroHostControls.openBatterySettings(this).onFailure { toast(it.message ?: "Couldn't open battery settings.") }
        }
        addControlTile(row, "Network", NitroIcon.HOTSPOT, NitroTints.network, { "Open" }) {
            NitroHostControls.openNetworkSettings(this).onFailure { toast(it.message ?: "Couldn't open network settings.") }
        }
        return row
    }

    private fun torchState(): String = when {
        !NitroHostControls.torchAvailable -> "No flash"
        NitroHostControls.torchOn -> "On"
        else -> "Off"
    }

    private fun dndState(): String = when {
        !NitroHostControls.dndAccessGranted(this) -> "Allow"
        NitroHostControls.dndActive(this) -> "On"
        else -> "Off"
    }

    private fun addControlTile(
        row: LinearLayout,
        label: String,
        icon: NitroIcon,
        tint: Int,
        state: () -> String,
        onClick: () -> Unit
    ) {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            clipChildren = false
            setPadding(dp(3), dp(7), dp(3), dp(5))
            id = View.generateViewId()
            background = controlTileBackground(tint, false)
            setOnClickListener { onClick() }
            setOnFocusChangeListener { _, focused ->
                background = controlTileBackground(tint, focused)
                animate().cancel()
                animate().scaleX(if (focused) 1.09f else 1f).scaleY(if (focused) 1.09f else 1f)
                    .translationY(if (focused) -dpF(2f) else 0f)
                    .translationZ(if (focused) dpF(10f) else 0f)
                    .setDuration(if (focused) 200L else 150L)
                    .setInterpolator(if (focused) NitroMotion.SPRING else NitroMotion.EASE_OUT).start()
                if (focused) reactToFocus(this)
            }
        }
        val iconHolder = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(NitroUi.blend(tint, Color.WHITE, 0.2f), NitroUi.blend(tint, Color.BLACK, 0.14f))
            ).apply {
                cornerRadius = dpF(12f)
                setStroke(dp(1), NitroUi.argb(110, 255, 255, 255))
            }
            addView(NitroIconView(this@NitroTvActivity).apply {
                this.icon = icon
                this.tint = Color.WHITE
            }, FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER))
        }
        tile.addView(iconHolder, LinearLayout.LayoutParams(dp(34), dp(34)))
        val labelView = NitroUi.text(this, label, 11f, palette.ink, medium = true, gravity = Gravity.CENTER).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(5), 0, 0)
        }
        tile.addView(labelView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        val sub = NitroUi.text(this, state(), 9.5f, palette.soft, gravity = Gravity.CENTER).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(1), 0, 0)
        }
        tile.addView(sub, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        tile.contentDescription = "$label. ${state()}"
        controlUpdaters.add {
            val value = state()
            if (sub.text.toString() != value) {
                sub.text = value
                tile.contentDescription = "$label. $value"
            }
        }
        tile.setOnFocusChangeListener(tile.onFocusChangeListener)
        row.addView(tile, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
            leftMargin = dp(3)
            rightMargin = dp(3)
        })
        controlTiles.add(tile)
    }

    private fun controlTileBackground(tint: Int, focused: Boolean): Drawable {
        val bg = if (focused) {
            NitroUi.glass(this, darkTheme, tint, 0.56f, 22, 1.16f,
                stroke = NitroUi.blend(tint, Color.WHITE, 0.55f))
        } else {
            NitroUi.glass(this, darkTheme, tint, 0.11f, 22, 0.92f)
        }
        return NitroUi.rippleWrap(bg, NitroUi.withAlpha(if (darkTheme) Color.WHITE else Color.BLACK, 42))
    }

    private fun buildDock(): LinearLayout {
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.glass(this@NitroTvActivity, darkTheme, wallpaperTint, 0.22f, 34, 1.22f)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            clipChildren = false
            clipToPadding = false
        }
        addDockItem(dock, "Apps", NitroIcon.APPS, palette.accent) {
            appTiles.firstOrNull()?.requestFocus() ?: toast("Apps are still loading.")
        }
        addDockItem(dock, "Weather", NitroIcon.PARTLY_CLOUDY, NitroTints.weather) { weatherChipAction() }
        addDockItem(dock, "Controls", NitroIcon.BRIGHTNESS, NitroTints.flashlight) {
            controlTiles.firstOrNull()?.requestFocus() ?: toast("Controls are not ready yet.")
        }
        addDockItem(dock, "Browser", NitroIcon.GLOBE, NitroTints.browser) {
            NitroApps.launchIntent(this, NitroApps.browserIntent()).onFailure {
                toast("No web browser is installed on this TV.")
            }
        }
        addDockItem(dock, "Settings", NitroIcon.SETTINGS, NitroTints.controls) {
            runCatching { startActivity(Intent(this@NitroTvActivity, NitroSettingsActivity::class.java)) }
                .onFailure { toast("Couldn't open NITRO Settings.") }
        }
        return dock
    }

    private fun addDockItem(parent: LinearLayout, label: String, icon: NitroIcon, tint: Int, onClick: () -> Unit) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            clipChildren = false
            id = View.generateViewId()
            contentDescription = "Dock. $label"
            setPadding(dp(8), dp(4), dp(10), dp(4))
            background = dockItemBackground(false)
            setOnClickListener { onClick() }
            setOnFocusChangeListener { _, focused ->
                background = dockItemBackground(focused)
                animate().cancel()
                animate().scaleX(if (focused) 1.06f else 1f).scaleY(if (focused) 1.06f else 1f)
                    .translationY(if (focused) -dpF(4f) else 0f)
                    .translationZ(if (focused) dpF(12f) else 0f)
                    .setDuration(if (focused) 220L else 150L)
                    .setInterpolator(if (focused) NitroMotion.SPRING else NitroMotion.EASE_OUT).start()
                if (focused) reactToFocus(this)
            }
        }
        val iconTile = FrameLayout(this).apply {
            background = vividTile(tint, 13)
            addView(NitroIconView(this@NitroTvActivity).apply {
                this.icon = icon
                this.tint = Color.WHITE
            }, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
        }
        item.addView(iconTile, LinearLayout.LayoutParams(dp(38), dp(38)))
        item.addView(NitroUi.text(this, label, 13.5f, palette.ink, medium = true).apply {
            setPadding(dp(9), 0, 0, 0)
            maxLines = 1
        })
        parent.addView(item, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
            leftMargin = dp(3)
            rightMargin = dp(3)
        })
        dockTiles.add(item)
    }

    private fun dockItemBackground(focused: Boolean): Drawable {
        val bg = if (focused) {
            NitroUi.glass(this, darkTheme, palette.accent, 0.56f, 26, 1.16f,
                stroke = NitroUi.blend(palette.accent, Color.WHITE, 0.55f))
        } else {
            NitroUi.solid(this, Color.TRANSPARENT, 26)
        }
        return NitroUi.rippleWrap(bg, NitroUi.withAlpha(if (darkTheme) Color.WHITE else Color.BLACK, 40))
    }

    private fun vividTile(tint: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(NitroUi.blend(tint, Color.WHITE, 0.22f), NitroUi.blend(tint, Color.BLACK, 0.14f))
        ).apply {
            cornerRadius = dpF(radiusDp.toFloat())
            setStroke(dp(1), NitroUi.argb(120, 255, 255, 255))
        }

    // -------------------------------------------------------------------------
    // Focus choreography
    // -------------------------------------------------------------------------

    private fun reactToFocus(view: View) {
        val loc = IntArray(2)
        val rootLoc = IntArray(2)
        view.getLocationInWindow(loc)
        root.getLocationInWindow(rootLoc)
        val cx = loc[0] - rootLoc[0] + view.width / 2f
        val cy = loc[1] - rootLoc[1] + view.height / 2f
        auraView.nudge(cx, cy)
        val w = root.width.coerceAtLeast(1)
        val h = root.height.coerceAtLeast(1)
        backdropImage.animate().cancel()
        backdropImage.animate()
            .translationX(-((cx / w) - 0.5f).coerceIn(-0.5f, 0.5f) * dpF(26f))
            .translationY(-((cy / h) - 0.5f).coerceIn(-0.5f, 0.5f) * dpF(18f))
            .setDuration(650L).setInterpolator(NitroMotion.EASE_OUT).start()
    }

    private fun wireFocusGraph() {
        val firstApp = appTiles.firstOrNull()
        val firstControl = controlTiles.firstOrNull()
        val firstDock = dockTiles.firstOrNull()
        appTiles.forEach { tile ->
            tile.nextFocusDownId = firstControl?.id ?: firstDock?.id ?: View.NO_ID
        }
        controlTiles.forEachIndexed { index, tile ->
            tile.nextFocusUpId = firstApp?.id ?: firstDock?.id ?: View.NO_ID
            tile.nextFocusDownId = dockTiles.getOrNull(index.coerceAtMost(dockTiles.lastIndex))?.id
                ?: firstDock?.id ?: View.NO_ID
        }
        dockTiles.forEachIndexed { index, tile ->
            tile.nextFocusUpId = controlTiles.getOrNull(index)?.id ?: controlTiles.lastOrNull()?.id ?: View.NO_ID
        }
    }

    private fun styleCapsule(focused: Boolean) {
        liveCapsule.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(NitroUi.rgb(27, 29, 44), NitroUi.rgb(8, 9, 15))
        ).apply {
            cornerRadius = dpF(21f)
            setStroke(dp(if (focused) 2 else 1), NitroUi.withAlpha(palette.accent, if (focused) 255 else 150))
        }
        liveCapsule.animate().cancel()
        liveCapsule.animate().scaleX(if (focused) 1.05f else 1f).scaleY(if (focused) 1.05f else 1f)
            .setDuration(180L)
            .setInterpolator(if (focused) NitroMotion.SPRING else NitroMotion.EASE_OUT).start()
        if (focused) reactToFocus(liveCapsule)
    }

    private fun styleWeatherCard(focused: Boolean) {
        if (!::weatherCard.isInitialized) return
        weatherCard.background = NitroUi.rippleWrap(
            NitroUi.glass(
                this, darkTheme, weatherTint,
                if (focused) 0.60f else 0.40f, 30, if (focused) 1.13f else 1.02f,
                stroke = if (focused) NitroUi.blend(weatherTint, Color.WHITE, 0.55f) else null
            ),
            NitroUi.withAlpha(if (darkTheme) Color.WHITE else Color.BLACK, 38)
        )
        weatherCard.animate().cancel()
        weatherCard.animate().scaleX(if (focused) 1.025f else 1f).scaleY(if (focused) 1.025f else 1f)
            .translationZ(if (focused) dpF(8f) else 0f)
            .setDuration(if (focused) 200L else 160L)
            .setInterpolator(if (focused) NitroMotion.SPRING else NitroMotion.EASE_OUT).start()
    }

    private fun appTileBackground(app: NitroApp, focused: Boolean): Drawable {
        val bg = if (focused) {
            NitroUi.glass(this, darkTheme, palette.accent, 0.60f, 24, 1.18f,
                stroke = NitroUi.blend(palette.accent, Color.WHITE, 0.55f))
        } else {
            NitroUi.glass(this, darkTheme, appTint(app), 0.15f, 24, 0.92f)
        }
        return NitroUi.rippleWrap(bg, NitroUi.withAlpha(if (darkTheme) Color.WHITE else Color.BLACK, 40))
    }

    private fun appTint(app: NitroApp): Int = when (app.category) {
        AppCategory.SOCIAL -> NitroTints.messages
        AppCategory.GAMES -> NitroTints.camera
        AppCategory.MEDIA -> palette.accent
        AppCategory.PRODUCTIVITY -> NitroTints.controls
        AppCategory.UTILITIES -> NitroTints.clock
        else -> NitroTints.weather
    }

    // -------------------------------------------------------------------------
    // Apps
    // -------------------------------------------------------------------------

    private fun loadApps() {
        if (appsLoading) return
        appsLoading = true
        appsError = null
        renderApps()
        NitroTvApps.loadAsync(applicationContext, executor, handler) { result ->
            if (isFinishing || isDestroyed) return@loadAsync
            appsLoading = false
            result.onSuccess {
                apps = it
                appsError = null
            }.onFailure {
                appsError = it.message ?: "Android didn't return an app list."
            }
            renderApps()
        }
    }

    private fun renderApps() {
        appsRow.removeAllViews()
        appTiles.clear()
        val hidden = NitroHomeStore.hidden(this)
        val visible = apps.filter { it.packageName !in hidden }
        val problem = appsError
        when {
            appsLoading && apps.isEmpty() -> {
                appsScroll.visibility = View.INVISIBLE
                appsStatus.visibility = View.VISIBLE
                appsStatus.text = "Loading apps from Android..."
                appsMeta.text = "Scanning..."
            }
            problem != null && apps.isEmpty() -> {
                appsScroll.visibility = View.INVISIBLE
                appsStatus.visibility = View.VISIBLE
                appsStatus.text = "Couldn't load apps.\n$problem"
                appsMeta.text = "Unavailable"
            }
            visible.isEmpty() -> {
                appsScroll.visibility = View.INVISIBLE
                appsStatus.visibility = View.VISIBLE
                appsStatus.text = "No launchable TV apps were found.\nInstall apps from the Play Store, then come back."
                appsMeta.text = "No apps yet"
            }
            else -> {
                appsStatus.visibility = View.GONE
                appsScroll.visibility = View.VISIBLE
                appsMeta.text = "${visible.size} apps  |  OK opens"
                val counts = NitroHomeStore.launchCounts(this)
                val ordered = visible.sortedWith(
                    compareByDescending<NitroApp> { counts[it.packageName] ?: 0 }
                        .thenBy { it.label.lowercase(Locale.getDefault()) }
                )
                ordered.forEach { app ->
                    val tile = buildAppTile(app)
                    appsRow.addView(tile, LinearLayout.LayoutParams(dp(126), dp(150)).apply {
                        leftMargin = dp(5)
                        rightMargin = dp(5)
                    })
                    appTiles.add(tile)
                }
            }
        }
        wireFocusGraph()
        if (!appsLoading) {
            handler.post {
                if (!isFinishing && !isDestroyed && welcomeLayer == null && currentFocus == null) {
                    appTiles.firstOrNull()?.requestFocus()
                }
            }
        }
    }

    private fun buildAppTile(app: NitroApp): LinearLayout {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            clipChildren = false
            setPadding(dp(7), dp(12), dp(7), dp(10))
            id = View.generateViewId()
            background = appTileBackground(app, false)
            contentDescription = "Open ${app.label}"
            setOnClickListener { launchApp(app) }
            setOnFocusChangeListener { _, focused ->
                background = appTileBackground(app, focused)
                animate().cancel()
                animate().scaleX(if (focused) 1.12f else 1f).scaleY(if (focused) 1.12f else 1f)
                    .translationY(if (focused) -dpF(4f) else 0f)
                    .translationZ(if (focused) dpF(14f) else 0f)
                    .setDuration(if (focused) 210L else 150L)
                    .setInterpolator(if (focused) NitroMotion.SPRING else NitroMotion.EASE_OUT).start()
                if (focused) {
                    reactToFocus(this)
                    scrollTileIntoView(this)
                }
            }
        }
        val iconHolder = FrameLayout(this).apply {
            background = NitroUi.solid(
                this@NitroTvActivity,
                NitroUi.argb(if (darkTheme) 54 else 206, 255, 255, 255), 20,
                NitroUi.argb(if (darkTheme) 110 else 150, 255, 255, 255)
            )
        }
        iconHolder.addView(appIconView(this, app, 60, NitroSetupPreferences.ICON_ADAPTIVE, darkTheme),
            FrameLayout.LayoutParams(dp(60), dp(60), Gravity.CENTER))
        tile.addView(iconHolder, LinearLayout.LayoutParams(dp(68), dp(68)))
        tile.addView(NitroUi.text(this, app.label, 12.5f, palette.ink, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(9), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        return tile
    }

    private fun scrollTileIntoView(tile: View) {
        val parent = tile.parent as? View ?: return
        val left = tile.left - parent.left
        val target = (left - dp(70)).coerceAtLeast(0)
        appsScroll.post { appsScroll.smoothScrollTo(target, 0) }
    }

    private fun launchApp(app: NitroApp) {
        NitroApps.launch(this, app).onSuccess {
            NitroHomeStore.recordLaunch(this, app.packageName)
        }.onFailure {
            toast("Couldn't open ${app.label} on this TV.")
        }
    }

    // -------------------------------------------------------------------------
    // Live clock, weather and quick controls
    // -------------------------------------------------------------------------

    private fun updateClock() {
        val now = Date()
        val cal = Calendar.getInstance().apply { setTime(now) }
        val hourMinute = SimpleDateFormat(
            if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm", Locale.getDefault()
        ).format(now)
        if (::heroTime.isInitialized && heroTime.text.toString() != hourMinute) heroTime.text = hourMinute
        if (::heroSeconds.isInitialized) heroSeconds.text = String.format(Locale.US, "%02d", cal.get(Calendar.SECOND))
        if (::heroDate.isInitialized) {
            val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
            if (heroDate.text.toString() != date) heroDate.text = date
        }
        if (::dayMeter.isInitialized) {
            dayMeter.fraction = (cal.get(Calendar.HOUR_OF_DAY) * 3600f + cal.get(Calendar.MINUTE) * 60f +
                cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f) / 86400f
        }
        if (::capsuleTime.isInitialized) {
            if (capsuleTime.text.toString() != hourMinute) capsuleTime.text = hourMinute
            val snapshot = weatherSnapshot
            val meta = if (snapshot != null) {
                "${WeatherCodes.temperature(snapshot.temperatureC)}  ${snapshot.cityName.substringBefore(",")}"
            } else {
                SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(now)
            }
            if (capsuleMeta.text.toString() != meta) capsuleMeta.text = meta
        }
    }

    private fun weatherChipAction() {
        if (weatherCity == null) {
            openWeatherCityPicker()
        } else {
            refreshWeather(force = true)
            toast(if (weatherLoading) "Updating live weather..." else "Weather is up to date.")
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

    private fun renderWeatherCard() {
        if (!::weatherCard.isInitialized) return
        val snapshot = weatherSnapshot
        val city = weatherCity
        val condition = snapshot?.let { WeatherCodes.condition(it.weatherCode) } ?: WeatherCondition.UNKNOWN
        weatherTint = if (snapshot != null) NitroTints.weather(condition, snapshot.isDay) else NitroTints.weather
        styleWeatherCard(weatherCard.hasFocus())
        val card = weatherCard
        card.removeAllViews()
        card.setPadding(dp(20), dp(14), dp(20), dp(14))

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(NitroUi.text(this, "LIVE WEATHER", 9.5f, palette.soft, medium = true).apply {
            letterSpacing = 0.16f
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(NitroUi.text(
            this,
            when {
                city == null -> "Press OK to choose"
                snapshot != null -> snapshot.cityName
                else -> city.displayName()
            },
            11f, palette.soft, medium = true, gravity = Gravity.END
        ).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        card.addView(header)

        when {
            city == null -> {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(6), 0, 0)
                }
                row.addView(NitroIconView(this).apply {
                    icon = NitroIcon.PARTLY_CLOUDY
                    tint = palette.ink
                }, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(12) })
                val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                texts.addView(NitroUi.text(this, "Add your city", 21f, palette.ink, medium = true))
                texts.addView(NitroUi.text(
                    this,
                    "No location permission is ever requested. Press OK to pick a city with the remote.",
                    11.5f, palette.soft
                ).apply {
                    setPadding(0, dp(3), 0, 0)
                    setLineSpacing(dpF(1.5f), 1f)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                })
                row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                card.addView(row)
                card.contentDescription = "Weather. No city chosen. Press OK to choose a city."
            }
            snapshot == null && weatherLoading -> {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(14), 0, dp(8))
                }
                row.addView(ProgressBar(this).apply {
                    isIndeterminate = true
                    indeterminateTintList = ColorStateList.valueOf(palette.ink)
                }, LinearLayout.LayoutParams(dp(26), dp(26)).apply { rightMargin = dp(12) })
                row.addView(NitroUi.text(this, "Updating weather for ${city.displayName()}...", 14f, palette.ink, medium = true))
                card.addView(row)
                card.contentDescription = "Weather for ${city.displayName()}. Updating."
            }
            snapshot == null -> {
                card.addView(NitroUi.text(
                    this,
                    if (weatherError != null) "Couldn't load weather" else "Weather is ready",
                    21f, palette.ink, medium = true
                ).apply { setPadding(0, dp(8), 0, 0) })
                card.addView(NitroUi.text(
                    this,
                    weatherError ?: "Press OK to fetch live conditions for ${city.displayName()}.",
                    11.5f, palette.soft
                ).apply {
                    setPadding(0, dp(4), 0, 0)
                    setLineSpacing(dpF(1.5f), 1f)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                })
                card.contentDescription = if (weatherError != null) {
                    "Weather for ${city.displayName()}. ${weatherError}. Press OK to retry."
                } else {
                    "Weather for ${city.displayName()} is ready. Press OK to update."
                }
            }
            else -> {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(4), 0, 0)
                }
                row.addView(NitroUi.text(this, WeatherCodes.temperature(snapshot.temperatureC), 40f, palette.ink, light = true),
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                val details = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), dp(2), 0, 0)
                }
                details.addView(NitroUi.text(this, condition.label, 13.5f, palette.ink, medium = true).apply {
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                details.addView(NitroUi.text(
                    this,
                    "H ${WeatherCodes.temperature(snapshot.highC)}  L ${WeatherCodes.temperature(snapshot.lowC)}  Feels ${WeatherCodes.temperature(snapshot.feelsLikeC)}",
                    11f, palette.soft
                ).apply {
                    setPadding(0, dp(3), 0, 0)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                row.addView(details, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(NitroIconView(this).apply {
                    icon = weatherIcon(condition)
                    tint = palette.ink
                }, LinearLayout.LayoutParams(dp(42), dp(42)))
                card.addView(row)
                val footer = when {
                    weatherLoading -> "Updating..."
                    weatherError != null -> "Showing cached forecast - ${weatherError}"
                    else -> "Wind ${WeatherCodes.wind(snapshot.windKmh)}  |  Humidity ${snapshot.humidity}%  |  Updated " +
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAt))
                }
                card.addView(NitroUi.text(this, footer, 10.5f, palette.soft).apply {
                    setPadding(0, dp(6), 0, 0)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                })
                card.contentDescription = "Weather for ${snapshot.cityName}. ${WeatherCodes.temperature(snapshot.temperatureC)}, ${condition.label}. Press OK to refresh."
            }
        }
        updateWeatherChip()
    }

    private fun updateWeatherChip() {
        if (!::chipTemp.isInitialized) return
        val snapshot = weatherSnapshot
        val city = weatherCity
        if (snapshot != null) {
            val condition = WeatherCodes.condition(snapshot.weatherCode)
            chipIcon.icon = weatherIcon(condition)
            chipTemp.text = WeatherCodes.temperature(snapshot.temperatureC)
            chipCity.text = snapshot.cityName.substringBefore(",")
        } else {
            chipIcon.icon = NitroIcon.PARTLY_CLOUDY
            chipTemp.text = if (city != null) "Weather" else "Add city"
            chipCity.text = city?.displayName()?.substringBefore(",") ?: "Choose a city"
        }
        updateClock()
    }

    private fun refreshWeather(force: Boolean) {
        val city = weatherCity
        if (city == null) {
            renderWeatherCard()
            return
        }
        if (weatherLoading) return
        val cached = weatherSnapshot
        if (!force && cached != null && !WeatherCodes.stale(cached.updatedAt, System.currentTimeMillis())) {
            renderWeatherCard()
            return
        }
        weatherLoading = true
        weatherError = null
        weatherToken++
        val token = weatherToken
        renderWeatherCard()
        weatherRepo?.refresh(city) { result ->
            if (isFinishing || isDestroyed || token != weatherToken) return@refresh
            weatherLoading = false
            result.onSuccess {
                weatherSnapshot = it
                weatherError = null
            }.onFailure {
                weatherError = NitroWeatherRepository.friendlyError(it)
                if (weatherSnapshot == null) weatherSnapshot = weatherRepo?.cached()
            }
            renderWeatherCard()
        }
    }

    private fun refreshQuickControls() {
        controlUpdaters.forEach { runCatching { it() } }
    }

    private fun openWeatherCityPicker() {
        startActivityForResult(Intent(this, NitroWeatherCityActivity::class.java), REQUEST_CITY)
    }

    @Deprecated("Activity result for the weather city picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CITY) {
            weatherCity = NitroHomeStore.city(this)
            weatherSnapshot = NitroHomeStore.weather(this)
            weatherError = null
            weatherLoading = false
            weatherToken++
            renderWeatherCard()
            if (weatherCity != null) refreshWeather(force = true)
        }
    }

    // -------------------------------------------------------------------------
    // Lifecycle and remote keys
    // -------------------------------------------------------------------------

    @Deprecated("Back handling for the TV launcher")
    override fun onBackPressed() {
        // The TV OS welcome layer closes on Back like any other preview sheet.
        if (dismissTvOsWelcome()) return
        // Standard TV launcher behaviour: Back does not exit Home. If the user launched
        // NITRO TV as an app (NITRO is not the current Home), Back returns to the TV launcher.
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val isHome = resolved?.activityInfo?.packageName == packageName
        if (!isHome) {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onStart() {
        super.onStart()
        NitroHostControls.addTorchListener(torchListener)
    }

    override fun onStop() {
        NitroHostControls.removeTorchListener(torchListener)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        applyShellPresentation()
        if (NitroTheme.signature(this) != appliedThemeSignature) {
            recreate()
            return
        }
        weatherCity = NitroHomeStore.city(this)
        weatherSnapshot = NitroHomeStore.weather(this)
        renderWeatherCard()
        refreshQuickControls()
        handler.removeCallbacks(clockTicker)
        handler.post(clockTicker)
    }

    override fun onPause() {
        handler.removeCallbacks(clockTicker)
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        weatherRepo?.shutdown()
        weatherRepo = null
        super.onDestroy()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val REQUEST_CITY = 4402
        private const val TV_SHELL_PREFS = "nitro_tv_shell"
        private const val KEY_WELCOME_SEEN = "tvos_welcome_seen_v1"
    }
}
