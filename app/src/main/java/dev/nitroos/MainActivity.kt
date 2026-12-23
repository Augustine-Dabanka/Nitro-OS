package dev.nitroos

import android.app.Activity
import android.app.role.RoleManager
import android.os.Build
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
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val page get() = getColor(R.color.nitro_canvas)
    private val panel get() = getColor(R.color.nitro_surface)
    private val raised get() = getColor(R.color.nitro_surface_elevated)
    private val primary get() = getColor(R.color.nitro_text_primary)
    private val secondary get() = getColor(R.color.nitro_text_secondary)
    private val accent get() = getColor(R.color.nitro_accent)
    private val green get() = getColor(R.color.nitro_success)
    private val border get() = getColor(R.color.nitro_outline_subtle)
    private var searchText = ""

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); showHub() }

    private fun rootColumn() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(24), dp(22), dp(30))
        setBackgroundColor(page)
    }

    private fun showHub() {
        val root = rootColumn()
        root.addView(label("NITRO  /  DEVICE COMPANION", 11, accent, true))
        root.addView(label("Make your device\nwork smarter.", 31, primary, true).apply { setPadding(0, dp(14), 0, dp(8)) })
        root.addView(label("Device insight, app management and Nitro Home — your native Android launcher.", 14, secondary, false))
        root.addView(label("YOUR DEVICE", 11, secondary, true).apply { setPadding(0, dp(26), 0, dp(12)) })
        val insight = card()
        insight.addView(label("Device Insight", 19, primary, true))
        insight.addView(label("Android, memory, storage and screen details.", 13, secondary, false).apply { setPadding(0, dp(7), 0, dp(15)) })
        insight.addView(actionButton("View device report  →", true) { startActivity(Intent(this, DeviceInsightActivity::class.java)) })
        root.addView(insight, bottomParams())
        val cleaner = card()
        cleaner.addView(label("App cleanup", 19, primary, true))
        cleaner.addView(label("Find optional apps to review. See system apps separately and let Android handle uninstalling.", 13, secondary, false).apply { setPadding(0, dp(7), 0, dp(15)) })
        cleaner.addView(actionButton("Review installed apps  →", true) { showCleaner() })
        root.addView(cleaner, bottomParams())
        val launcher = card()
        launcher.addView(label("Nitro Home", 19, primary, true))
        launcher.addView(label("Use Nitro as your Android home screen. Get an app grid, search, and a hide/unhide manager. Android keeps control of the default-home choice.", 13, secondary, false).apply { setPadding(0, dp(7), 0, dp(15)) })
        launcher.addView(actionButton("Choose default Home app  →", true) { requestHomeRole() })
        launcher.addView(actionButton("Open Nitro launcher", false) { startActivity(Intent(this, NitroHomeActivity::class.java)) })
        root.addView(launcher, bottomParams())
        val privateSpace = card()
        privateSpace.addView(label("Android Private Space", 17, primary, true))
        privateSpace.addView(label("For stronger app privacy, use Android built-in Private Space (supported Android 15+ devices). Nitro cannot hide apps from system Settings or create a private profile itself.", 12, secondary, false).apply { setPadding(0, dp(7), 0, dp(12)) })
        privateSpace.addView(actionButton("Open Android Settings  →", false) { startActivity(Intent(Settings.ACTION_SETTINGS)) })
        root.addView(privateSpace, bottomParams())
        root.addView(label("RUNTIME LAB", 11, secondary, true).apply { setPadding(0, dp(22), 0, dp(12)) })
        val runtime = card()
        runtime.addView(label("iDroid compatibility research", 18, primary, true))
        runtime.addView(label("Architecture study and native capability probes based on iDroid. No guest runtime is bundled or claimed yet.", 13, secondary, false).apply { setPadding(0, dp(7), 0, dp(14)) })
        runtime.addView(actionButton("Open Runtime Lab  →", false) { startActivity(Intent(this, RuntimeResearchActivity::class.java)) })
        root.addView(runtime, bottomParams())
        root.addView(label("Nitro Home is a native Android launcher. iDroid compatibility work remains a separate experimental research track.", 11, secondary, false).apply { gravity = Gravity.CENTER; setPadding(0, dp(20), 0, 0) })
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private fun requestHomeRole() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    startActivity(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                }
            }
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Exception) {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    private fun showCleaner() {
        val root = rootColumn()
        root.addView(actionButton("←  Dashboard", false) { showHub() }, LinearLayout.LayoutParams(-1, dp(44)))
        root.addView(label("App cleanup", 29, primary, true).apply { setPadding(0, dp(20), 0, dp(7)) })
        root.addView(label("Review installed apps. Nitro never removes anything automatically.", 13, secondary, false))
        val intro = card()
        intro.addView(label("How suggestions work", 15, accent, true))
        intro.addView(label("Optional app flags are based on app name/package signals only. Nitro cannot know reliably whether an app is unused or guarantee that removing it improves speed. System apps are marked for careful review.", 12, secondary, false).apply { setPadding(0, dp(7), 0, 0) })
        root.addView(intro, bottomParams())
        val search = EditText(this).apply {
            hint = "Search apps or package names"; setHintTextColor(secondary); setTextColor(primary); textSize = 14f
            setSingleLine(true); setPadding(dp(15), dp(12), dp(15), dp(12)); background = rounded(panel, dp(13)); setText(searchText)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(8); bottomMargin = dp(10) })
        val summary = label("Reading installed apps…", 12, secondary, false).apply { setPadding(0, dp(8), 0, dp(12)) }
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
                    .sortedWith(compareBy<AppEntry> { if (it.info.flags and ApplicationInfo.FLAG_SYSTEM == 0 && isOptionalCandidate(it)) 0 else 1 }.thenBy { it.name.lowercase() })
            } catch (_: Exception) { summary.text = "App inventory unavailable on this device."; return }
            val userApps = apps.filter { it.info.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
            val systemApps = apps.size - userApps.size
            val candidates = userApps.count { isOptionalCandidate(it) }
            summary.text = "${apps.size} apps  •  ${userApps.size} user apps  •  ${systemApps} system apps  •  ${candidates} optional to review"
            if (apps.isEmpty()) list.addView(label("No matching apps.", 14, secondary, false).apply { setPadding(0, dp(18), 0, dp(18)) })
            apps.forEach { entry ->
                val isSystem = entry.info.flags and ApplicationInfo.FLAG_SYSTEM != 0
                val optional = !isSystem && isOptionalCandidate(entry)
                val box = card()
                val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                val icon = ImageView(this).apply { runCatching { setImageDrawable(packageManager.getApplicationIcon(entry.info)) }; scaleType = ImageView.ScaleType.FIT_CENTER }
                top.addView(icon, LinearLayout.LayoutParams(dp(44), dp(44)).apply { rightMargin = dp(12) })
                val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                titles.addView(label(entry.name, 15, primary, true))
                val status = when { isSystem -> "SYSTEM APP  •  PROTECTED"; optional -> "OPTIONAL APP  •  REVIEW"; else -> "USER APP  •  REVIEW MANUALLY" }
                titles.addView(label(status, 10, if (optional) green else secondary, true).apply { setPadding(0, dp(4), 0, 0) })
                top.addView(titles, LinearLayout.LayoutParams(0, -2, 1f)); box.addView(top)
                box.addView(label(entry.info.packageName, 10, secondary, false).apply { setPadding(0, dp(10), 0, dp(8)) })
                if (optional) box.addView(label("Flagged by name/category signal only. Check what it does before uninstalling.", 11, secondary, false).apply { setPadding(0, 0, 0, dp(10)) })
                val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                actions.addView(actionButton("App info", false) { openAppSettings(entry.info.packageName) }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(6) })
                if (!isSystem) actions.addView(actionButton("Uninstall", false) { requestUninstall(entry.info.packageName) }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = dp(6) })
                else actions.addView(label("Don't remove blindly", 10, secondary, false).apply { gravity = Gravity.CENTER_VERTICAL }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = dp(6) })
                box.addView(actions); list.addView(box, bottomParams())
            }
        }
        render(searchText)
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { searchText = s?.toString().orEmpty(); render(searchText) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        root.addView(label("Android displays its own uninstall confirmation. Nitro cannot silently remove protected system apps.", 11, secondary, false).apply { setPadding(0, dp(18), 0, 0) })
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private fun isOptionalCandidate(entry: AppEntry): Boolean {
        val text = (entry.name + " " + entry.info.packageName).lowercase()
        return listOf("promo", "promotion", "trial", "demo", "shopping", "store", "gamecenter", "game center", "appcenter", "app center", "hotapps", "hot apps", "recommend", "booking", "coupon", "marketplace").any { text.contains(it) }
    }

    private data class AppEntry(val info: ApplicationInfo, val name: String)
    private fun openAppSettings(pkg: String) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))) }
    private fun requestUninstall(pkg: String) { startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))) }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(17), dp(16), dp(17), dp(16))
        // Restrained glass-like surface: slight translucency, a fine edge and low elevation.
        // Keep the page background flat; avoid blur APIs and gradients that hurt device performance.
        background = rounded(panel, dp(16))
        elevation = dp(2).toFloat()
    }
    private fun bottomParams() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
    private fun actionButton(textValue: String, filled: Boolean, action: () -> Unit) = Button(this).apply {
        text = textValue
        textSize = 14f
        isAllCaps = false
        // Filled actions use high-contrast ivory text; the previous dark-on-blue
        // label treatment was difficult to read and looked like a disabled control.
        setTextColor(if (filled) getColor(R.color.nitro_accent_on) else primary)
        background = rounded(if (filled) accent else raised, dp(11))
        setPadding(dp(14), dp(3), dp(14), dp(3))
        minHeight = dp(48)
        minWidth = 0
        stateListAnimator = null
        elevation = 0f
        setOnClickListener { action() }
    }
    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        letterSpacing = if (size <= 12) 0.04f else 0f
    }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat(); setStroke(dp(1), border) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
