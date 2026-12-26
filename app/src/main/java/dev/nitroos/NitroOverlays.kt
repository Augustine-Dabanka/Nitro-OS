package dev.nitroos

import android.content.ClipData
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.DragEvent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.min

/** Colour accents derived from the reference glass aesthetic; always blended into translucent glass. */
object NitroTints {
    val phone = NitroUi.rgb(52, 199, 123)
    val messages = NitroUi.rgb(64, 156, 255)
    val browser = NitroUi.rgb(45, 196, 182)
    val camera = NitroUi.rgb(245, 166, 90)
    val wifi = NitroUi.rgb(59, 158, 255)
    val bluetooth = NitroUi.rgb(108, 140, 255)
    val flashlight = NitroUi.rgb(245, 176, 76)
    val dnd = NitroUi.rgb(139, 124, 246)
    val battery = NitroUi.rgb(78, 209, 148)
    val network = NitroUi.rgb(72, 190, 220)
    val clock = NitroUi.rgb(88, 118, 148)
    val weather = NitroUi.rgb(96, 160, 202)
    val controls = NitroUi.rgb(106, 146, 176)
    val weatherAmber = NitroUi.rgb(246, 169, 74)
    val weatherNight = NitroUi.rgb(78, 92, 168)
    val weatherCloud = NitroUi.rgb(124, 136, 154)
    val weatherRain = NitroUi.rgb(62, 126, 166)
    val weatherSnow = NitroUi.rgb(156, 198, 222)
    val weatherStorm = NitroUi.rgb(102, 88, 158)

    fun weather(condition: WeatherCondition, isDay: Boolean): Int = when (condition) {
        WeatherCondition.CLEAR -> if (isDay) weatherAmber else weatherNight
        WeatherCondition.PARTLY_CLOUDY -> if (isDay) NitroUi.rgb(110, 146, 194) else NitroUi.rgb(84, 104, 176)
        WeatherCondition.CLOUDY -> weatherCloud
        WeatherCondition.FOG -> NitroUi.rgb(154, 164, 174)
        WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> weatherRain
        WeatherCondition.SNOW -> weatherSnow
        WeatherCondition.THUNDER -> weatherStorm
        WeatherCondition.UNKNOWN -> NitroTints.weather
    }

    fun widget(kind: WidgetKind): Int = when (kind) {
        WidgetKind.CLOCK -> clock
        WidgetKind.WEATHER -> weather
        WidgetKind.CONTROLS -> controls
    }
}

private fun toast(activity: NitroBaseActivity, message: String) {
    Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
}

interface OverlayCallbacks {
    fun onClosed()
    fun onEditWidgets()
    fun onOpenSettings()
}

/** Expandable control panel with real host integrations and honest access states. */
class NitroControlsPanel(
    private val activity: NitroBaseActivity,
    private val dark: Boolean,
    private val p: NitroPalette,
    private val callback: OverlayCallbacks
) : FrameLayout(activity) {
    private lateinit var flashTile: LinearLayout
    private lateinit var flashGlyph: NitroIconView
    private lateinit var flashSub: TextView
    private lateinit var dndTile: LinearLayout
    private lateinit var dndGlyph: NitroIconView
    private lateinit var dndSub: TextView
    private lateinit var brightnessCard: LinearLayout
    private lateinit var brightnessSeek: SeekBar
    private lateinit var brightnessValue: TextView
    private lateinit var brightnessHint: TextView
    private var closing = false
    private val torchListener: () -> Unit = { refreshTorch() }

    init {
        isClickable = true
        clipChildren = false
        val dim = View(activity).apply {
            background = ColorDrawable(if (dark) NitroUi.argb(164, 3, 6, 14) else NitroUi.argb(96, 10, 14, 24))
            isClickable = true
            setOnClickListener { dismiss() }
        }
        addView(dim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(overlayScroll(buildSheet()), LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        alpha = 0f
        translationY = activity.dpF(24f)
    }

    fun open(parent: ViewGroup) {
        if (parent.parent != null) return
        parent.addView(this, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        animate().alpha(1f).translationY(0f).setDuration(340L).setInterpolator(NitroMotion.EASE_OUT).start()
    }

    fun dismiss() {
        if (closing) return
        closing = true
        animate().alpha(0f).translationY(activity.dpF(28f)).setDuration(190L)
            .setInterpolator(NitroMotion.EASE_IN_OUT).withEndAction {
            (parent as? ViewGroup)?.removeView(this)
            callback.onClosed()
        }.start()
    }

    fun refreshFromHost() {
        refreshAll()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        NitroHostControls.addTorchListener(torchListener)
        refreshAll()
    }

    override fun onDetachedFromWindow() {
        NitroHostControls.removeTorchListener(torchListener)
        super.onDetachedFromWindow()
    }

    private fun overlayScroll(sheet: View): ScrollView {
        val screenHeight = resources.displayMetrics.heightPixels
        val screenWidth = resources.displayMetrics.widthPixels
        val width = min(screenWidth - activity.dp(16), activity.dp(540))
        val holder = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            minimumHeight = screenHeight
            setPadding(0, activity.dp(64), 0, activity.dp(8))
        }
        holder.addView(sheet, LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT))
        return ScrollView(activity).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            addView(holder, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        }
    }

    private fun buildSheet(): LinearLayout {
        val sheet = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(activity, dark, null, 0f, 32, if (dark) 1.24f else 1.06f)
            setPadding(activity.dp(18), activity.dp(10), activity.dp(18), activity.dp(18))
            isClickable = true
        }
        val handle = View(activity).apply {
            background = NitroUi.solid(activity, NitroUi.withAlpha(p.ink, 86), 3)
        }
        sheet.addView(handle, LinearLayout.LayoutParams(activity.dp(42), activity.dp(5)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = activity.dp(10)
        })
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(NitroUi.text(activity, "Control panel", 22f, p.ink, medium = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(NitroUi.iconButton(activity, dark, p, NitroIcon.CLOSE, "Close control panel") { dismiss() })
        sheet.addView(header)
        sheet.addView(NitroUi.text(
            activity,
            "Real Android controls. Protected settings open the right system screen.",
            12f, p.soft
        ).apply { setPadding(0, activity.dp(4), 0, activity.dp(12)) })

        // Brightness
        brightnessCard = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(activity, dark, NitroTints.flashlight, 0.12f, 24, 0.95f)
            setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(8))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                if (!NitroHostControls.canWriteSettings(activity)) {
                    NitroHostControls.openWriteSettings(activity).onFailure { toast(activity, "Couldn't open system settings.") }
                    toast(activity, "Allow NITRO to modify system settings, then return.")
                }
            }
        }
        val brightnessTop = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        brightnessTop.addView(NitroIconView(activity).apply { icon = NitroIcon.BRIGHTNESS; tint = p.ink },
            LinearLayout.LayoutParams(activity.dp(22), activity.dp(22)).apply { rightMargin = activity.dp(10) })
        val brightnessTexts = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        brightnessHint = NitroUi.text(activity, "Brightness", 14.5f, p.ink, medium = true)
        brightnessTexts.addView(brightnessHint)
        brightnessTop.addView(brightnessTexts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        brightnessValue = NitroUi.text(activity, "", 13.5f, p.soft, medium = true)
        brightnessTop.addView(brightnessValue)
        brightnessCard.addView(brightnessTop)
        brightnessSeek = SeekBar(activity).apply {
            max = 255
            minimumHeight = activity.dp(40)
            splitTrack = false
            progressTintList = android.content.res.ColorStateList.valueOf(p.ink)
            thumbTintList = android.content.res.ColorStateList.valueOf(p.ink)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(NitroUi.withAlpha(p.ink, 55))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    if (!NitroHostControls.canWriteSettings(activity)) return
                    brightnessValue.text = "${progress * 100 / 255}%"
                    NitroHostControls.setBrightness(activity, progress).onFailure {
                        toast(activity, it.message ?: "Couldn't change brightness.")
                        refreshBrightness()
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        brightnessCard.addView(brightnessSeek, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, activity.dp(40)
        ))
        sheet.addView(brightnessCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = activity.dp(10) })

        // Tiles
        flashTile = buildTile("Flashlight", "Off", NitroTints.flashlight) { flashGlyph = it }
        flashSub = flashTile.getChildAt(2) as TextView
        flashTile.setOnClickListener {
            if (!NitroHostControls.torchAvailable) {
                toast(activity, "This device has no available flashlight.")
                return@setOnClickListener
            }
            NitroHostControls.setTorch(!NitroHostControls.torchOn).onFailure {
                toast(activity, it.message ?: "Couldn't switch the flashlight.")
                refreshTorch()
            }
        }
        dndTile = buildTile("Do Not Disturb", "Off", NitroTints.dnd) { dndGlyph = it }
        dndSub = dndTile.getChildAt(2) as TextView
        dndTile.setOnClickListener {
            if (!NitroHostControls.dndAccessGranted(activity)) {
                NitroHostControls.openDndAccessSettings(activity).onFailure { toast(activity, "Couldn't open notification access settings.") }
                toast(activity, "Allow NITRO notification access, then return here.")
                return@setOnClickListener
            }
            val enable = !NitroHostControls.dndActive(activity)
            NitroHostControls.setDnd(activity, enable).onFailure { toast(activity, it.message ?: "Couldn't change Do Not Disturb.") }
            refreshDnd()
        }

        val wifi = buildTile("Wi-Fi", if (Build.VERSION.SDK_INT >= 29) "Open Wi-Fi panel" else "Open Wi-Fi settings", NitroTints.wifi) {}
        wifi.setOnClickListener {
            NitroHostControls.openWifi(activity).onFailure { toast(activity, "Couldn't open Wi-Fi controls.") }
        }
        val bluetooth = buildTile("Bluetooth", if (Build.VERSION.SDK_INT >= 33) "Open Bluetooth panel" else "Open Bluetooth settings", NitroTints.bluetooth) {}
        bluetooth.setOnClickListener {
            NitroHostControls.openBluetooth(activity).onFailure { toast(activity, "Couldn't open Bluetooth controls.") }
        }
        val battery = buildTile("Battery", "Battery settings", NitroTints.battery) {}
        battery.setOnClickListener {
            NitroHostControls.openBatterySettings(activity).onFailure { toast(activity, "Couldn't open battery settings.") }
        }
        val network = buildTile("Network", "Network settings", NitroTints.network) {}
        network.setOnClickListener {
            NitroHostControls.openNetworkSettings(activity).onFailure { toast(activity, "Couldn't open network settings.") }
        }
        val edit = buildTile("Edit widgets", "Reorder & hide", NitroTints.controls) {}
        edit.setOnClickListener { dismiss(); callback.onEditWidgets() }
        val settings = buildTile("NITRO Settings", "Appearance & roles", NitroTints.clock) {}
        settings.setOnClickListener { dismiss(); callback.onOpenSettings() }

        sheet.addView(tileRow(wifi, bluetooth))
        sheet.addView(tileRow(flashTile, dndTile))
        sheet.addView(tileRow(battery, network))
        sheet.addView(tileRow(edit, settings))
        return sheet
    }

    private fun buildTile(
        titleText: String,
        subtitleText: String,
        tint: Int,
        captureGlyph: (NitroIconView) -> Unit
    ): LinearLayout {
        val tile = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(activity.dp(12), activity.dp(10), activity.dp(12), activity.dp(10))
            isClickable = true
            isFocusable = true
            contentDescription = "$titleText. $subtitleText"
        }
        val glyph = NitroIconView(activity).apply { icon = glyphFor(titleText); this.tint = p.ink }
        captureGlyph(glyph)
        tile.addView(glyph, LinearLayout.LayoutParams(activity.dp(24), activity.dp(24)))
        tile.addView(NitroUi.text(activity, titleText, 14f, p.ink, medium = true).apply {
            setPadding(0, activity.dp(7), 0, 0)
        })
        tile.addView(NitroUi.text(activity, subtitleText, 11.5f, p.soft).apply {
            setPadding(0, activity.dp(2), 0, 0)
            maxLines = 2
        })
        applyTileStyle(tile, glyph, tint, false)
        NitroMotion.press(tile, scale = 0.93f)
        return tile
    }

    private fun glyphFor(title: String): NitroIcon = when (title) {
        "Flashlight" -> NitroIcon.FLASHLIGHT
        "Do Not Disturb" -> NitroIcon.MOON
        "Wi-Fi" -> NitroIcon.WIFI
        "Bluetooth" -> NitroIcon.BLUETOOTH
        "Battery" -> NitroIcon.BATTERY
        "Network" -> NitroIcon.HOTSPOT
        "Edit widgets" -> NitroIcon.EDIT
        else -> NitroIcon.SETTINGS
    }

    private fun applyTileStyle(tile: LinearLayout, glyph: NitroIconView, tint: Int, active: Boolean) {
        val background = if (active) {
            NitroUi.glass(activity, dark, tint, 0.72f, 24, 1.2f, stroke = NitroUi.withAlpha(Color.WHITE, 150))
        } else {
            NitroUi.glass(activity, dark, tint, 0.10f, 24, 0.94f)
        }
        tile.background = NitroUi.rippleWrap(background, NitroUi.withAlpha(if (dark) Color.WHITE else Color.BLACK, 44))
        glyph.tint = if (active) Color.WHITE else p.ink
    }

    private fun tileRow(left: View, right: View): LinearLayout {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        row.addView(left, LinearLayout.LayoutParams(0, activity.dp(98), 1f).apply {
            rightMargin = activity.dp(5)
            bottomMargin = activity.dp(10)
        })
        row.addView(right, LinearLayout.LayoutParams(0, activity.dp(98), 1f).apply {
            leftMargin = activity.dp(5)
            bottomMargin = activity.dp(10)
        })
        return row
    }

    private fun refreshAll() {
        refreshTorch()
        refreshDnd()
        refreshBrightness()
    }

    private fun refreshTorch() {
        if (!::flashTile.isInitialized) return
        val supported = NitroHostControls.torchAvailable
        val on = supported && NitroHostControls.torchOn
        flashSub.text = when {
            !supported -> "Unavailable on this device"
            on -> "On"
            else -> "Off"
        }
        flashTile.contentDescription = "Flashlight. ${flashSub.text}"
        flashTile.alpha = if (supported) 1f else 0.62f
        applyTileStyle(flashTile, flashGlyph, NitroTints.flashlight, on)
    }

    private fun refreshDnd() {
        if (!::dndTile.isInitialized) return
        val granted = NitroHostControls.dndAccessGranted(activity)
        val active = granted && NitroHostControls.dndActive(activity)
        dndSub.text = when {
            !granted -> "Needs access — tap to allow"
            active -> "On"
            else -> "Off"
        }
        dndTile.contentDescription = "Do Not Disturb. ${dndSub.text}"
        applyTileStyle(dndTile, dndGlyph, NitroTints.dnd, active)
    }

    private fun refreshBrightness() {
        if (!::brightnessSeek.isInitialized) return
        val canWrite = NitroHostControls.canWriteSettings(activity)
        val value = NitroHostControls.brightness(activity)
        brightnessSeek.isEnabled = canWrite
        brightnessSeek.alpha = if (canWrite) 1f else 0.45f
        brightnessSeek.progress = value
        brightnessValue.text = if (canWrite) "${value * 100 / 255}%" else "Locked"
        brightnessHint.text = if (canWrite) "Brightness" else "Needs system settings access — tap to allow"
        brightnessCard.background = NitroUi.glass(activity, dark, NitroTints.flashlight, 0.12f, 24, 0.95f)
        brightnessCard.contentDescription = if (canWrite) "Brightness ${value * 100 / 255} percent"
        else "Brightness. Needs system settings access. Tap to open settings."
    }
}

/** Widget editor with drag-to-reorder, accessible move buttons and visibility switches. */
class NitroWidgetEditor(
    private val activity: NitroBaseActivity,
    private val dark: Boolean,
    private val p: NitroPalette,
    private val callback: OverlayCallbacks
) : FrameLayout(activity) {
    private var order: List<WidgetKind> = NitroHomeStore.widgetOrder(activity)
    private var disabled: Set<WidgetKind> = NitroHomeStore.disabledWidgets(activity)
    private lateinit var rowsContainer: LinearLayout
    private var closing = false

    init {
        isClickable = true
        val dim = View(activity).apply {
            background = ColorDrawable(if (dark) NitroUi.argb(164, 3, 6, 14) else NitroUi.argb(96, 10, 14, 24))
            isClickable = true
            setOnClickListener { dismiss() }
        }
        addView(dim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(overlayScroll(buildSheet()), LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        alpha = 0f
        translationY = activity.dpF(24f)
    }

    fun open(parent: ViewGroup) {
        if (parent.parent != null) return
        parent.addView(this, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        animate().alpha(1f).translationY(0f).setDuration(340L).setInterpolator(NitroMotion.EASE_OUT).start()
    }

    fun dismiss() {
        if (closing) return
        closing = true
        animate().alpha(0f).translationY(activity.dpF(28f)).setDuration(190L)
            .setInterpolator(NitroMotion.EASE_IN_OUT).withEndAction {
            (parent as? ViewGroup)?.removeView(this)
            callback.onClosed()
        }.start()
    }

    private fun overlayScroll(sheet: View): ScrollView {
        val screenHeight = resources.displayMetrics.heightPixels
        val screenWidth = resources.displayMetrics.widthPixels
        val width = min(screenWidth - activity.dp(16), activity.dp(540))
        val holder = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            minimumHeight = screenHeight
            setPadding(0, activity.dp(64), 0, activity.dp(8))
        }
        holder.addView(sheet, LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT))
        return ScrollView(activity).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            addView(holder, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        }
    }

    private fun buildSheet(): LinearLayout {
        val sheet = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(activity, dark, null, 0f, 32, if (dark) 1.24f else 1.06f)
            setPadding(activity.dp(18), activity.dp(10), activity.dp(18), activity.dp(18))
            isClickable = true
        }
        val handle = View(activity).apply {
            background = NitroUi.solid(activity, NitroUi.withAlpha(p.ink, 86), 3)
        }
        sheet.addView(handle, LinearLayout.LayoutParams(activity.dp(42), activity.dp(5)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = activity.dp(10)
        })
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(NitroUi.text(activity, "Edit widgets", 22f, p.ink, medium = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(NitroUi.iconButton(activity, dark, p, NitroIcon.CLOSE, "Close widget editor") { dismiss() })
        sheet.addView(header)
        sheet.addView(NitroUi.text(
            activity,
            "Drag the handle to reorder. Use Show to hide a widget, or the buttons to move one step.",
            12f, p.soft
        ).apply { setPadding(0, activity.dp(4), 0, activity.dp(12)) })
        rowsContainer = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        sheet.addView(rowsContainer)
        val done = NitroUi.pillButton(activity, dark, p, "Done", primary = true) { dismiss() }
        sheet.addView(done, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, activity.dp(50)).apply {
            topMargin = activity.dp(8)
        })
        rebuildRows()
        return sheet
    }

    private fun rebuildRows() {
        rowsContainer.removeAllViews()
        order.forEachIndexed { index, kind ->
            val row = buildRow(kind, index)
            row.alpha = 0f
            rowsContainer.addView(row)
        }
        rowsContainer.post {
            (0 until rowsContainer.childCount).forEach { index ->
                NitroMotion.enter(rowsContainer.getChildAt(index), delay = index * 36L, fromY = 10f, fromScale = 1f, duration = 360L)
            }
        }
    }

    private fun rowBackground(highlighted: Boolean): GradientDrawable =
        if (highlighted) {
            NitroUi.glass(activity, dark, NitroTints.controls, 0.38f, 24, 1.05f, stroke = NitroUi.withAlpha(p.ink, 120))
        } else {
            NitroUi.glass(activity, dark, null, 0f, 24, 0.82f)
        }

    private fun buildRow(kind: WidgetKind, index: Int): LinearLayout {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = rowBackground(false)
            setPadding(activity.dp(8), activity.dp(8), activity.dp(10), activity.dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = activity.dp(10) }
        }
        val top = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isBaselineAligned = false
        }
        val handle = FrameLayout(activity).apply {
            layoutParams = LinearLayout.LayoutParams(activity.dp(44), activity.dp(52))
            contentDescription = "Drag to reorder ${kind.title}"
            isClickable = true
            isLongClickable = true
            background = NitroUi.rippleWrap(
                NitroUi.solid(activity, Color.TRANSPARENT, 18),
                NitroUi.withAlpha(p.ink, 32)
            )
            addView(NitroIconView(activity).apply { icon = NitroIcon.DRAG; tint = p.faint },
                FrameLayout.LayoutParams(activity.dp(24), activity.dp(24), Gravity.CENTER))
            setOnLongClickListener { startWidgetDrag(this, kind); true }
        }
        top.addView(handle)
        val tint = NitroTints.widget(kind)
        val iconBox = FrameLayout(activity).apply {
            background = NitroUi.solid(activity, NitroUi.withAlpha(tint, 130), 14, NitroUi.withAlpha(Color.WHITE, 70))
            layoutParams = LinearLayout.LayoutParams(activity.dp(38), activity.dp(38)).apply {
                leftMargin = activity.dp(4)
                rightMargin = activity.dp(10)
            }
            addView(NitroIconView(activity).apply { icon = widgetIcon(kind); this.tint = Color.WHITE },
                FrameLayout.LayoutParams(activity.dp(22), activity.dp(22), Gravity.CENTER))
        }
        top.addView(iconBox)
        val texts = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(NitroUi.text(activity, kind.title, 15f, p.ink, medium = true))
        texts.addView(NitroUi.text(activity, kind.description, 12f, p.soft).apply {
            setPadding(0, activity.dp(2), 0, 0)
        })
        top.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = activity.dp(6)
        })
        val showSwitch = Switch(activity).apply {
            isChecked = kind !in disabled
            contentDescription = "Show ${kind.title}"
            thumbTintList = android.content.res.ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(p.onAccent, p.soft)
            )
            trackTintList = android.content.res.ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(NitroUi.withAlpha(p.ink, 210), NitroUi.withAlpha(p.ink, 70))
            )
            setOnCheckedChangeListener { _, checked -> changeVisibility(kind, checked) }
        }
        val switchWrap = FrameLayout(activity).apply {
            minimumWidth = activity.dp(48)
            minimumHeight = activity.dp(52)
            addView(showSwitch, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER
            ))
        }
        top.addView(switchWrap, LinearLayout.LayoutParams(activity.dp(58), activity.dp(52)))
        row.addView(top)

        val movement = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(activity.dp(46), activity.dp(4), 0, 0)
        }
        movement.addView(moveButton("Move up", NitroIcon.CHEVRON_UP, index > 0) { applyMove(index, index - 1) })
        movement.addView(moveButton("Move down", NitroIcon.CHEVRON_DOWN, index < order.size - 1) { applyMove(index, index + 1) })
        row.addView(movement)

        row.setOnDragListener { _, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> true
                DragEvent.ACTION_DRAG_ENTERED -> { row.background = rowBackground(true); true }
                DragEvent.ACTION_DRAG_EXITED -> { row.background = rowBackground(false); true }
                DragEvent.ACTION_DRAG_ENDED -> { row.background = rowBackground(false); true }
                DragEvent.ACTION_DROP -> {
                    val dragged = event.localState as? WidgetKind
                    row.background = rowBackground(false)
                    if (dragged != null && dragged != kind) {
                        val from = order.indexOf(dragged)
                        val to = order.indexOf(kind)
                        if (from >= 0 && to >= 0) post { applyMove(from, to) }
                    }
                    true
                }
                else -> true
            }
        }
        return row
    }

    private fun moveButton(label: String, icon: NitroIcon, enabled: Boolean, onClick: () -> Unit): LinearLayout {
        val button = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            minimumHeight = activity.dp(48)
            setPadding(activity.dp(10), 0, activity.dp(12), 0)
            alpha = if (enabled) 1f else 0.38f
            isEnabled = enabled
            isClickable = enabled
            isFocusable = enabled
            contentDescription = label
            background = NitroUi.rippleWrap(
                NitroUi.glass(activity, dark, null, 0f, 20, 0.78f),
                NitroUi.withAlpha(p.ink, 32)
            )
            if (enabled) {
                setOnClickListener { onClick() }
                NitroMotion.press(this, scale = 0.92f)
            }
        }
        button.addView(NitroIconView(activity).apply { this.icon = icon; tint = p.ink },
            LinearLayout.LayoutParams(activity.dp(16), activity.dp(16)).apply { rightMargin = activity.dp(4) })
        button.addView(NitroUi.text(activity, label, 12.5f, p.ink, medium = true))
        button.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, activity.dp(48)
        ).apply { rightMargin = activity.dp(8) }
        return button
    }

    private fun startWidgetDrag(handle: View, kind: WidgetKind) {
        val shadow = View.DragShadowBuilder(handle)
        if (Build.VERSION.SDK_INT >= 24) {
            handle.startDragAndDrop(ClipData.newPlainText("nitro-widget", kind.id), shadow, kind, 0)
        } else {
            @Suppress("DEPRECATION")
            handle.startDrag(ClipData.newPlainText("nitro-widget", kind.id), shadow, kind, 0)
        }
    }

    private fun applyMove(from: Int, to: Int) {
        if (from == to || from !in order.indices || to !in order.indices) return
        val updated = WidgetLayout.move(order, from, to)
        if (updated == order) return
        if (!NitroHomeStore.setWidgetOrder(activity, updated)) {
            toast(activity, "Couldn't save the widget order.")
            rebuildRows()
            return
        }
        order = updated
        rebuildRows()
    }

    private fun changeVisibility(kind: WidgetKind, visible: Boolean) {
        if (!visible) {
            val currentlyVisible = WidgetLayout.visible(order, disabled)
            if (kind !in disabled && currentlyVisible.size <= 1) {
                toast(activity, "Keep at least one widget visible.")
                rebuildRows()
                return
            }
        }
        val updated = WidgetLayout.setVisible(disabled, kind, visible)
        if (!NitroHomeStore.setDisabledWidgets(activity, updated)) {
            toast(activity, "Couldn't save widget visibility.")
            rebuildRows()
            return
        }
        disabled = updated
        rebuildRows()
    }

    private fun widgetIcon(kind: WidgetKind): NitroIcon = when (kind) {
        WidgetKind.CLOCK -> NitroIcon.SUN
        WidgetKind.WEATHER -> NitroIcon.PARTLY_CLOUDY
        WidgetKind.CONTROLS -> NitroIcon.SETTINGS
    }
}
