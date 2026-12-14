package dev.nitroos

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val page = Color.rgb(17, 19, 24)
    private val panel = Color.rgb(26, 29, 36)
    private val raised = Color.rgb(33, 37, 45)
    private val primary = Color.rgb(238, 240, 245)
    private val secondary = Color.rgb(164, 171, 184)
    private val accent = Color.rgb(169, 184, 208)
    private val border = Color.rgb(54, 59, 69)
    private var searchText = ""

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); showHub() }

    private fun rootColumn() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(28), dp(22), dp(30))
        setBackgroundColor(page)
    }

    private fun showHub() {
        val root = rootColumn()
        root.addView(label("NITRO OS", 12, accent, true))
        root.addView(label("Environment hub", 29, primary, true).apply { setPadding(0, dp(12), 0, dp(7)) })
        root.addView(label("Explore different Android interface concepts from one app.", 15, secondary, false))
        root.addView(label("AVAILABLE ENVIRONMENTS", 11, secondary, true).apply { setPadding(0, dp(30), 0, dp(13)) })
        EnvironmentCatalog.profiles.forEach { profile ->
            val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(17), dp(18), dp(17)); background = rounded(panel, dp(12)) }
            card.addView(label(profile.name, 19, primary, true))
            card.addView(label(profile.description, 14, secondary, false).apply { setPadding(0, dp(7), 0, dp(13)) })
            val footer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            footer.addView(label(profile.category, 10, secondary, true), LinearLayout.LayoutParams(0, -2, 1f))
            footer.addView(actionButton("View") { showProfile(profile) })
            card.addView(footer)
            root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
        root.addView(label("DEVICE TOOLS", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val cleaner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(16), dp(17), dp(16)); background = rounded(panel, dp(12)) }
        cleaner.addView(label("Bloatware Cleaner", 19, primary, true))
        cleaner.addView(label("Scan installed apps and review safe options for removing or disabling them.", 14, secondary, false).apply { setPadding(0, dp(7), 0, dp(14)) })
        cleaner.addView(actionButton("Open cleaner") { showCleaner() })
        root.addView(cleaner)
        root.addView(label("DEVICE INSIGHT", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val insight = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(16), dp(17), dp(16)); background = rounded(panel, dp(12)) }
        insight.addView(label("Read-only device report", 19, primary, true))
        insight.addView(label("Android version, CPU ABI, RAM, app-storage volume and display metrics. Values stay on-device.", 14, secondary, false).apply { setPadding(0, dp(7), 0, dp(14)) })
        insight.addView(actionButton("Open Device Insight") { startActivity(Intent(this, DeviceInsightActivity::class.java)) })
        root.addView(insight)
        root.addView(label("RUNTIME RESEARCH", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val runtime = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(16), dp(17), dp(16)); background = rounded(panel, dp(12)) }
        runtime.addView(label("Native capability probe", 19, primary, true))
        runtime.addView(label("A first C++17 / Android NDK milestone. Reports host ABI and verifies native module loading; it does not run iOS apps.", 14, secondary, false).apply { setPadding(0, dp(7), 0, dp(14)) })
        runtime.addView(actionButton("Open runtime research") { startActivity(Intent(this, RuntimeResearchActivity::class.java)) })
        root.addView(runtime)
        root.addView(label("PROJECT STATUS", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val status = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(15), dp(16), dp(15)); background = rounded(panel, dp(10)) }
        status.addView(label("Interface prototype", 15, primary, true))
        status.addView(label("Available in this build", 12, secondary, false).apply { setPadding(0, dp(4), 0, dp(14)) })
        status.addView(label("Guest OS execution", 15, primary, true))
        status.addView(label("Not implemented — runtime research and device testing required", 12, secondary, false).apply { setPadding(0, dp(4), 0, 0) })
        root.addView(status)
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private fun showCleaner() {
        val root = rootColumn()
        root.addView(actionButton("←  Back to environments") { showHub() }, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(label("Bloatware Cleaner", 27, primary, true).apply { setPadding(0, dp(24), 0, dp(8)) })
        root.addView(label("Review installed apps. Nitro OS never auto-removes packages or decides that an app is safe to delete based only on its name.", 14, secondary, false))
        root.addView(label("APP INVENTORY", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val search = EditText(this).apply {
            hint = "Search app name or package"
            setHintTextColor(secondary); setTextColor(primary); textSize = 14f
            setSingleLine(true); setPadding(dp(14), dp(12), dp(14), dp(12)); background = rounded(panel, dp(9))
            setText(searchText)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(50)))
        val summary = label("Scanning installed apps…", 12, secondary, false).apply { setPadding(0, dp(12), 0, dp(12)) }
        root.addView(summary)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        fun render(query: String) {
            list.removeAllViews()
            val apps = try {
                packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter { it.packageName != packageName }
                    .map { info -> AppEntry(info, runCatching { packageManager.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)) }
                    .filter { it.name.contains(query, true) || it.info.packageName.contains(query, true) }
                    .sortedBy { it.name.lowercase() }
            } catch (e: Exception) {
                summary.text = "Could not read installed apps. Check device compatibility and try again."
                return
            }
            val userCount = apps.count { (it.info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            val systemCount = apps.size - userCount
            summary.text = "Found ${apps.size} apps • ${userCount} user apps • ${systemCount} system apps"
            if (apps.isEmpty()) list.addView(label("No matching apps.", 14, secondary, false).apply { setPadding(0, dp(16), 0, dp(16)) })
            apps.forEach { entry ->
                val isSystem = (entry.info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(13), dp(14), dp(13)); background = rounded(panel, dp(10)) }
                val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                val icon = ImageView(this).apply {
                    runCatching { setImageDrawable(packageManager.getApplicationIcon(entry.info)) }
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                top.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(12) })
                val titleBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                titleBlock.addView(label(entry.name, 15, primary, true))
                titleBlock.addView(label(if (isSystem) "SYSTEM APP" else "USER-INSTALLED APP", 10, accent, true).apply { setPadding(0, dp(4), 0, 0) })
                top.addView(titleBlock, LinearLayout.LayoutParams(0, -2, 1f))
                card.addView(top)
                card.addView(label(entry.info.packageName, 11, secondary, false).apply { setPadding(0, dp(10), 0, dp(12)) })
                val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                actions.addView(actionButton("App settings") { openAppSettings(entry.info.packageName) }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(6) })
                if (!isSystem) actions.addView(actionButton("Uninstall") { requestUninstall(entry.info.packageName) }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = dp(6) })
                else actions.addView(label("System app: review carefully", 10, secondary, false).apply { gravity = Gravity.CENTER_VERTICAL }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = dp(6) })
                card.addView(actions)
                list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
            }
        }
        render(searchText)
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { searchText = s?.toString().orEmpty(); render(searchText) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        root.addView(label("SAFETY", 11, accent, true).apply { setPadding(0, dp(24), 0, dp(9)) })
        root.addView(label("Android handles uninstall confirmation. System apps are not auto-disabled or removed; use their Android App info screen to review any supported disable option. Removing essential packages can break calls, connectivity, updates, or device security.", 12, secondary, false))
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private data class AppEntry(val info: ApplicationInfo, val name: String)

    private fun openAppSettings(pkg: String) {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
    }

    private fun requestUninstall(pkg: String) {
        startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
    }

    private fun showProfile(profile: EnvironmentProfile) {
        if (profile.id == "ios-inspired") {
            startActivity(Intent(this, IosExperienceActivity::class.java))
            return
        }
        val root = rootColumn()
        root.addView(actionButton("←  Back to environments") { showHub() }, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(label(profile.name, 27, primary, true).apply { setPadding(0, dp(24), 0, dp(8)) })
        root.addView(label(profile.description, 15, secondary, false))
        root.addView(label("PREVIEW", 11, secondary, true).apply { setPadding(0, dp(30), 0, dp(13)) })
        val preview = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(20), dp(34), dp(20), dp(34)); background = rounded(panel, dp(14)) }
        preview.addView(label("NITRO OS", 11, secondary, true))
        preview.addView(label("Your environment", 24, primary, true).apply { setPadding(0, dp(13), 0, dp(25)) })
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER }
        listOf("Phone", "Files", "Apps", "Settings").forEach { name ->
            val tile = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(5), dp(13), dp(5), dp(13)); background = rounded(raised, dp(9)) }
            tile.addView(label(name.take(1), 20, primary, true))
            tile.addView(label(name, 10, secondary, false).apply { setPadding(0, dp(6), 0, 0) })
            row.addView(tile, LinearLayout.LayoutParams(0, dp(74), 1f).apply { setMargins(dp(4), 0, dp(4), 0) })
        }
        preview.addView(row)
        preview.addView(label("Interface concept only", 11, secondary, false).apply { setPadding(0, dp(22), 0, 0) })
        root.addView(preview)
        root.addView(label("ABOUT THIS MODULE", 11, secondary, true).apply { setPadding(0, dp(28), 0, dp(12)) })
        root.addView(label("This is an original interface study inspired by common Android design patterns. It does not contain or boot manufacturer firmware.", 14, secondary, false))
        root.addView(label("Future work: interactive profiles, saved preferences, device capability reporting, and a separately tested guest runtime.", 14, secondary, false).apply { setPadding(0, dp(15), 0, 0) })
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private fun actionButton(textValue: String, action: () -> Unit) = Button(this).apply {
        text = textValue; textSize = 13f; isAllCaps = false; setTextColor(primary)
        background = rounded(raised, dp(8)); setPadding(dp(12), dp(2), dp(12), dp(2)); setOnClickListener { action() }
    }
    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        letterSpacing = if (size <= 12) 0.06f else 0f
    }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat(); setStroke(dp(1), border) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
