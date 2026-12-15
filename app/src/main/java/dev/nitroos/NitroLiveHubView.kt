package dev.nitroos

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/**
 * First native Nitro Live Hub surface.
 *
 * Stage 1 intentionally owns only an in-launcher countdown activity. It does not
 * pretend to read notifications, control media, or draw over other applications.
 * The expiry timestamp is persisted so the remaining time survives launcher restarts.
 */
class NitroLiveHubView(context: Context) : LinearLayout(context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("nitro_live_hub", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private val compactLabel: TextView
    private val expandedPanel: LinearLayout
    private var expanded = false
    private var attached = false

    private val ticker = object : Runnable {
        override fun run() {
            refreshState()
            if (attached && expiryTime() > System.currentTimeMillis()) {
                handler.postDelayed(this, 1_000L)
            }
        }
    }

    private val ink = context.getColor(R.color.nitro_text_primary)
    private val muted = context.getColor(R.color.nitro_text_secondary)
    private val accent = context.getColor(R.color.nitro_accent)
    private val surface = context.getColor(R.color.nitro_surface)
    private val outline = context.getColor(R.color.nitro_outline_subtle)

    init {
        orientation = VERTICAL
        isFocusable = true
        isClickable = true
        background = panelBackground()
        setPadding(dp(14), dp(11), dp(14), dp(11))

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val indicator = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accent)
            }
            contentDescription = "Nitro Live Hub active"
        }
        header.addView(indicator, LayoutParams(dp(8), dp(8)))
        compactLabel = TextView(context).apply {
            text = "NITRO LIVE  ·  READY"
            textSize = 12f
            letterSpacing = 0.035f
            setTextColor(ink)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(9), 0, 0, 0)
            maxLines = 1
        }
        header.addView(compactLabel, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        header.addView(TextView(context).apply {
            text = "＋"
            textSize = 17f
            setTextColor(muted)
            gravity = Gravity.CENTER
            contentDescription = "Expand Nitro Live Hub"
        }, LayoutParams(dp(24), dp(24)))
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, dp(26)))

        expandedPanel = LinearLayout(context).apply {
            orientation = VERTICAL
            visibility = View.GONE
            setPadding(0, dp(12), 0, 0)
        }
        expandedPanel.addView(TextView(context).apply {
            text = "Quick timer"
            textSize = 13f
            setTextColor(ink)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        })
        expandedPanel.addView(TextView(context).apply {
            text = "Start a countdown without leaving your home screen."
            textSize = 11f
            setTextColor(muted)
            setPadding(0, dp(3), 0, dp(10))
        })
        val timerChoices = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listOf(1, 5, 10, 25).forEach { minutes ->
            timerChoices.addView(actionChip("${minutes}m") { startTimer(minutes) },
                LayoutParams(0, dp(36), 1f).apply {
                    if (minutes != 25) marginEnd = dp(7)
                })
        }
        expandedPanel.addView(timerChoices, LayoutParams(LayoutParams.MATCH_PARENT, dp(36)))

        val stopRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            tag = "stop_row"
        }
        stopRow.addView(TextView(context).apply {
            text = "Timer is active"
            textSize = 11f
            setTextColor(muted)
        }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        stopRow.addView(actionChip("Stop timer") { stopTimer() },
            LayoutParams(LayoutParams.WRAP_CONTENT, dp(34)))
        expandedPanel.addView(stopRow, LayoutParams(LayoutParams.MATCH_PARENT, dp(42)).apply {
            topMargin = dp(8)
        })
        addView(expandedPanel)

        setOnClickListener {
            expanded = !expanded
            expandedPanel.visibility = if (expanded) View.VISIBLE else View.GONE
            contentDescription = if (expanded) "Collapse Nitro Live Hub" else "Expand Nitro Live Hub"
        }
        refreshState()
    }

    private fun startTimer(minutes: Int) {
        prefs.edit().putLong(KEY_EXPIRY, System.currentTimeMillis() + minutes * 60_000L).apply()
        expanded = true
        expandedPanel.visibility = View.VISIBLE
        refreshState()
        scheduleTicker()
    }

    private fun stopTimer() {
        prefs.edit().remove(KEY_EXPIRY).apply()
        refreshState()
        handler.removeCallbacks(ticker)
    }

    private fun refreshState() {
        val expiry = expiryTime()
        val remaining = expiry - System.currentTimeMillis()
        if (expiry > 0L && remaining <= 0L) {
            prefs.edit().remove(KEY_EXPIRY).apply()
        }
        val activeExpiry = expiryTime()
        val active = activeExpiry > System.currentTimeMillis()
        compactLabel.text = if (active) {
            "NITRO LIVE  ·  TIMER  ${formatRemaining(activeExpiry - System.currentTimeMillis())}"
        } else {
            "NITRO LIVE  ·  READY"
        }
        val stopRow = expandedPanel.findViewWithTag<LinearLayout>("stop_row")
        stopRow?.visibility = if (active) View.VISIBLE else View.GONE
        contentDescription = if (active) {
            "Nitro Live Hub, timer ${formatRemaining(activeExpiry - System.currentTimeMillis())}"
        } else {
            "Nitro Live Hub, ready"
        }
    }

    private fun scheduleTicker() {
        handler.removeCallbacks(ticker)
        if (attached && expiryTime() > System.currentTimeMillis()) {
            handler.postDelayed(ticker, 1_000L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        refreshState()
        scheduleTicker()
    }

    override fun onDetachedFromWindow() {
        attached = false
        handler.removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    private fun expiryTime() = prefs.getLong(KEY_EXPIRY, 0L)

    private fun formatRemaining(milliseconds: Long): String {
        val totalSeconds = ((milliseconds.coerceAtLeast(0L) + 999L) / 1_000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun actionChip(title: String, action: () -> Unit) = TextView(context).apply {
        text = title
        textSize = 11f
        gravity = Gravity.CENTER
        setTextColor(accent)
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(withAlpha(accent, 22))
            setStroke(dp(1), withAlpha(accent, 75))
        }
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    private fun panelBackground() = GradientDrawable().apply {
        cornerRadius = dp(18).toFloat()
        setColor(withAlpha(surface, 238))
        setStroke(dp(1), withAlpha(outline, 220))
    }

    private fun withAlpha(color: Int, alpha: Int) =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val KEY_EXPIRY = "timer_expiry_epoch_ms"
    }
}
