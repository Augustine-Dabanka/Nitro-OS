package dev.nitroos

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.DragEvent
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.content.res.ColorStateList
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Categorised glass app library: searchable, auto-classified apps, frequent apps,
 * pin and hide actions, and a layout-aware grid that adapts to the saved layout.
 */
class NitroLibraryActivity : NitroBaseActivity() {
    private lateinit var root: NitroRootLayout
    private lateinit var auraView: NitroAuraView
    private lateinit var backdropImage: ImageView
    private lateinit var overlay: LinearLayout
    private var portalLayer: FrameLayout? = null
    private var lastGridSignature = ""
    private lateinit var searchInput: EditText
    private lateinit var categoryRow: LinearLayout
    private lateinit var grid: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var titleSubtitle: TextView

    private var apps: List<NitroApp> = emptyList()
    private var loading = false
    private var error: String? = null
    private var query: String = ""
    private var selectedCategory: AppCategory = AppCategory.ALL
    private var categorySignature = ""

    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var wallpaperTint: Int = NitroTints.clock

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val backdrop = NitroBackdrop.load(this, darkTheme)
        wallpaperTint = backdrop.tint
        buildRoot(backdrop)
        if (intent.getBooleanExtra(EXTRA_FOCUS_SEARCH, false)) {
            searchInput.requestFocus()
            searchInput.post {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT)
            }
        }
        loadApps()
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
        root.addView(View(this).apply { background = NitroBackdrop.scrimDrawable(darkTheme) },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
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

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(18), dp(8))
        }
        top.addView(NitroUi.iconButton(this, darkTheme, palette, NitroIcon.BACK, "Back") { finish() },
            LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(8) })
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(NitroUi.text(this, "App library", 22f, palette.ink, medium = true))
        titleSubtitle = NitroUi.text(this, "All apps", 12f, palette.soft).apply {
            setPadding(0, dp(2), 0, 0)
        }
        titles.addView(titleSubtitle)
        top.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(NitroUi.iconButton(this, darkTheme, palette, NitroIcon.SETTINGS, "Open NITRO settings") {
            startActivity(Intent(this@NitroLibraryActivity, NitroSettingsActivity::class.java))
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        overlay.addView(top)

        // Search field
        val searchWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.glass(this@NitroLibraryActivity, darkTheme, wallpaperTint, 0.2f, 26, 1.0f)
            setPadding(dp(16), 0, dp(10), 0)
        }
        searchWrap.addView(NitroIconView(this).apply { icon = NitroIcon.SEARCH; tint = palette.soft },
            LinearLayout.LayoutParams(dp(20), dp(20)))
        searchInput = EditText(this).apply {
            hint = "Smart search: apps or categories"
            setHintTextColor(palette.faint)
            setTextColor(palette.ink)
            textSize = 15.5f
            background = null
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(10), 0, dp(6), 0)
            includeFontPadding = false
            contentDescription = "Smart search: apps or categories"
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    query = s?.toString().orEmpty()
                    renderChipsAndGrid()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.hideSoftInputFromWindow(windowToken, 0)
                    true
                } else false
            }
        }
        searchWrap.addView(searchInput, LinearLayout.LayoutParams(0, dp(50), 1f))
        val clear = NitroUi.iconButton(this, darkTheme, palette, NitroIcon.CLOSE, "Clear search", 36) {
            searchInput.setText("")
        }
        searchWrap.addView(clear)
        overlay.addView(searchWrap, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
        ).apply { leftMargin = dp(18); rightMargin = dp(18) })

        // Category chips
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            setPadding(dp(18), dp(10), dp(18), dp(4))
        }
        categoryRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        chipScroll.addView(categoryRow, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        overlay.addView(chipScroll)

        // Grid area
        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = false
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(4), dp(14), dp(22))
        }
        statusText = NitroUi.text(this, "", 14f, palette.soft, gravity = Gravity.CENTER).apply {
            setPadding(dp(10), dp(22), dp(10), dp(22))
        }
        body.addView(statusText)
        grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(grid, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        scroll.addView(body, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        overlay.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun loadApps() {
        if (loading) return
        loading = true
        error = null
        renderChipsAndGrid()
        NitroApps.loadAsync(applicationContext, executor, handler) { result ->
            if (isFinishing || isDestroyed) return@loadAsync
            loading = false
            result.onSuccess {
                apps = it
                error = null
            }.onFailure {
                error = it.message ?: "Android didn't return an app list."
            }
            renderChipsAndGrid()
        }
    }

    private fun entries(): List<AppIndexEntry> {
        val hidden = NitroHomeStore.hidden(this)
        return apps.filter { it.packageName !in hidden }.map { it.toIndexEntry() }
    }

    private fun renderChipsAndGrid() {
        val hidden = NitroHomeStore.hidden(this)
        val frequent = LaunchCounts.top(NitroHomeStore.launchCounts(this), FREQUENT_LIMIT).toSet()
        val entries = entries()
        val categories = AppSearch.categoriesFor(apps.map { it.toIndexEntry() }, frequent, hidden)
        if (selectedCategory !in categories) selectedCategory = AppCategory.ALL
        val signature = categories.joinToString(",") { it.name } + "|" + selectedCategory.name + "|" +
            frequent.sorted().joinToString(",") + "|" + hidden.sorted().joinToString(",")
        if (signature != categorySignature) {
            categorySignature = signature
            categoryRow.removeAllViews()
            categories.forEach { category ->
                val chip = NitroUi.chip(this, darkTheme, palette, category.label, category == selectedCategory) {
                    selectedCategory = category
                    renderChipsAndGrid()
                }
                categoryRow.addView(chip, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)
                ).apply { rightMargin = dp(8) })
            }
        }
        renderGrid(entries, frequent)
    }

    private fun renderGrid(entries: List<AppIndexEntry>, frequent: Set<String>) {
        grid.removeAllViews()
        val hidden = NitroHomeStore.hidden(this)
        val filtered = AppSearch.filter(entries, query, selectedCategory, frequent, hidden)
        titleSubtitle.text = when {
            loading && apps.isEmpty() -> "Loading apps…"
            error != null && apps.isEmpty() -> "Apps unavailable"
            else -> buildString {
                append(apps.size).append(if (apps.size == 1) " app" else " apps")
                val activeHidden = apps.count { it.packageName in hidden }
                if (activeHidden > 0) append(" · ").append(activeHidden).append(" hidden")
                if (query.isNotBlank()) append(" · ").append(filtered.size).append(" shown")
                else if (apps.size > 3) append(" · Hold an app to portal")
            }
        }
        statusText.visibility = View.GONE
        if (loading && apps.isEmpty()) {
            grid.addView(loadingRow())
            return
        }
        val problem = error
        if (problem != null && apps.isEmpty()) {
            statusText.visibility = View.VISIBLE
            statusText.text = "Couldn't load apps.\n$problem"
            val retry = NitroUi.pillButton(this, darkTheme, palette, "Retry", primary = true) { loadApps() }
            val retryRow = LinearLayout(this).apply { gravity = Gravity.CENTER_HORIZONTAL }
            retryRow.addView(retry, LinearLayout.LayoutParams(dp(140), dp(46)))
            grid.addView(retryRow, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) })
            return
        }
        if (filtered.isEmpty()) {
            statusText.visibility = View.VISIBLE
            statusText.text = when {
                query.isNotBlank() -> "No apps match \"${query.trim()}\"."
                selectedCategory == AppCategory.ALL && apps.isNotEmpty() -> "Every app is hidden from NITRO. Long-press apps on Home or restore visibility in Settings."
                selectedCategory == AppCategory.FREQUENT -> "No frequent apps yet. Open an app a few times and it will appear here."
                else -> "No apps in ${selectedCategory.label}."
            }
            return
        }
        val byPackage = apps.associateBy { it.packageName }
        val pinned = NitroHomeStore.pinned(this)
        val columns = GridPolicy.columns(resources.configuration.screenWidthDp, NitroSetupPreferences.layout(this))
        val iconStyle = NitroSetupPreferences.iconStyle(this)
        val gridSignature = filtered.joinToString(",") { it.packageName } + "#" + selectedCategory.name + "#" + columns +
            "#" + pinned.sorted().joinToString(",") + "#" + iconStyle
        val animateRows = query.isBlank() && gridSignature != lastGridSignature
        lastGridSignature = gridSignature
        val newRows = mutableListOf<LinearLayout>()
        filtered.chunked(columns).forEach { rowItems ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
                weightSum = columns.toFloat()
                if (animateRows) alpha = 0f
            }
            rowItems.forEach { entry ->
                val app = byPackage[entry.packageName] ?: return@forEach
                row.addView(buildCell(app, iconStyle, app.packageName in pinned),
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
            repeat(columns - rowItems.size) { index ->
                row.addView(View(this).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO },
                    LinearLayout.LayoutParams(0, dp(1), 1f))
            }
            grid.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) })
            newRows.add(row)
        }
        if (animateRows) {
            grid.post {
                newRows.forEachIndexed { index, row ->
                    NitroMotion.enter(row, delay = index * 46L, fromY = 20f, fromScale = 0.985f)
                }
            }
        }
    }

    private fun loadingRow(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(28), dp(12), dp(28))
        addView(ProgressBar(this@NitroLibraryActivity).apply {
            isIndeterminate = true
            indeterminateTintList = ColorStateList.valueOf(palette.ink)
        }, LinearLayout.LayoutParams(dp(28), dp(28)))
        addView(NitroUi.text(this@NitroLibraryActivity, "Loading apps…", 14f, palette.soft).apply {
            setPadding(dp(12), 0, 0, 0)
        })
    }

    private fun buildCell(app: NitroApp, iconStyle: String, pinned: Boolean): LinearLayout {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(10), dp(4), dp(8))
            isClickable = true
            isFocusable = true
            contentDescription = buildString {
                append("Open ").append(app.label)
                if (pinned) append(", pinned")
                append(". Long press and drag into Magic Portal for actions.")
            }
            background = NitroUi.rippleWrap(
                NitroUi.solid(this@NitroLibraryActivity, Color.TRANSPARENT, 24),
                NitroUi.withAlpha(palette.ink, 34)
            )
            setOnClickListener { launchApp(app) }
            setOnLongClickListener {
                startPortalDrag(it, app)
                true
            }
            NitroMotion.press(this, scale = 0.86f)
        }
        val iconHolder = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        iconHolder.addView(appIconView(this, app, 52, iconStyle, darkTheme),
            FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER))
        if (pinned) {
            val dot = View(this).apply {
                background = NitroUi.solid(this@NitroLibraryActivity, palette.ink, 5,
                    NitroUi.withAlpha(Color.WHITE, 190))
            }
            iconHolder.addView(dot, FrameLayout.LayoutParams(dp(10), dp(10), Gravity.TOP or Gravity.END).apply {
                topMargin = dp(1); rightMargin = dp(1)
            })
        }
        cell.addView(iconHolder)
        cell.addView(NitroUi.text(this, app.label, 12f, palette.ink, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(7), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return cell
    }

    // ---------------------------------------------------------------------------------
    // Magic Portal: long-press an app, drag it onto a glowing action pod and drop.
    // ---------------------------------------------------------------------------------

    private fun startPortalDrag(source: View, app: NitroApp) {
        hidePortal()
        val layer = buildPortalLayer(app)
        root.addView(layer, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        portalLayer = layer
        layer.alpha = 0f
        layer.animate().alpha(1f).setDuration(200L).setInterpolator(NitroMotion.EASE_OUT).start()
        NitroMotion.haptic(source)
        val data = ClipData.newPlainText("NITRO app", app.packageName)
        val started = source.startDragAndDrop(data, View.DragShadowBuilder(source), app.packageName, 0)
        if (!started) hidePortal()
    }

    private fun hidePortal() {
        val layer = portalLayer ?: return
        portalLayer = null
        layer.animate().cancel()
        layer.animate().alpha(0f).setDuration(140L).interpolator = NitroMotion.EASE_OUT
        layer.animate().withEndAction { root.removeView(layer) }.start()
    }

    private fun buildPortalLayer(app: NitroApp): FrameLayout {
        val layer = FrameLayout(this).apply {
            background = ColorDrawable(NitroUi.argb(if (darkTheme) 148 else 96, 4, 6, 14))
        }
        layer.setOnDragListener { _, event ->
            if (event.action == DragEvent.ACTION_DRAG_ENDED && !event.result) hidePortal()
            true
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(14), 0, dp(14), dp(16))
        }
        val caption = NitroUi.text(
            this, "Magic Portal  ·  drop ${app.label} on an action", 12f, Color.WHITE,
            medium = true, gravity = Gravity.CENTER
        ).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, 0, 0, dp(10))
        }
        column.addView(caption, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isBaselineAligned = false
            background = NitroUi.glass(this@NitroLibraryActivity, true, palette.accent, 0.3f, 32, 1.1f)
            setPadding(dp(5), dp(10), dp(5), dp(8))
        }
        val pinnedNow = app.packageName in NitroHomeStore.pinned(this)
        addPortalPod(row, if (pinnedNow) "Unpin" else "Pin", if (pinnedNow) NitroIcon.CLOSE else NitroIcon.CHECK,
            palette.accent) {
            val updated = NitroHomeStore.pinned(this).toMutableSet()
            if (pinnedNow) updated.remove(app.packageName) else updated.add(app.packageName)
            if (NitroHomeStore.setPinned(this, updated)) {
                toast("${app.label} ${if (pinnedNow) "unpinned" else "pinned to Home"}")
                refreshAfterPortalChange()
            } else {
                toast("Couldn't save pinned apps.")
            }
        }
        addPortalPod(row, "Hide", NitroIcon.CLOSE, NitroUi.rgb(232, 76, 92)) {
            if (NitroHomeStore.setHidden(this, app.packageName, true)) {
                toast("${app.label} hidden from NITRO")
                refreshAfterPortalChange()
            } else {
                toast("Couldn't hide ${app.label}.")
            }
        }
        addPortalPod(row, "Info", NitroIcon.SETTINGS, NitroTints.controls) {
            NitroApps.openAppInfo(this, app.packageName).onFailure {
                toast("Couldn't open app info for ${app.label}.")
            }
        }
        addPortalPod(row, "Open", NitroIcon.CHEVRON_RIGHT, NitroTints.phone) { launchApp(app) }
        column.addView(row, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        layer.addView(column, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        ))
        applyInsets(layer)
        return layer
    }

    private fun addPortalPod(
        row: LinearLayout,
        label: String,
        icon: NitroIcon,
        tint: Int,
        onDrop: () -> Unit
    ) {
        val circleBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(NitroUi.withAlpha(tint, 215))
            setStroke(dp(1), NitroUi.argb(120, 255, 255, 255))
        }
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        val circle = FrameLayout(this).apply {
            background = circleBg
            addView(NitroIconView(this@NitroLibraryActivity).apply {
                this.icon = icon
                this.tint = Color.WHITE
            }, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        }
        tile.addView(circle, LinearLayout.LayoutParams(dp(46), dp(46)))
        tile.addView(NitroUi.text(this, label, 10.5f, Color.WHITE, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(6), 0, 0)
            maxLines = 1
        })
        fun rest() {
            circleBg.setColor(NitroUi.withAlpha(tint, 215))
            circleBg.setStroke(dp(1), NitroUi.argb(120, 255, 255, 255))
            tile.animate().scaleX(1f).scaleY(1f).translationY(0f).setDuration(190L)
                .setInterpolator(NitroMotion.EASE_OUT).start()
        }
        tile.setOnDragListener { _, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_ENTERED -> {
                    circleBg.setColor(NitroUi.blend(tint, Color.WHITE, 0.3f))
                    circleBg.setStroke(dp(2), Color.WHITE)
                    tile.animate().scaleX(1.16f).scaleY(1.16f).translationY(-dpF(8f))
                        .setDuration(160L).setInterpolator(NitroMotion.SPRING).start()
                    NitroMotion.haptic(tile)
                }
                DragEvent.ACTION_DRAG_EXITED -> rest()
                DragEvent.ACTION_DROP -> {
                    NitroMotion.haptic(tile)
                    rest()
                    hidePortal()
                    onDrop()
                }
                DragEvent.ACTION_DRAG_ENDED -> rest()
            }
            true
        }
        row.addView(tile, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }

    private fun refreshAfterPortalChange() {
        categorySignature = ""
        lastGridSignature = ""
        renderChipsAndGrid()
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Back handling for Magic Portal")
    override fun onBackPressed() {
        if (portalLayer != null) {
            hidePortal()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    private fun launchApp(app: NitroApp) {
        NitroApps.launch(this, app).onSuccess {
            NitroHomeStore.recordLaunch(this, app.packageName)
        }.onFailure {
            android.widget.Toast.makeText(this, "Couldn't open ${app.label}.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        categorySignature = ""
        renderChipsAndGrid()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FOCUS_SEARCH = "focus_search"
        private const val FREQUENT_LIMIT = 10
    }
}
