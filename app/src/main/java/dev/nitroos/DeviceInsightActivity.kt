package dev.nitroos

import android.app.Activity
import dev.nitroos.BuildConfig
import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.DecimalFormat

class DeviceInsightActivity : Activity() {
    private val page = Color.rgb(17, 19, 24)
    private val panel = Color.rgb(26, 29, 36)
    private val primary = Color.rgb(238, 240, 245)
    private val secondary = Color.rgb(164, 171, 184)
    private val accent = Color.rgb(169, 184, 208)
    private val border = Color.rgb(54, 59, 69)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(30))
            setBackgroundColor(page)
        }
        root.addView(button("←  Back to Nitro OS") { finish() }, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(label("Device Insight", 28, primary, true).apply { setPadding(0, dp(24), 0, dp(8)) })
        root.addView(label("Read-only hardware and Android capability summary. Nitro does not collect or upload this information.", 14, secondary, false))
        root.addView(label("SYSTEM", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        card(root, "Android version", "${Build.VERSION.RELEASE}  (API ${Build.VERSION.SDK_INT})")
        card(root, "Device manufacturer", Build.MANUFACTURER.ifBlank { "Not reported" })
        card(root, "Device model", Build.MODEL.ifBlank { "Not reported" })
        card(root, "CPU architecture", Build.SUPPORTED_ABIS.joinToString(" · ").ifBlank { "Not reported" })
        card(root, "App package", packageName)
        card(root, "Nitro build", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        root.addView(label("MEMORY", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val memory = ActivityManager.MemoryInfo()
        (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        card(root, "Total RAM", formatBytes(memory.totalMem))
        card(root, "Available RAM", formatBytes(memory.availMem))
        card(root, "Low-memory state", if (memory.lowMemory) "Android reports low memory" else "Android does not report low memory")
        root.addView(label("STORAGE", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val storage = runCatching { StatFs(filesDir.absolutePath) }.getOrNull()
        if (storage != null) {
            card(root, "App data volume total", formatBytes(storage.totalBytes))
            card(root, "App data volume available", formatBytes(storage.availableBytes))
        } else {
            card(root, "App data volume", "Not available")
        }
        root.addView(label("DISPLAY", 11, secondary, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        val metrics = resources.displayMetrics
        card(root, "Pixel dimensions", "${metrics.widthPixels} × ${metrics.heightPixels}")
        val densityLabel = DecimalFormat("0.0").format(metrics.density) + " dp scale"
        card(root, "Density", densityLabel)
        root.addView(label("LIMITATIONS", 11, accent, true).apply { setPadding(0, dp(24), 0, dp(12)) })
        root.addView(label("Android may hide or virtualize chipset, GPU, thermal, battery-health and other hardware details. This page reports public system values only; it does not benchmark performance or guarantee compatibility with the future Nitro guest runtime.", 12, secondary, false))
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private fun card(root: LinearLayout, title: String, value: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = rounded(panel, dp(10))
        }
        box.addView(label(title, 12, secondary, true))
        box.addView(label(value, 16, primary, false).apply { setPadding(0, dp(7), 0, 0) })
        root.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "Not reported"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        return "${DecimalFormat("0.0").format(value)} ${units[unit]}"
    }

    private fun button(textValue: String, action: () -> Unit) = android.widget.Button(this).apply {
        text = textValue
        textSize = 13f
        isAllCaps = false
        setTextColor(primary)
        background = rounded(Color.rgb(33, 37, 45), dp(8))
        setOnClickListener { action() }
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        letterSpacing = if (size <= 12) 0.06f else 0f
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
        setStroke(dp(1), border)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
