package dev.nitroos

import android.app.Activity
import android.app.AlertDialog
import android.content.SharedPreferences
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.content.pm.PackageManager
import android.text.TextWatcher
import android.text.Editable
import android.text.TextUtils

/**
 * iOS-inspired launcher-style experience hosted by Android.
 * It uses Android's installed-app launch intents and does not replace
 * Android system UI or claim to be Apple's iOS.
 */
class IosExperienceActivity : Activity() {
    private val backgroundColor = Color.rgb(247, 242, 234)
    private val panelColor = Color.rgb(235, 226, 214)
    private val foregroundColor = Color.rgb(27, 27, 29)
    private val mutedColor = Color.rgb(100, 94, 86)
    private var query = ""
    private lateinit var appList: LinearLayout
    private lateinit var hiddenPrefs: SharedPreferences
    private var showHiddenManager = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hiddenPrefs = getSharedPreferences("nitro_hidden_apps", MODE_PRIVATE)
        showHome()
    }

    private fun showHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(20))
            setBackgroundColor(backgroundColor)
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(label("NITRO OS", 16, foregroundColor, true), LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(action("Hidden apps") { showHiddenManager = !showHiddenManager; showHome() })
        top.addView(action("Control Center") { showControlCenter() })
        root.addView(top)

        root.addView(label("Hello, Explorer", 26, foregroundColor, true).apply {
            setPadding(0, dp(24), 0, dp(4))
        })
        root.addView(label("Your apps, organized.", 14, mutedColor, false))
        root.addView(label(if (showHiddenManager) "Hidden apps • Tap an app to restore it" else "Long-press an app to hide it from Nitro Home and search", 11, mutedColor, false).apply { setPadding(0, dp(8), 0, 0) })
        val search = EditText(this).apply {
            hint = "Search apps"
            setHintTextColor(mutedColor)
            setTextColor(this@IosExperienceActivity.foregroundColor)
            textSize = 14f
            setSingleLine(true)
            setPadding(dp(15), dp(12), dp(15), dp(12))
            background = rounded(panelColor, dp(14))
            setText(query)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)).apply {
            topMargin = dp(20)
            bottomMargin = dp(18)
        })
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroller = ScrollView(this).apply {
            isFillViewport = true
            addView(appList)
        }
        root.addView(scroller, LinearLayout.LayoutParams(-1, 0, 1f))
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s?.toString().orEmpty()
                renderApps()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        renderApps()
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = rounded(Color.rgb(235, 226, 214), dp(18))
            elevation = dp(3).toFloat()
        }
        // Real launch shortcuts: invoke Android intents rather than drawing inert labels.
        listOf(
            DockShortcut("Phone", "☎", Intent(Intent.ACTION_DIAL)),
            DockShortcut("Messages", "▤", Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:"))),
            DockShortcut("Browser", "◎", Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com"))),
            DockShortcut("Camera", "◉", Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE))
        ).forEach { shortcut ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(5), dp(7), dp(5), dp(7))
                isClickable = true
                isFocusable = true
                background = rounded(Color.rgb(250, 247, 242), dp(13))
                setOnClickListener { launchDockShortcut(shortcut) }
            }
            cell.addView(label(shortcut.glyph, 24, foregroundColor, true).apply { gravity = Gravity.CENTER })
            cell.addView(label(shortcut.name, 10, mutedColor, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(3), 0, 0)
            })
            dock.addView(cell, LinearLayout.LayoutParams(0, dp(62), 1f).apply {
                leftMargin = dp(3); rightMargin = dp(3)
            })
        }
        root.addView(dock, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        root.addView(label("Nitro OS • Android launcher experience", 10, mutedColor, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })
        setContentView(root)
    }

    private data class DockShortcut(val name: String, val glyph: String, val intent: Intent)

    private fun launchDockShortcut(shortcut: DockShortcut) {
        try {
            val intent = shortcut.intent
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                android.widget.Toast.makeText(this, "No " + shortcut.name.lowercase() + " app is available. Install or enable one in Android.", android.widget.Toast.LENGTH_LONG).show()
            }
        } catch (_: Exception) {
            android.widget.Toast.makeText(this, "Android could not open " + shortcut.name + ".", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun appGridColumns(): Int {
        // Adapt to the current Android window width, not the device brand.
        val widthDp = resources.configuration.screenWidthDp
        return when {
            widthDp < 360 -> 3
            widthDp < 600 -> 4
            widthDp < 840 -> 5
            else -> 6
        }
    }

    private fun renderApps() {
        appList.removeAllViews()
        val apps = try {
            packageManager.getInstalledApplications(PackageManagerFlags)
                .filter { it.packageName != packageName && packageManager.getLaunchIntentForPackage(it.packageName) != null }
                .map { info ->
                    val name = runCatching { packageManager.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)
                    AppTile(info, name)
                }
                .filter { app ->
                    val hidden = hiddenPrefs.getBoolean(app.info.packageName, false)
                    (showHiddenManager && hidden || !showHiddenManager && !hidden) &&
                        (showHiddenManager || app.name.contains(query, true) || app.info.packageName.contains(query, true))
                }
                .sortedBy { it.name.lowercase() }
        } catch (_: Exception) {
            appList.addView(label("App list unavailable on this device.", 13, mutedColor, false))
            return
        }
        if (apps.isEmpty()) {
            appList.addView(label("No apps found.", 13, mutedColor, false).apply { setPadding(0, dp(12), 0, dp(12)) })
            return
        }
        val columns = appGridColumns()
        apps.chunked(columns).forEach { group ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
            }
            group.forEach { app ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(4), dp(9), dp(4), dp(14))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        if (showHiddenManager) {
                            hiddenPrefs.edit().putBoolean(app.info.packageName, false).apply()
                            renderApps()
                        } else {
                            packageManager.getLaunchIntentForPackage(app.info.packageName)?.let { startActivity(it) }
                        }
                    }
                    setOnLongClickListener {
                        if (!showHiddenManager) {
                            AlertDialog.Builder(this@IosExperienceActivity)
                                .setTitle("Hide app?")
                                .setMessage("This removes the app from Nitro Home and Nitro search. Android Settings and other launchers may still show it. For stronger privacy, use Android Private Space.")
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Hide") { _, _ ->
                                    hiddenPrefs.edit().putBoolean(app.info.packageName, true).apply()
                                    renderApps()
                                }.show()
                        }
                        true
                    }
                }
                val icon = ImageView(this).apply {
                    runCatching { setImageDrawable(packageManager.getApplicationIcon(app.info)) }
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                tile.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
                tile.addView(label(app.name, 10, foregroundColor, false).apply {
                    gravity = Gravity.CENTER
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(0, dp(6), 0, 0)
                })
                row.addView(tile, LinearLayout.LayoutParams(0, dp(88), 1f))
            }
            repeat(columns - group.size) { row.addView(View(this), LinearLayout.LayoutParams(0, dp(88), 1f)) }
            appList.addView(row)
        }
    }

    private fun showControlCenter() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(30), dp(22), dp(24))
            setBackgroundColor(backgroundColor)
        }
        root.addView(action("Back to Home") { showHome() })
        root.addView(label("Control Center", 27, foregroundColor, true).apply {
            setPadding(0, dp(25), 0, dp(8))
        })
        root.addView(label("Android-managed quick settings shortcuts", 13, mutedColor, false))
        root.addView(action("Wi-Fi settings") {
            startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))
        }.apply { setPadding(dp(14), dp(15), dp(14), dp(15)) }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(20) })
        root.addView(action("Bluetooth settings") {
            startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
        }.apply { setPadding(dp(14), dp(15), dp(14), dp(15)) }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })
        root.addView(action("System settings") {
            startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
        }.apply { setPadding(dp(14), dp(15), dp(14), dp(15)) }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })
        root.addView(label("Nitro OS does not bypass Android security or directly toggle restricted system controls.", 12, mutedColor, false).apply {
            setPadding(0, dp(22), 0, 0)
        })
        setContentView(root)
    }

    private fun action(title: String, onTap: () -> Unit) = TextView(this).apply {
        text = title
        textSize = 13f
        setTextColor(this@IosExperienceActivity.foregroundColor)
        gravity = Gravity.CENTER
        background = rounded(panelColor, dp(12))
        isClickable = true
        isFocusable = true
        setOnClickListener { onTap() }
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
        setStroke(dp(1), Color.rgb(218, 207, 193))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private data class AppTile(val info: ApplicationInfo, val name: String)

    companion object {
        private const val PackageManagerFlags = 0
    }
}
