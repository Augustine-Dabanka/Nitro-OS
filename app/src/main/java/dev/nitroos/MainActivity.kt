package dev.nitroos

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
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
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(17), dp(18), dp(17))
                background = rounded(panel, dp(12))
            }
            card.addView(label(profile.name, 19, primary, true))
            card.addView(label(profile.description, 14, secondary, false).apply { setPadding(0, dp(7), 0, dp(13)) })
            val footer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            footer.addView(label(profile.category, 10, secondary, true), LinearLayout.LayoutParams(0, -2, 1f))
            footer.addView(Button(this).apply {
                text = "View"; textSize = 13f; isAllCaps = false; setTextColor(primary)
                background = rounded(raised, dp(8)); setPadding(dp(16), dp(2), dp(16), dp(2))
                setOnClickListener { showProfile(profile) }
            })
            card.addView(footer)
            root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
        root.addView(label("DEVICE TOOLS", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val cleaner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(16), dp(17), dp(16)); background = rounded(panel, dp(12)) }
        cleaner.addView(label("Bloatware Cleaner", 19, primary, true))
        cleaner.addView(label("Review unnecessary apps and find safe ways to remove or disable them.", 14, secondary, false).apply { setPadding(0, dp(7), 0, dp(14)) })
        cleaner.addView(Button(this).apply {
            text = "Open cleaner"; textSize = 13f; isAllCaps = false; setTextColor(primary)
            background = rounded(raised, dp(8)); setOnClickListener { showCleaner() }
        })
        root.addView(cleaner)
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
        root.addView(Button(this).apply {
            text = "Back to environments"; textSize = 13f; isAllCaps = false; gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setTextColor(secondary); background = rounded(panel, dp(8)); setOnClickListener { showHub() }
        }, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(label("Bloatware Cleaner", 27, primary, true).apply { setPadding(0, dp(24), 0, dp(8)) })
        root.addView(label("A safe app-review tool for reclaiming storage and reducing unwanted background activity.", 15, secondary, false))
        root.addView(label("CLEANUP WORKFLOW", 11, secondary, true).apply { setPadding(0, dp(28), 0, dp(12)) })
        val steps = listOf(
            "1. Scan installed apps — planned feature; package visibility permission and device testing required.",
            "2. Classify apps — user-installed, optional vendor apps, disable-able system apps, and protected essentials.",
            "3. Review recommendations — show app name, package, reason flagged, and risks before any action.",
            "4. Clean with user approval — uninstall apps or open Android settings to disable supported packages.",
            "5. Keep a recovery log — record actions and offer re-enable guidance when Android permits."
        )
        steps.forEach { step ->
            val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), dp(14), dp(15), dp(14)); background = rounded(panel, dp(10)) }
            card.addView(label(step, 14, primary, false))
            root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
        }
        root.addView(label("IMPORTANT SAFETY LIMIT", 11, accent, true).apply { setPadding(0, dp(22), 0, dp(10)) })
        root.addView(label("Android blocks ordinary apps from silently removing many preinstalled system packages. Nitro OS must never auto-delete unknown packages or core services. Root/ADB cleanup, if added later, will be an opt-in advanced workflow with explicit confirmation and restore guidance.", 14, secondary, false))
        root.addView(label("CURRENT STATUS: UI AND WORKFLOW CONCEPT ONLY. No device scan, uninstall, disable, or root/ADB action is implemented yet.", 12, accent, true).apply { setPadding(0, dp(20), 0, 0) })
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private fun showProfile(profile: EnvironmentProfile) {
        val root = rootColumn()
        root.addView(Button(this).apply {
            text = "Back to environments"; textSize = 13f; isAllCaps = false; gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setTextColor(secondary); background = rounded(panel, dp(8)); setOnClickListener { showHub() }
        }, LinearLayout.LayoutParams(-1, dp(48)))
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

    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        letterSpacing = if (size <= 12) 0.06f else 0f
    }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat(); setStroke(dp(1), border) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}