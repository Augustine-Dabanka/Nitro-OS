package dev.nitroos

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.StatFs
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Native Nitro Home launcher. App visibility is launcher-only; Android controls execution. */
class IosExperienceActivity : Activity() {
    private val page = Color.rgb(248, 244, 237)
    private val surface = Color.rgb(255, 252, 247)
    private val panel = Color.rgb(239, 232, 221)
    private val ink = Color.rgb(28, 27, 25)
    private val muted = Color.rgb(111, 104, 95)
    private val stroke = Color.rgb(224, 215, 202)
    private var query = ""
    private var hiddenMode = false
    private lateinit var hidden: SharedPreferences
    private lateinit var appList: LinearLayout
    private var apps: List<AppTile> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = page
        window.navigationBarColor = page
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        hidden = getSharedPreferences("nitro_hidden_apps", MODE_PRIVATE)
        refreshApps()
        showHome()
    }

    override fun onResume() {
        super.onResume()
        if (::appList.isInitialized) { refreshApps(); renderApps() }
    }

    private fun refreshApps() {
        apps = try {
            packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { it.packageName != packageName && packageManager.getLaunchIntentForPackage(it.packageName) != null }
                .map { AppTile(it, runCatching { packageManager.getApplicationLabel(it).toString() }.getOrDefault(it.packageName)) }
                .sortedBy { it.name.lowercase(Locale.getDefault()) }
        } catch (_: Exception) { emptyList() }
    }

    private fun showHome() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(page) }
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false; setPadding(dp(20), dp(17), dp(20), dp(12)) }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(label("Nitro OS", 22, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(topButton("⌕", "Search apps") { focusSearch() })
        top.addView(topButton("⚙", "Launcher settings") { launcherSettings() })
        body.addView(top)

        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(surface, dp(19))
            setPadding(dp(19), dp(18), dp(19), dp(18))
        }
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        welcome.addView(label(if (hour < 12) "GOOD MORNING" else if (hour < 17) "GOOD AFTERNOON" else "GOOD EVENING", 11, muted, true))
        welcome.addView(label("Make room for what matters.", 23, ink, true).apply { setPadding(0, dp(7), 0, dp(5)) })
        welcome.addView(label(DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(Date()), 12, muted, false))
        body.addView(welcome, spaced())

        val metrics = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        metrics.addView(metric("Storage", storage(), "Used / total"), LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        metrics.addView(metric("Installed apps", apps.size.toString(), "Ready to open"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6) })
        body.addView(metrics, spaced())

        val search = EditText(this).apply {
            hint = "Search apps"; setHintTextColor(muted); setTextColor(ink); textSize = 14f; isSingleLine = true
            setPadding(dp(15), 0, dp(15), 0); background = rounded(surface, dp(14)); setText(query)
        }
        body.addView(search, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(2); bottomMargin = dp(13) })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { query = s?.toString().orEmpty(); renderApps() }
            override fun afterTextChanged(s: Editable?) {}
        })

        val heading = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        heading.addView(label(if (hiddenMode) "Hidden apps" else "Your apps", 19, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        heading.addView(topButton(if (hiddenMode) "Done" else "Manage", "Manage hidden apps") {
            hiddenMode = !hiddenMode; query = ""; showHome()
        })
        body.addView(heading)
        body.addView(label(if (hiddenMode) "Tap an app to restore it." else "Essentials, media and tools.", 12, muted, false).apply { setPadding(0, dp(4), 0, dp(8)) })
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(appList)
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(buildDock(), LinearLayout.LayoutParams(-1, -2).apply { leftMargin = dp(18); rightMargin = dp(18); topMargin = dp(5); bottomMargin = dp(10) })
        setContentView(root)
        renderApps()
    }

    private fun renderApps() {
        if (!::appList.isInitialized) return
        appList.removeAllViews()
        val visible = apps.filter {
            (hidden.getBoolean(it.info.packageName, false) == hiddenMode) &&
                (query.isBlank() || it.name.contains(query, true) || it.info.packageName.contains(query, true))
        }
        if (visible.isEmpty()) {
            appList.addView(label(if (query.isBlank()) "No apps to show." else "No apps match this search.", 13, muted, false).apply { setPadding(0, dp(18), 0, dp(20)) })
            return
        }
        val sections = if (query.isNotBlank() || hiddenMode) listOf("Search results" to visible) else listOf(
            "Essentials" to visible.filter { group(it) == "Essentials" },
            "Media" to visible.filter { group(it) == "Media" },
            "Tools" to visible.filter { group(it) == "Tools" },
            "More apps" to visible.filter { group(it) == "More apps" }
        )
        sections.filter { it.second.isNotEmpty() }.forEach { (name, items) ->
            if (query.isBlank() && !hiddenMode) appList.addView(label(name, 15, ink, true).apply { setPadding(0, dp(11), 0, dp(5)) })
            addGrid(items)
        }
    }

    private fun group(app: AppTile): String {
        val s = (app.name + " " + app.info.packageName).lowercase(Locale.getDefault())
        return when {
            listOf("camera", "phone", "dialer", "message", "contact", "setting", "file", "play store").any { s.contains(it) } -> "Essentials"
            listOf("youtube", "video", "gallery", "photo", "music", "spotify", "netflix").any { s.contains(it) } -> "Media"
            listOf("calculator", "calendar", "clock", "note", "browser", "chrome", "firefox", "maps", "drive").any { s.contains(it) } -> "Tools"
            else -> "More apps"
        }
    }

    private fun addGrid(items: List<AppTile>) {
        val columns = when { resources.configuration.screenWidthDp < 360 -> 3; resources.configuration.screenWidthDp < 600 -> 4; resources.configuration.screenWidthDp < 840 -> 5; else -> 6 }
        items.chunked(columns).forEach { chunk ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
            chunk.forEach { app ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    setPadding(dp(3), dp(8), dp(3), dp(8)); isClickable = true; isFocusable = true
                    setOnClickListener {
                        if (hiddenMode) { hidden.edit().putBoolean(app.info.packageName, false).apply(); renderApps() }
                        else openApp(app.info.packageName)
                    }
                    setOnLongClickListener { if (!hiddenMode) confirmHide(app); true }
                }
                val icon = ImageView(this).apply {
                    runCatching { setImageDrawable(packageManager.getApplicationIcon(app.info)) }
                    scaleType = ImageView.ScaleType.FIT_CENTER; contentDescription = app.name
                }
                tile.addView(icon, LinearLayout.LayoutParams(dp(49), dp(49)))
                tile.addView(label(app.name, 10, ink, false).apply {
                    gravity = Gravity.CENTER; maxLines = 2; ellipsize = TextUtils.TruncateAt.END; setPadding(0, dp(5), 0, 0)
                }, LinearLayout.LayoutParams(-1, dp(32)))
                row.addView(tile, LinearLayout.LayoutParams(0, dp(91), 1f))
            }
            repeat(columns - chunk.size) { row.addView(View(this), LinearLayout.LayoutParams(0, dp(91), 1f)) }
            appList.addView(row)
        }
    }

    private fun buildDock(): LinearLayout {
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(dp(7), dp(7), dp(7), dp(7)); background = rounded(panel, dp(19)); elevation = dp(2).toFloat()
        }
        val shortcuts = listOf(
            Shortcut("Phone", Intent(Intent.ACTION_DIAL)),
            Shortcut("Messages", Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))),
            Shortcut("Browser", Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))),
            Shortcut("Camera", Intent(MediaStore.ACTION_IMAGE_CAPTURE))
        )
        shortcuts.forEach { item ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; isClickable = true; isFocusable = true
                contentDescription = "Open " + item.name
                setOnClickListener { launchShortcut(item) }
            }
            val icon = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                item.intent.resolveActivity(packageManager)?.let { resolved -> runCatching { setImageDrawable(packageManager.getActivityIcon(resolved)) } }
                if (drawable == null) setImageResource(android.R.drawable.sym_def_app_icon)
            }
            cell.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)))
            cell.addView(label(item.name, 10, ink, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) })
            dock.addView(cell, LinearLayout.LayoutParams(0, dp(57), 1f))
        }
        return dock
    }

    private fun launchShortcut(item: Shortcut) {
        try {
            if (item.intent.resolveActivity(packageManager) != null) startActivity(item.intent)
            else Toast.makeText(this, "No " + item.name.lowercase(Locale.getDefault()) + " app is available.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) { Toast.makeText(this, "Android could not open " + item.name + ".", Toast.LENGTH_LONG).show() }
    }

    private fun openApp(pkg: String) {
        try { packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) } ?: Toast.makeText(this, "This app cannot be opened.", Toast.LENGTH_SHORT).show() }
        catch (_: Exception) { Toast.makeText(this, "Android could not open this app.", Toast.LENGTH_SHORT).show() }
    }

    private fun confirmHide(app: AppTile) {
        AlertDialog.Builder(this).setTitle("Hide " + app.name + "?")
            .setMessage("This removes the app only from Nitro Home and Nitro search. Android Settings and other launchers may still show it.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Hide") { _, _ -> hidden.edit().putBoolean(app.info.packageName, true).apply(); renderApps() }.show()
    }

    private fun launcherSettings() {
        val items = arrayOf("Manage hidden apps", "Android Home settings", "System settings")
        AlertDialog.Builder(this).setTitle("Nitro Home").setItems(items) { _, which ->
            when (which) {
                0 -> { hiddenMode = true; query = ""; showHome() }
                1 -> runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                2 -> startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }.show()
    }

    private fun focusSearch() {
        val field = findEdit(window.decorView) ?: return
        field.requestFocus()
        field.post { (getSystemService(INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager)?.showSoftInput(field, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT) }
    }

    private fun findEdit(v: View): EditText? {
        if (v is EditText) return v
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) findEdit(v.getChildAt(i))?.let { return it }
        return null
    }

    private fun metric(title: String, value: String, note: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = rounded(panel, dp(15)); setPadding(dp(13), dp(12), dp(13), dp(12))
        addView(label(title, 11, muted, true))
        addView(label(value, 18, ink, true).apply { setPadding(0, dp(5), 0, dp(2)) })
        addView(label(note, 10, muted, false))
    }

    private fun storage(): String = runCatching {
        val stat = StatFs(android.os.Environment.getDataDirectory().path)
        val total = stat.totalBytes / (1024.0 * 1024 * 1024)
        val used = total - stat.availableBytes / (1024.0 * 1024 * 1024)
        String.format(Locale.getDefault(), "%.1f / %.0f GB", used, total)
    }.getOrDefault("Unavailable")

    private fun topButton(value: String, description: String, action: () -> Unit) = TextView(this).apply {
        text = value; textSize = 18f; gravity = Gravity.CENTER; setTextColor(ink); contentDescription = description
        isClickable = true; isFocusable = true; background = rounded(surface, dp(11)); setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { leftMargin = dp(7) }
    }

    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat(); setStroke(dp(1), stroke) }
    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private data class AppTile(val info: ApplicationInfo, val name: String)
    private data class Shortcut(val name: String, val intent: Intent)
}
