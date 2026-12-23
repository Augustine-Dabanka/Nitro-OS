package dev.nitroos

import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/** Native Android launcher. Android remains responsible for system UI and app execution. */
class NitroHomeActivity : Activity() {
    private val page: Int get() = getColor(R.color.nitro_canvas)
    private val surface: Int get() = getColor(R.color.nitro_surface)
    private val ink: Int get() = getColor(R.color.nitro_text_primary)
    private val muted: Int get() = getColor(R.color.nitro_text_secondary)
    private val accent: Int get() = getColor(R.color.nitro_accent)
    private val line: Int get() = getColor(R.color.nitro_outline_subtle)
    private val glassTint: Int get() = getColor(R.color.nitro_glass_tint)

    private lateinit var preferences: SharedPreferences
    private lateinit var appGrid: LinearLayout
    private lateinit var favoriteRow: LinearLayout
    private lateinit var categoryRow: LinearLayout
    private lateinit var searchField: EditText
    private lateinit var countLabel: TextView
    private var liveHub: NitroLiveHubView? = null
    private var apps: List<AppTile> = emptyList()
    private var appsLoading = false
    private val appLoadExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var query = ""
    private var selectedCategory = "All"
    private var showingHidden = false
    private val categories = listOf("All", "Communication", "Media", "Tools", "Games", "Other")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = getSharedPreferences("nitro_home_preferences", MODE_PRIVATE)
        window.statusBarColor = page
        window.navigationBarColor = page
        val nightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        @Suppress("DEPRECATION")
        run {
            window.decorView.systemUiVisibility = if (nightMode) 0 else
                (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
        }
        refreshApps()
        buildHome()
    }

    override fun onResume() {
        super.onResume()
        liveHub?.refreshMedia()
        if (::appGrid.isInitialized) {
            refreshApps()
            renderFavorites()
            renderCategories()
            renderApps()
        }
    }

    /**
     * Package enumeration can be expensive on devices with large app libraries.
     * Keep PackageManager work off the main thread so home interactions stay responsive.
     */
    private fun refreshApps() {
        if (appsLoading) return
        appsLoading = true
        if (::appGrid.isInitialized) renderApps()

        appLoadExecutor.execute {
            val discovered = runCatching {
                packageManager.getInstalledApplications(0)
                    .filter { it.packageName != packageName && packageManager.getLaunchIntentForPackage(it.packageName) != null }
                    .map { info ->
                        AppTile(info, runCatching { packageManager.getApplicationLabel(info).toString() }
                            .getOrDefault(info.packageName))
                    }
                    .sortedBy { it.name.lowercase(Locale.getDefault()) }
            }.getOrDefault(emptyList())

            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                apps = discovered
                appsLoading = false
                renderFavorites()
                renderApps()
            }
        }
    }

    override fun onDestroy() {
        appLoadExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = wallpaperBackplate()
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(21), dp(16), dp(21), dp(12))
        }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val brandRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        brandRow.addView(label("NITRO  /  HOME", 11, accent, true), LinearLayout.LayoutParams(0, -2, 1f))
        brandRow.addView(textAction("Settings", "Launcher settings") { showSettings() })
        body.addView(brandRow)

        body.addView(label(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), 48, ink, true).apply {
            setPadding(0, dp(19), 0, 0)
            letterSpacing = -0.04f
        })
        body.addView(label(DateFormat.getDateInstance(DateFormat.FULL, Locale.getDefault()).format(Date()), 13, muted, false)
            .apply { setPadding(0, dp(1), 0, dp(15)) })

        liveHub = NitroLiveHubView(this)
        body.addView(liveHub, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(16)
        })

        val searchWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = glassSurface(dp(17))
            setPadding(dp(14), 0, dp(12), 0)
        }
        searchWrap.addView(ImageView(this).apply { setImageResource(android.R.drawable.ic_menu_search); setColorFilter(muted); contentDescription = "Search" }, LinearLayout.LayoutParams(dp(21), dp(21)))
        searchField = EditText(this).apply {
            hint = "Search apps"
            setHintTextColor(muted)
            setTextColor(ink)
            textSize = 15f
            isSingleLine = true
            background = null
            setPadding(dp(10), 0, dp(4), 0)
            setText(query)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
        }
        searchWrap.addView(searchField, LinearLayout.LayoutParams(0, dp(52), 1f))
        searchWrap.addView(textAction("Clear", "Clear search") {
            searchField.setText("")
            selectedCategory = "All"
            renderCategories()
            renderApps()
        })
        body.addView(searchWrap, LinearLayout.LayoutParams(-1, dp(54)).apply { bottomMargin = dp(21) })
        searchField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s?.toString().orEmpty()
                renderCategories()
                renderApps()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        body.addView(sectionHeading("Pinned", "Long-press an app to pin it"))
        val favoritesScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; clipToPadding = false }
        favoriteRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(9), dp(3), dp(7)) }
        favoritesScroll.addView(favoriteRow)
        body.addView(favoritesScroll, LinearLayout.LayoutParams(-1, dp(104)).apply { bottomMargin = dp(17) })

        val libraryHeading = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        libraryHeading.addView(label(if (showingHidden) "Hidden apps" else "App library", 20, ink, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        countLabel = label("", 11, muted, false)
        libraryHeading.addView(countLabel)
        libraryHeading.addView(textAction(if (showingHidden) "Done" else "Hidden", "Toggle hidden apps") {
            showingHidden = !showingHidden
            selectedCategory = "All"
            searchField.setText("")
            renderCategories()
            renderApps()
        })
        body.addView(libraryHeading)
        body.addView(label("Browse by category or search by app name.", 12, muted, false)
            .apply { setPadding(0, dp(3), 0, dp(10)) })

        val categoryScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; clipToPadding = false }
        categoryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        categoryScroll.addView(categoryRow)
        body.addView(categoryScroll, LinearLayout.LayoutParams(-1, dp(42)).apply { bottomMargin = dp(10) })

        appGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(appGrid)
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(buildDock(), LinearLayout.LayoutParams(-1, -2).apply {
            leftMargin = dp(18); rightMargin = dp(18); topMargin = dp(4); bottomMargin = dp(10)
        })
        setContentView(root)
        renderFavorites()
        renderCategories()
        renderApps()
    }

    private fun renderFavorites() {
        if (!::favoriteRow.isInitialized) return
        favoriteRow.removeAllViews()
        val pinned = pinnedPackages().mapNotNull { pkg -> apps.firstOrNull { it.info.packageName == pkg } }
            .filterNot { preferences.getBoolean(hiddenKey(it.info.packageName), false) }.take(8)
        if (pinned.isEmpty()) {
            favoriteRow.addView(label("Pin apps with a long press to keep them here.", 12, muted, false)
                .apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, 0) })
            return
        }
        pinned.forEach { app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                isClickable = true; isFocusable = true
                setPadding(dp(11), dp(5), dp(11), dp(5))
                setOnClickListener { launchApp(app.info.packageName) }
                setOnLongClickListener { showAppActions(app); true }
            }
            tile.addView(appIcon(app, 45))
            tile.addView(label(app.name, 10, ink, false).apply {
                gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(4), 0, 0)
            })
            favoriteRow.addView(tile, LinearLayout.LayoutParams(dp(76), dp(88)))
        }
    }

    private fun renderCategories() {
        if (!::categoryRow.isInitialized) return
        categoryRow.removeAllViews()
        val visibleCategories = if (query.isBlank() && !showingHidden) categories else listOf("All")
        visibleCategories.forEach { category ->
            val selected = category == selectedCategory
            val chip = TextView(this).apply {
                text = category; textSize = 12f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(if (selected) getColor(R.color.nitro_accent_on) else ink)
                gravity = Gravity.CENTER
                setPadding(dp(14), 0, dp(14), 0)
                background = rounded(if (selected) accent else surface, dp(18))
                isClickable = true; isFocusable = true
                setOnClickListener { selectedCategory = category; renderCategories(); renderApps() }
            }
            categoryRow.addView(chip, LinearLayout.LayoutParams(-2, dp(34)).apply { rightMargin = dp(7) })
        }
    }

    private fun renderApps() {
        if (!::appGrid.isInitialized) return
        appGrid.removeAllViews()
        if (appsLoading) {
            countLabel.text = "Loading"
            appGrid.addView(label("Preparing your app library…", 13, muted, false)
                .apply { setPadding(0, dp(22), 0, dp(28)) })
            return
        }
        val filtered = apps.filter { app ->
            val hidden = preferences.getBoolean(hiddenKey(app.info.packageName), false)
            val matchesVisibility = hidden == showingHidden
            val matchesQuery = query.isBlank() || app.name.contains(query, true) || app.info.packageName.contains(query, true)
            val matchesCategory = selectedCategory == "All" || categoryOf(app) == selectedCategory
            matchesVisibility && matchesQuery && matchesCategory
        }
        countLabel.text = if (showingHidden) "${filtered.size} hidden" else "${filtered.size} apps"
        if (filtered.isEmpty()) {
            appGrid.addView(label(
                if (query.isNotBlank()) "No apps match this search." else if (showingHidden) "No hidden apps." else "No apps in this category.",
                13, muted, false
            ).apply { setPadding(0, dp(22), 0, dp(28)) })
            return
        }
        val savedColumns = preferences.getInt("grid_columns", 0)
        val columns = if (savedColumns in 3..6) savedColumns else defaultColumns()
        filtered.chunked(columns).forEach { chunk ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
            chunk.forEach { app ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    isClickable = true; isFocusable = true
                    setPadding(dp(3), dp(7), dp(3), dp(9))
                    setOnClickListener {
                        if (showingHidden) {
                            preferences.edit().putBoolean(hiddenKey(app.info.packageName), false).apply()
                            renderApps()
                        } else launchApp(app.info.packageName)
                    }
                    setOnLongClickListener { showAppActions(app); true }
                }
                val iconSize = appIconSize()
                tile.addView(appIcon(app, iconSize))
                val showLabels = preferences.getBoolean("show_app_labels", true)
                if (showLabels) {
                    tile.addView(label(app.name, 11, ink, false).apply {
                        gravity = Gravity.CENTER; maxLines = 2; ellipsize = TextUtils.TruncateAt.END
                        setPadding(0, dp(5), 0, 0)
                    }, LinearLayout.LayoutParams(-1, dp(34)))
                }
                val tileHeight = if (showLabels) iconSize + 50 else iconSize + 18
                row.addView(tile, LinearLayout.LayoutParams(0, dp(tileHeight), 1f))
            }
            val rowHeight = if (preferences.getBoolean("show_app_labels", true)) appIconSize() + 50 else appIconSize() + 18
            repeat(columns - chunk.size) { row.addView(View(this), LinearLayout.LayoutParams(0, dp(rowHeight), 1f)) }
            appGrid.addView(row)
        }
    }

    private fun categoryOf(app: AppTile): String {
        val text = (app.name + " " + app.info.packageName).lowercase(Locale.getDefault())
        return when {
            app.info.category == ApplicationInfo.CATEGORY_GAME -> "Games"
            app.info.category == ApplicationInfo.CATEGORY_AUDIO ||
                app.info.category == ApplicationInfo.CATEGORY_VIDEO ||
                app.info.category == ApplicationInfo.CATEGORY_IMAGE ||
                listOf("youtube", "music", "spotify", "netflix", "gallery", "photos", "camera", "video").any { text.contains(it) } -> "Media"
            listOf("phone", "dialer", "message", "sms", "mail", "email", "whatsapp", "telegram",
                "messenger", "contact", "discord", "meet", "zoom").any { text.contains(it) } -> "Communication"
            listOf("settings", "file", "calculator", "calendar", "clock", "browser", "chrome",
                "firefox", "maps", "drive", "notes", "recorder", "store").any { text.contains(it) } -> "Tools"
            else -> "Other"
        }
    }

    private fun showAppActions(app: AppTile) {
        val pinned = isPinned(app.info.packageName)
        val hidden = preferences.getBoolean(hiddenKey(app.info.packageName), false)
        val actions = arrayOf(
            if (pinned) "Unpin from favourites" else "Pin to favourites",
            if (hidden) "Restore to app library" else "Hide from Nitro Home",
            "App info",
            "Open app"
        )
        AlertDialog.Builder(this).setTitle(app.name).setItems(actions) { _, which ->
            when (which) {
                0 -> {
                    val updated = pinnedPackages().toMutableSet()
                    if (pinned) updated.remove(app.info.packageName) else updated.add(app.info.packageName)
                    preferences.edit().putStringSet("pinned_apps", updated).apply()
                    renderFavorites()
                }
                1 -> {
                    preferences.edit().putBoolean(hiddenKey(app.info.packageName), !hidden).apply()
                    renderFavorites(); renderApps()
                }
                2 -> openAppInfo(app.info.packageName)
                3 -> launchApp(app.info.packageName)
            }
        }.show()
    }

    private fun buildDock(): LinearLayout {
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(dp(8), dp(7), dp(8), dp(7))
            background = glassSurface(dp(22))
            elevation = dp(5).toFloat()
        }
        val shortcuts = listOf(
            DockShortcut("Phone", Intent(Intent.ACTION_DIAL)),
            DockShortcut("Messages", Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))),
            DockShortcut("Browser", Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))),
            DockShortcut("Camera", Intent(MediaStore.ACTION_IMAGE_CAPTURE))
        )
        shortcuts.forEach { shortcut ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                isClickable = true; isFocusable = true
                contentDescription = "Open ${shortcut.name}"
                setOnClickListener { launchShortcut(shortcut) }
            }
            val icon = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                shortcut.intent.resolveActivity(packageManager)?.let { resolved ->
                    runCatching { setImageDrawable(packageManager.getActivityIcon(resolved)) }
                }
                if (drawable == null) setImageResource(android.R.drawable.sym_def_app_icon)
                contentDescription = shortcut.name
            }
            cell.addView(icon, LinearLayout.LayoutParams(dp(35), dp(35)))
            cell.addView(label(shortcut.name, 10, ink, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) })
            dock.addView(cell, LinearLayout.LayoutParams(0, dp(55), 1f))
        }
        return dock
    }

    private fun launchShortcut(shortcut: DockShortcut) {
        runCatching {
            if (shortcut.intent.resolveActivity(packageManager) == null) {
                Toast.makeText(this, "No ${shortcut.name.lowercase(Locale.getDefault())} app is available.", Toast.LENGTH_LONG).show()
            } else startActivity(shortcut.intent)
        }.onFailure { Toast.makeText(this, "Android could not open ${shortcut.name}.", Toast.LENGTH_LONG).show() }
    }

    private fun launchApp(packageName: String) {
        runCatching {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent == null) Toast.makeText(this, "This app cannot be opened.", Toast.LENGTH_SHORT).show()
            else { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(intent) }
        }.onFailure { Toast.makeText(this, "Android could not open this app.", Toast.LENGTH_SHORT).show() }
    }

    private fun showSettings() {
        val choices = arrayOf("Manage hidden apps", "App grid density", "App icon size", "App labels", "Android Home settings", "System settings")
        AlertDialog.Builder(this).setTitle("Nitro Home settings").setItems(choices) { _, index ->
            when (index) {
                0 -> {
                    showingHidden = true; selectedCategory = "All"; searchField.setText("")
                    renderCategories(); renderApps()
                }
                1 -> chooseGridDensity()
                2 -> chooseIconSize()
                3 -> {
                    val showLabels = preferences.getBoolean("show_app_labels", true)
                    preferences.edit().putBoolean("show_app_labels", !showLabels).apply()
                    renderApps()
                    Toast.makeText(this, if (showLabels) "App labels hidden" else "App labels shown", Toast.LENGTH_SHORT).show()
                }
                4 -> runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                5 -> runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
        }.show()
    }

    private fun chooseGridDensity() {
        val values = arrayOf("Automatic", "3 columns", "4 columns", "5 columns", "6 columns")
        val savedColumns = preferences.getInt("grid_columns", 0)
        val selected = if (savedColumns in 3..6) savedColumns - 2 else 0
        AlertDialog.Builder(this).setTitle("App grid density")
            .setSingleChoiceItems(values, selected) { dialog, which ->
                preferences.edit().putInt("grid_columns", if (which == 0) 0 else which + 2).apply()
                dialog.dismiss(); renderApps()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun chooseIconSize() {
        val values = arrayOf("Compact", "Default", "Large")
        val sizes = intArrayOf(40, 47, 54)
        val current = preferences.getInt("app_icon_size", 47)
        val selected = sizes.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(this).setTitle("App icon size")
            .setSingleChoiceItems(values, selected) { dialog, which ->
                preferences.edit().putInt("app_icon_size", sizes[which]).apply()
                dialog.dismiss()
                renderApps()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun appIconSize(): Int = preferences.getInt("app_icon_size", 47).coerceIn(40, 54)

    private fun sectionHeading(title: String, note: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(label(title, 19, ink, true))
        addView(label(note, 11, muted, false).apply { setPadding(0, dp(3), 0, 0) })
    }

    private fun textAction(text: String, description: String, action: () -> Unit) = TextView(this).apply {
        this.text = text; textSize = 12f; setTextColor(accent); contentDescription = description
        gravity = Gravity.CENTER; isClickable = true; isFocusable = true
        setPadding(dp(9), dp(8), dp(5), dp(8)); setOnClickListener { action() }
    }

    private fun appIcon(app: AppTile, size: Int) = ImageView(this).apply {
        runCatching { setImageDrawable(packageManager.getApplicationIcon(app.info)) }
        scaleType = ImageView.ScaleType.FIT_CENTER
        contentDescription = app.name
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    }

    private fun openAppInfo(packageName: String) {
        runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
    }

    private fun pinnedPackages(): Set<String> = preferences.getStringSet("pinned_apps", emptySet())?.toSet() ?: emptySet()
    private fun isPinned(packageName: String) = pinnedPackages().contains(packageName)
    private fun hiddenKey(packageName: String) = "hidden:$packageName"

    private fun defaultColumns() = when {
        resources.configuration.screenWidthDp < 360 -> 3
        resources.configuration.screenWidthDp < 600 -> 4
        resources.configuration.screenWidthDp < 840 -> 5
        else -> 6
    }

    /**
     * Wallpaper-backed canvas with a theme-aware scrim. The scrim preserves
     * text contrast while allowing a controlled amount of the user's wallpaper
     * to remain visible through Nitro's translucent surfaces.
     */
    private fun wallpaperBackplate(): Drawable {
        val fallback = ColorDrawable(page)
        val wallpaper = runCatching { WallpaperManager.getInstance(this).drawable }.getOrNull() ?: fallback
        val scrim = ColorDrawable(withAlpha(page, 184))
        return LayerDrawable(arrayOf(wallpaper, scrim))
    }

    /** A translucent material, intentionally lightweight on API 26+ devices. */
    private fun glassSurface(radius: Int) = GradientDrawable().apply {
        setColor(withAlpha(glassTint, 224))
        cornerRadius = radius.toFloat()
        setStroke(dp(1), withAlpha(line, 210))
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius.toFloat(); setStroke(dp(1), line)
    }

    private fun withAlpha(color: Int, alpha: Int) =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private data class AppTile(val info: ApplicationInfo, val name: String)
    private data class DockShortcut(val name: String, val intent: Intent)
}
