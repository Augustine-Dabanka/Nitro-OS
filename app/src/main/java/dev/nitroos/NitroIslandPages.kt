package dev.nitroos

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.SystemClock
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Process-wide stopwatch so a running timer survives moving between NITRO screens. */
object NitroStopwatch {
    var running: Boolean = false
        private set
    private var startedAt: Long = 0L
    private var accumulatedMs: Long = 0L

    fun accumulated(): Long =
        (accumulatedMs + if (running) SystemClock.elapsedRealtime() - startedAt else 0L).coerceAtLeast(0L)

    fun start() {
        if (!running) {
            startedAt = SystemClock.elapsedRealtime()
            running = true
        }
    }

    fun pause() {
        if (running) {
            accumulatedMs += SystemClock.elapsedRealtime() - startedAt
            running = false
        }
    }

    fun reset() {
        running = false
        accumulatedMs = 0L
        startedAt = 0L
    }

    fun format(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val minutes = safe / 60000L
        val seconds = (safe % 60000L) / 1000L
        val tenths = (safe % 1000L) / 100L
        return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    }

    fun short(): String {
        val safe = accumulated() / 1000L
        val minutes = safe / 60L
        val seconds = safe % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/** Small dependency-free progress capsule used on the island. */
class NitroMeter(context: Context) : View(context) {
    var fraction: Float = 0f
        set(value) { field = value.coerceIn(0f, 1f); invalidate() }
    var fillColor: Int = Color.WHITE
        set(value) { field = value; invalidate() }
    var secondColor: Int = Color.WHITE
        set(value) { field = value; invalidate() }
    var trackColor: Int = NitroUi.argb(38, 255, 255, 255)
        set(value) { field = value; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = h / 2f
        paint.color = trackColor
        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, r, r, paint)
        val fw = w * fraction
        if (fw > 0.5f) {
            paint.color = fillColor
            rect.set(0f, 0f, fw.coerceAtLeast(h), h)
            canvas.drawRoundRect(rect, r, r, paint)
            if (fw > h) {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondColor
                    alpha = 150
                }
                canvas.save()
                canvas.clipRect(w - h * 2.2f, 0f, fw, h)
                canvas.drawRoundRect(RectF(0f, 0f, fw, h), r, r, glow)
                canvas.restore()
            }
        }
    }
}

internal class IslandPageRefs {
    var clock: TextView? = null
    var seconds: TextView? = null
    var nowMeter: NitroMeter? = null
    var powerPercent: TextView? = null
    var powerStatus: TextView? = null
    var powerMeter: NitroMeter? = null
    var powerDetail: TextView? = null
    var timerText: TextView? = null
    var timerButton: TextView? = null
    var weatherTemp: TextView? = null
    var weatherDetail: TextView? = null
    var weatherFooter: TextView? = null
}

private fun NitroIslandView.white(alpha: Int = 255): Int = NitroUi.argb(alpha, 255, 255, 255)

private fun NitroIslandView.islandText(
    value: String,
    sizeSp: Float,
    color: Int,
    medium: Boolean = false,
    light: Boolean = false,
    gravity: Int = Gravity.START
): TextView = NitroUi.text(context, value, sizeSp, color, medium = medium, light = light, gravity = gravity).apply {
    includeFontPadding = false
}

internal fun NitroIslandView.islandButton(
    label: String,
    primary: Boolean = false,
    tint: Int? = null,
    onClick: () -> Unit
): TextView {
    val base = tint ?: palette.accent
    val bg: GradientDrawable = if (primary) {
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(NitroUi.blend(base, Color.WHITE, 0.12f), NitroUi.blend(palette.accentSecond, Color.BLACK, 0.06f))
        ).apply {
            cornerRadius = dpF(21f)
            setStroke(dp(1), white(72))
        }
    } else {
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(white(24))
            cornerRadius = dpF(21f)
            setStroke(dp(1), white(58))
        }
    }
    return TextView(context).apply {
        text = label
        textSize = 13f
        gravity = Gravity.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        setTextColor(if (primary) palette.onAccent else Color.WHITE)
        includeFontPadding = false
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        background = NitroUi.rippleWrap(bg, white(64))
        isClickable = true
        isFocusable = true
        setPadding(dp(12), 0, dp(12), 0)
        setOnClickListener {
            NitroMotion.haptic(it)
            onClick()
        }
        NitroMotion.press(this, scale = 0.94f, haptic = false)
    }
}

internal fun NitroIslandView.collapseThen(action: () -> Unit) {
    setExpanded(false, silent = true)
    postDelayed(action, 150L)
}

internal fun NitroIslandView.refreshBattery(force: Boolean = false) {
    val now = SystemClock.elapsedRealtime()
    if (!force && batteryPct >= 0 && now - batteryReadAt < 6000L) return
    val battery = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    if (battery == null) {
        batteryPct = -1
        batteryCharging = false
        batteryStatusText = "Battery status unavailable"
        batteryDetail = ""
        batteryReadAt = now
        return
    }
    val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    batteryPct = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt().coerceIn(0, 100) else -1
    val status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
    val voltage = battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
    val full = status == BatteryManager.BATTERY_STATUS_FULL
    batteryCharging = full || status == BatteryManager.BATTERY_STATUS_CHARGING || plugged != 0
    val plugLabel = when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "wireless"
        else -> ""
    }
    batteryStatusText = when {
        full -> "Battery full"
        batteryCharging && plugLabel.isNotEmpty() -> "Charging on $plugLabel"
        batteryCharging -> "Charging"
        else -> "On battery"
    }
    val parts = mutableListOf<String>()
    if (temp > 0f && temp < 90f) parts.add(String.format(Locale.US, "%.1f C", temp))
    if (voltage > 0) parts.add(String.format(Locale.US, "%.2f V", voltage / 1000f))
    batteryDetail = if (parts.isEmpty()) "Live battery readings from Android" else parts.joinToString("  /  ")
    batteryReadAt = now
}

internal fun NitroIslandView.buildIslandPage(page: IslandPage) {
    pageRefs = IslandPageRefs()
    pageHost.removeAllViews()
    when (page) {
        IslandPage.NOW -> buildNowPage()
        IslandPage.WEATHER -> buildWeatherPage()
        IslandPage.POWER -> buildPowerPage()
        IslandPage.TIMER -> buildTimerPage()
        IslandPage.PORTAL -> buildPortalPage()
    }
    tickOpenPage()
}

private fun NitroIslandView.buildNowPage() {
    val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    val clockRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isBaselineAligned = false
    }
    val clock = islandText("00:00", 50f, Color.WHITE, light = true).apply { letterSpacing = -0.03f }
    val seconds = islandText("00", 18f, NitroAccents.onDark(palette.accent), medium = true)
    clockRow.addView(clock)
    clockRow.addView(seconds, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        leftMargin = dp(6)
        bottomMargin = dp(7)
        gravity = Gravity.BOTTOM
    })
    root.addView(clockRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    val date = islandText(
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()),
        13f, white(196), medium = true
    )
    root.addView(date, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(1)
    })

    val meter = NitroMeter(context).apply {
        fillColor = palette.accent
        secondColor = palette.accentSecond
        trackColor = white(34)
    }
    root.addView(meter, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply {
        topMargin = dp(13)
    })
    root.addView(islandText("Share of today elapsed", 10.5f, white(140)), LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(5) })
    root.addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))

    val buttons = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        isBaselineAligned = false
    }
    val controls = islandButton("Control panel", primary = true) { collapseThen { callbacks.onOpenControls() } }
    val settings = islandButton("Settings") { collapseThen { callbacks.onOpenSettings() } }
    buttons.addView(controls, LinearLayout.LayoutParams(0, dp(40), 1f).apply { rightMargin = dp(5) })
    buttons.addView(settings, LinearLayout.LayoutParams(0, dp(40), 1f).apply { leftMargin = dp(5) })
    root.addView(buttons, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)))
    pageHost.addView(root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    pageRefs?.clock = clock
    pageRefs?.seconds = seconds
    pageRefs?.nowMeter = meter
}

private fun NitroIslandView.buildWeatherPage() {
    val snapshot = callbacks.weather()
    val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    if (snapshot == null) {
        root.addView(islandText("Live weather in the island", 18f, Color.WHITE, medium = true))
        root.addView(islandText(
            "Choose a city once and NITRO streams Open-Meteo conditions here. No location permission is ever requested.",
            11.5f, white(168)
        ).apply {
            setLineSpacing(dpF(2f), 1f)
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        })
        root.addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
        val choose = islandButton("Choose city", primary = true) { collapseThen { callbacks.onChooseCity() } }
        root.addView(choose, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)))
    } else {
        val condition = WeatherCodes.condition(snapshot.weatherCode)
        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val left = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val city = islandText(snapshot.cityName, 14.5f, white(205), medium = true).apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        }
        val temp = islandText(WeatherCodes.temperature(snapshot.temperatureC), 42f, Color.WHITE, light = true)
        val cond = islandText(condition.label, 12.5f, NitroAccents.onDark(palette.accent), medium = true)
        left.addView(city)
        left.addView(temp)
        left.addView(cond)
        top.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(NitroIconView(context).apply {
            icon = islandWeatherIcon(condition)
            tint = NitroAccents.onDark(NitroTints.weather)
        }, LinearLayout.LayoutParams(dp(54), dp(54)).apply { rightMargin = dp(4) })
        root.addView(top, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val detail = islandText(
            "H ${WeatherCodes.temperature(snapshot.highC)}   L ${WeatherCodes.temperature(snapshot.lowC)}   Feels ${WeatherCodes.temperature(snapshot.feelsLikeC)}",
            12f, white(205), medium = true
        )
        root.addView(detail, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
        })
        val footer = islandText(
            "Wind ${WeatherCodes.wind(snapshot.windKmh)}  ·  Humidity ${snapshot.humidity}%  ·  Updated ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAt))}",
            10.5f, white(136)
        ).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        root.addView(footer, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(5)
        })
        root.addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
        val change = islandButton("Change city", primary = true) { collapseThen { callbacks.onChooseCity() } }
        root.addView(change, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38)))
        pageRefs?.weatherTemp = temp
        pageRefs?.weatherDetail = detail
        pageRefs?.weatherFooter = footer
    }
    pageHost.addView(root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
}

private fun NitroIslandView.buildPowerPage() {
    refreshBattery(force = true)
    val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    val top = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val percent = islandText(if (batteryPct >= 0) "$batteryPct%" else "--", 44f, Color.WHITE, light = true)
    top.addView(percent, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    val glyph = NitroIconView(context).apply {
        icon = NitroIcon.BATTERY
        tint = NitroAccents.onDark(if (batteryCharging) NitroTints.battery else palette.accent)
    }
    top.addView(glyph, LinearLayout.LayoutParams(dp(34), dp(34)))
    root.addView(top, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    val status = islandText(batteryStatusText, 13.5f, white(205), medium = true)
    root.addView(status, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(1)
    })
    val meter = NitroMeter(context).apply {
        fraction = (batteryPct.coerceAtLeast(0)) / 100f
        fillColor = if (batteryPct in 0..20) palette.accentSecond else if (batteryCharging) NitroTints.battery else palette.accent
        secondColor = palette.accentSecond
        trackColor = white(34)
    }
    root.addView(meter, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(9)).apply {
        topMargin = dp(11)
    })
    val detail = islandText(batteryDetail, 11f, white(140))
    root.addView(detail, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(6)
    })
    root.addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
    val buttons = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        isBaselineAligned = false
    }
    val batterySettings = islandButton("Battery settings", primary = true) { collapseThen { callbacks.onOpenBatterySettings() } }
    val controls = islandButton("Controls") { collapseThen { callbacks.onOpenControls() } }
    buttons.addView(batterySettings, LinearLayout.LayoutParams(0, dp(40), 1f).apply { rightMargin = dp(5) })
    buttons.addView(controls, LinearLayout.LayoutParams(0, dp(40), 1f).apply { leftMargin = dp(5) })
    root.addView(buttons, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)))
    pageHost.addView(root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    pageRefs?.powerPercent = percent
    pageRefs?.powerStatus = status
    pageRefs?.powerMeter = meter
    pageRefs?.powerDetail = detail
}

private fun NitroIslandView.buildTimerPage() {
    val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    root.addView(islandText("Stopwatch", 15f, white(205), medium = true))
    val timer = islandText(NitroStopwatch.format(NitroStopwatch.accumulated()), 42f, Color.WHITE, light = true).apply {
        letterSpacing = 0.01f
    }
    root.addView(timer, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(6)
    })
    root.addView(islandText("Real elapsed time. It keeps counting while NITRO stays in memory.", 11f, white(140), ).apply {
        setLineSpacing(dpF(1.5f), 1f)
    }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(4)
    })
    root.addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
    val buttons = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        isBaselineAligned = false
    }
    val start = islandButton(if (NitroStopwatch.running) "Pause" else "Start", primary = true) {
        if (NitroStopwatch.running) NitroStopwatch.pause() else NitroStopwatch.start()
        pageRefs?.let { updateTimerPage(it) }
    }
    val reset = islandButton("Reset") {
        NitroStopwatch.reset()
        pageRefs?.let { updateTimerPage(it) }
    }
    buttons.addView(start, LinearLayout.LayoutParams(0, dp(40), 1f).apply { rightMargin = dp(5) })
    buttons.addView(reset, LinearLayout.LayoutParams(0, dp(40), 1f).apply { leftMargin = dp(5) })
    root.addView(buttons, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)))
    pageHost.addView(root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    pageRefs?.timerText = timer
    pageRefs?.timerButton = start
}

private fun NitroIslandView.buildPortalPage() {
    val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    root.addView(islandText("Magic Portal", 19f, Color.WHITE, medium = true))
    root.addView(islandText("Glide anywhere in NITRO from one capsule.", 11.5f, white(160)).apply {
        setPadding(0, dp(3), 0, 0)
    })
    val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isBaselineAligned = false
    }
    data class PortalAction(val label: String, val icon: NitroIcon, val tint: Int, val action: () -> Unit)
    val actions = listOf(
        PortalAction("Library", NitroIcon.APPS, palette.accent) { callbacks.onOpenLibrary() },
        PortalAction("Controls", NitroIcon.BRIGHTNESS, palette.accentSecond) { callbacks.onOpenControls() },
        PortalAction("Widgets", NitroIcon.EDIT, NitroUi.rgb(255, 178, 104)) { callbacks.onOpenWidgetEditor() },
        PortalAction("Phone", NitroIcon.PHONE, NitroTints.phone) { callbacks.onOpenDialer() },
        PortalAction("Settings", NitroIcon.SETTINGS, NitroTints.wifi) { callbacks.onOpenSettings() }
    )
    actions.forEachIndexed { index, item ->
        val tile = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            isClickable = true
            isFocusable = true
            contentDescription = "Open ${item.label} from Magic Portal"
            background = NitroUi.rippleWrap(NitroUi.solid(context, Color.TRANSPARENT, 18), white(54))
            setPadding(dp(2), dp(6), dp(2), dp(4))
            setOnClickListener {
                NitroMotion.haptic(it)
                NitroMotion.pulse(it)
                it.postDelayed({ collapseThen(item.action) }, 70L)
            }
        }
        NitroMotion.press(tile, scale = 0.92f, haptic = false)
        val circle = FrameLayout(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(NitroUi.withAlpha(item.tint, 190), NitroUi.withAlpha(NitroUi.blend(item.tint, Color.BLACK, 0.35f), 190))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), white(100))
            }
        }
        circle.addView(NitroIconView(context).apply {
            icon = item.icon
            tint = Color.WHITE
        }, FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER))
        tile.addView(circle, LinearLayout.LayoutParams(dp(40), dp(40)))
        tile.addView(islandText(item.label, 9.5f, white(220), medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(5), 0, 0)
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        row.addView(tile, LinearLayout.LayoutParams(0, dp(76), 1f).apply {
            if (actions.lastIndex > 0) {
                leftMargin = if (index == 0) 0 else dp(3)
                rightMargin = if (index == actions.lastIndex) 0 else dp(3)
            }
        })
    }
    root.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(78)).apply {
        topMargin = dp(10)
    })
    root.addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
    root.addView(islandText("Honor-style portal · every tile opens a real NITRO surface", 10f, white(112), gravity = Gravity.CENTER).apply {
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    pageHost.addView(root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
}

internal fun NitroIslandView.tickOpenPage() {
    val refs = pageRefs ?: return
    when (activePage) {
        IslandPage.NOW -> updateNowPage(refs)
        IslandPage.POWER -> {
            refreshBattery()
            updatePowerPage(refs)
        }
        IslandPage.TIMER -> updateTimerPage(refs)
        IslandPage.WEATHER -> updateWeatherPage(refs)
        IslandPage.PORTAL -> {}
    }
}

private fun NitroIslandView.updateNowPage(refs: IslandPageRefs) {
    val now = Date()
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
    if (refs.clock?.text?.toString() != time) refs.clock?.text = time
    val calendar = Calendar.getInstance().apply { setTime(now) }
    val seconds = String.format(Locale.US, "%02d", calendar.get(Calendar.SECOND))
    if (refs.seconds?.text?.toString() != seconds) refs.seconds?.text = seconds
    val dayFraction = (calendar.get(Calendar.HOUR_OF_DAY) * 3600f + calendar.get(Calendar.MINUTE) * 60f +
        calendar.get(Calendar.SECOND) + calendar.get(Calendar.MILLISECOND) / 1000f) / 86400f
    refs.nowMeter?.fraction = dayFraction
}

private fun NitroIslandView.updatePowerPage(refs: IslandPageRefs) {
    val percent = if (batteryPct >= 0) "$batteryPct%" else "--"
    if (refs.powerPercent?.text?.toString() != percent) refs.powerPercent?.text = percent
    if (refs.powerStatus?.text?.toString() != batteryStatusText) refs.powerStatus?.text = batteryStatusText
    refs.powerMeter?.fraction = batteryPct.coerceAtLeast(0) / 100f
    refs.powerMeter?.fillColor = if (batteryPct in 0..20) palette.accentSecond else if (batteryCharging) NitroTints.battery else palette.accent
    if (refs.powerDetail?.text?.toString() != batteryDetail) refs.powerDetail?.text = batteryDetail
}

private fun NitroIslandView.updateTimerPage(refs: IslandPageRefs) {
    val formatted = NitroStopwatch.format(NitroStopwatch.accumulated())
    if (refs.timerText?.text?.toString() != formatted) refs.timerText?.text = formatted
    val label = if (NitroStopwatch.running) "Pause" else "Start"
    if (refs.timerButton?.text?.toString() != label) {
        refs.timerButton?.text = label
        NitroMotion.refreshFlash(refs.timerButton ?: return)
    }
}

private fun NitroIslandView.updateWeatherPage(refs: IslandPageRefs) {
    val snapshot = callbacks.weather() ?: return
    val temp = WeatherCodes.temperature(snapshot.temperatureC)
    if (refs.weatherTemp?.text?.toString() != temp) {
        refs.weatherTemp?.text = temp
        refs.weatherTemp?.let { NitroMotion.refreshFlash(it) }
    }
}

private fun islandWeatherIcon(condition: WeatherCondition): NitroIcon = when (condition) {
    WeatherCondition.CLEAR -> NitroIcon.SUN
    WeatherCondition.PARTLY_CLOUDY -> NitroIcon.PARTLY_CLOUDY
    WeatherCondition.CLOUDY -> NitroIcon.CLOUD
    WeatherCondition.FOG -> NitroIcon.FOG
    WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> NitroIcon.RAIN
    WeatherCondition.SNOW -> NitroIcon.SNOW
    WeatherCondition.THUNDER -> NitroIcon.THUNDER
    WeatherCondition.UNKNOWN -> NitroIcon.UNKNOWN
}
