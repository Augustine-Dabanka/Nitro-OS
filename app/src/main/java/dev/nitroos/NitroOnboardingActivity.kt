package dev.nitroos

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * First-run personalisation. This screen only offers options that this build can apply.
 * Unsupported appearance/clock variants are explained rather than shown as working controls.
 */
class NitroOnboardingActivity : Activity() {
    private var step = 0
    private var theme = NitroSetupPreferences.THEME_SYSTEM
    private var layout = NitroSetupPreferences.LAYOUT_BALANCED
    private var iconStyle = NitroSetupPreferences.ICON_ADAPTIVE
    private var clockStyle = NitroSetupPreferences.CLOCK_DIGITAL
    private lateinit var page: LinearLayout
    private lateinit var progress: LinearLayout

    private val canvas: Int get() = getColor(R.color.nitro_canvas)
    private val surface: Int get() = getColor(R.color.nitro_surface)
    private val raised: Int get() = getColor(R.color.nitro_surface_elevated)
    private val ink: Int get() = getColor(R.color.nitro_text_primary)
    private val muted: Int get() = getColor(R.color.nitro_text_secondary)
    private val outline: Int get() = getColor(R.color.nitro_outline_subtle)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val draft = getSharedPreferences(NitroSetupPreferences.PREFS_NAME, MODE_PRIVATE)
        if (NitroSetupPreferences.isComplete(this)) {
            openHome()
            return
        }
        step = savedInstanceState?.getInt("step")
            ?: draft.getInt("draft_step", 0).coerceIn(0, 4)
        theme = draft.getString("draft_theme", NitroSetupPreferences.THEME_SYSTEM) ?: NitroSetupPreferences.THEME_SYSTEM
        layout = NitroSetupPreferences.normalizeLayout(draft.getString("draft_layout", NitroSetupPreferences.LAYOUT_BALANCED))
        iconStyle = draft.getString("draft_icon_style", NitroSetupPreferences.ICON_ADAPTIVE)
            ?.takeIf { it == NitroSetupPreferences.ICON_CIRCULAR } ?: NitroSetupPreferences.ICON_ADAPTIVE
        clockStyle = NitroSetupPreferences.CLOCK_DIGITAL
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("step", step)
        super.onSaveInstanceState(outState)
    }

    private fun render() {
        window.statusBarColor = canvas
        window.navigationBarColor = canvas
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(18), dp(24), dp(18))
            setBackgroundColor(canvas)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(label("NITRO", 13, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(action("Skip setup") { finishWithDefaults() })
        page.addView(header)

        progress = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(24), 0, dp(22))
        }
        repeat(4) { index ->
            val segment = View(this).apply {
                background = rounded(if (index < step || step == 4) ink else outline, dp(4))
            }
            progress.addView(segment, LinearLayout.LayoutParams(0, dp(4), 1f).apply {
                if (index > 0) leftMargin = dp(5)
            })
        }
        page.addView(progress)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(18))
        }
        when (step) {
            0 -> renderAppearance(content)
            1 -> renderLayout(content)
            2 -> renderIcons(content)
            3 -> renderClock(content)
            else -> renderReview(content)
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (step > 0) footer.addView(secondaryButton("Back") {
            step--
            saveDraft()
            render()
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { rightMargin = dp(8) })
        footer.addView(primaryButton(if (step == 4) "Finish setup" else "Continue") {
            if (step == 4) finishSetup() else {
                step = (step + 1).coerceAtMost(4)
                saveDraft()
                render()
            }
        }, LinearLayout.LayoutParams(0, dp(52), 1f))
        page.addView(footer)
        setContentView(page)
    }

    private fun renderAppearance(target: LinearLayout) {
        target.addView(label("Make NITRO yours.", 30, ink, true))
        target.addView(label("Choose how NITRO follows your device.", 15, muted, false).apply {
            setPadding(0, dp(8), 0, dp(25))
        })
        target.addView(option("System", "Follows your phone's light or dark appearance.", true, true) { theme = NitroSetupPreferences.THEME_SYSTEM; saveDraft(); render() })
        target.addView(option("Light", "Appearance override is not available in this build yet.", false, false) {})
        target.addView(option("Dark", "Appearance override is not available in this build yet.", false, false) {})
        target.addView(label("System is the supported choice for this first build. You can revisit appearance settings as NITRO grows.", 12, muted, false)
            .apply { setPadding(0, dp(14), 0, 0) })
    }

    private fun renderLayout(target: LinearLayout) {
        target.addView(label("Choose your layout.", 30, ink, true))
        target.addView(label("Decide how much space your apps should use.", 15, muted, false).apply {
            setPadding(0, dp(8), 0, dp(25))
        })
        listOf(
            Triple(NitroSetupPreferences.LAYOUT_MINIMAL, "More breathing room.", "Fewer columns and more open space."),
            Triple(NitroSetupPreferences.LAYOUT_BALANCED, "A comfortable balance.", "A practical mix of app density and spacing."),
            Triple(NitroSetupPreferences.LAYOUT_DENSE, "More apps at once.", "A denser grid for larger app collections.")
        ).forEach { item ->
            target.addView(option(item.first, item.second + " " + item.third, layout == item.first, true) {
                layout = item.first
                saveDraft()
                render()
            })
        }
    }

    private fun renderIcons(target: LinearLayout) {
        target.addView(label("Choose your icons.", 30, ink, true))
        target.addView(label("Pick how app icons are presented.", 15, muted, false).apply {
            setPadding(0, dp(8), 0, dp(25))
        })
        target.addView(option("Adaptive", "Use the app icon as provided by Android.", iconStyle == NitroSetupPreferences.ICON_ADAPTIVE, true) {
            iconStyle = NitroSetupPreferences.ICON_ADAPTIVE
            saveDraft()
            render()
        })
        target.addView(option("Circular", "Present app icons inside a circular mask.", iconStyle == NitroSetupPreferences.ICON_CIRCULAR, true) {
            iconStyle = NitroSetupPreferences.ICON_CIRCULAR
            saveDraft()
            render()
        })
        target.addView(option("Original", "Separate original-icon management is not available yet.", false, false) {})
    }

    private fun renderClock(target: LinearLayout) {
        target.addView(label("Choose your clock.", 30, ink, true))
        target.addView(label("Choose the clock style for your Home Screen.", 15, muted, false).apply {
            setPadding(0, dp(8), 0, dp(25))
        })
        val preview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded(raised, dp(18))
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }
        preview.addView(label("10:45", 46, ink, true).apply { gravity = Gravity.CENTER })
        preview.addView(label("Wednesday, 23 December", 13, muted, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        })
        target.addView(preview, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
        target.addView(option("Digital", "A clean digital clock with system time formatting.", true, true) {})
        target.addView(option("Classic", "Alternative clock faces are not available in this build yet.", false, false) {})
        target.addView(option("Small", "Compact clock sizing is coming in a later build.", false, false) {})
    }

    private fun renderReview(target: LinearLayout) {
        target.addView(label("Your NITRO is ready.", 30, ink, true))
        target.addView(label("Review your choices before entering your new Home Screen.", 15, muted, false)
            .apply { setPadding(0, dp(8), 0, dp(24)) })
        val summary = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(raised, dp(18))
            setPadding(dp(17), dp(8), dp(17), dp(8))
        }
        summary.addView(summaryRow("Appearance", theme))
        summary.addView(summaryRow("Home layout", layout))
        summary.addView(summaryRow("Icons", iconStyle))
        summary.addView(summaryRow("Clock", clockStyle))
        target.addView(summary)
        target.addView(label("You can change supported settings later. NITRO will not silently move or delete your apps.", 12, muted, false)
            .apply { setPadding(0, dp(16), 0, 0) })
    }

    private fun option(title: String, description: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(if (selected) surface else raised, dp(14))
            setPadding(dp(16), dp(15), dp(16), dp(15))
            alpha = if (enabled) 1f else 0.48f
            isClickable = enabled
            isFocusable = enabled
            if (enabled) setOnClickListener { onClick() }
            addView(label(title, 16, ink, true))
            addView(label(description, 12, muted, false).apply { setPadding(0, dp(5), 0, 0) })
            if (selected) addView(label("SELECTED", 10, ink, true).apply { setPadding(0, dp(8), 0, 0) })
            if (!enabled) addView(label("NOT AVAILABLE YET", 9, muted, true).apply { setPadding(0, dp(8), 0, 0) })
        }.also { view ->
            view.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
            view.contentDescription = "$title. $description" + if (selected) ". Selected." else ""
        }

    private fun summaryRow(title: String, value: String) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(12), 0, dp(12))
        addView(label(title, 13, muted, false), LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(value, 14, ink, true))
    }

    private fun saveDraft() {
        getSharedPreferences(NitroSetupPreferences.PREFS_NAME, MODE_PRIVATE).edit()
            .putInt("draft_step", step)
            .putString("draft_theme", theme)
            .putString("draft_layout", layout)
            .putString("draft_icon_style", iconStyle)
            .commit()
    }

    private fun finishWithDefaults() {
        theme = NitroSetupPreferences.THEME_SYSTEM
        layout = NitroSetupPreferences.LAYOUT_BALANCED
        iconStyle = NitroSetupPreferences.ICON_ADAPTIVE
        clockStyle = NitroSetupPreferences.CLOCK_DIGITAL
        finishSetup()
    }

    private fun finishSetup() {
        val saved = NitroSetupPreferences.complete(this, theme, layout, iconStyle, clockStyle)
        if (!saved) {
            android.widget.Toast.makeText(this, "NITRO couldn't save your setup. Please try again.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        openHome()
    }

    private fun openHome() {
        startActivity(Intent(this, NitroHomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    private fun secondaryButton(text: String, action: () -> Unit) = button(text, false, action)
    private fun primaryButton(text: String, action: () -> Unit) = button(text, true, action)

    private fun button(text: String, primary: Boolean, action: () -> Unit) = TextView(this).apply {
        this.text = text
        gravity = Gravity.CENTER
        textSize = 14f
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        setTextColor(if (primary) canvas else ink)
        background = rounded(if (primary) ink else raised, dp(14))
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    private fun action(text: String, action: () -> Unit) = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTextColor(ink)
        setPadding(dp(12), dp(10), 0, dp(10))
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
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
        setStroke(dp(1), outline)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
