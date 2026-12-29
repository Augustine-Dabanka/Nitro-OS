package dev.nitroos

import android.content.ClipData
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.provider.AlarmClock
import android.text.TextUtils
import android.text.format.DateFormat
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val volume = NitroUi.rgb(124, 164, 236)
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

/**
 * Control centre on glass: live clock header, large Wi-Fi / Bluetooth cards, eight round
 * quick toggles and real brightness + media-volume sliders. Every toggle either calls a real
 * Android API or opens the system surface that owns the protected setting; nothing is faked.
 */
class NitroControlsPanel(
    private val activity: NitroBaseActivity,
    private val dark: Boolean,
    private val p: NitroPalette,
    private val callback: OverlayCallbacks
) : FrameLayout(activity) {
    private class OrbToggle(
        val root: LinearLayout,
        val orb: FrameLayout,
        val glyph: NitroIconView,
        val tint: Int
    )

    private var flashToggle: OrbToggle? = null
    private var dndToggle: OrbToggle? = null
    private lateinit var brightnessCard: LinearLayout
    private lateinit var brightnessSeek: SeekBar
    private lateinit var brightnessValue: TextView
    private lateinit var brightnessHint: TextView
    private lateinit var volumeCard: LinearLayout
    private lateinit var volumeSeek: SeekBar
    private lateinit var volumeValue: TextView
    private lateinit var volumeHint: TextView
    private lateinit var clockLabel: TextView
    private val entranceTargets = mutableListOf<View>()
    private var entrancePlayed = false
    private var closing = false
    private val torchListener: () -> Unit = { refreshTorch() }
    private val ticker = object : Runnable {
        override fun run() {
            updateClock()
            removeCallbacks(this)
            postDelayed(this, 30_000L)
        }
    }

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
        updateClock()
        removeCallbacks(ticker)
        postDelayed(ticker, 30_000L)
        if (!entrancePlayed) {
            entrancePlayed = true
            post {
                entranceTargets.forEachIndexed { index, view ->
                    NitroMotion.pop(view, delay = 70L + index * 32L)
                }
            }
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(ticker)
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
            setPadding(0, activity.dp(56), 0, activity.dp(8))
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
        entranceTargets.clear()
        val sheet = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(activity, dark, null, 0f, 32, if (dark) 1.24f else 1.06f)
            setPadding(activity.dp(18), activity.dp(10), activity.dp(18), activity.dp(16))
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
        header.addView(NitroUi.text(activity, "Control centre", 22f, p.ink, medium = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(NitroUi.iconButton(activity, dark, p, NitroIcon.CLOSE, "Close control centre") { dismiss() })
        sheet.addView(header)
        clockLabel = NitroUi.text(activity, "", 12.5f, p.soft).apply {
            setPadding(0, activity.dp(4), 0, activity.dp(12))
        }
        sheet.addView(clockLabel)
        updateClock()

        // Large connectivity cards (Wi-Fi & Bluetooth open Android's own panels).
        val wifiCard = buildConnectCard(
            "Wi-Fi",
            if (Build.VERSION.SDK_INT >= 29) "Open system Wi-Fi panel" else "Open Wi-Fi settings",
            NitroIcon.WIFI,
            NitroTints.wifi
        ) {
            NitroHostControls.openWifi(activity).onFailure { toast(activity, "Couldn't open Wi-Fi controls.") }
        }
        val bluetoothCard = buildConnectCard(
            "Bluetooth",
            if (Build.VERSION.SDK_INT >= 33) "Open system Bluetooth panel" else "Open Bluetooth settings",
            NitroIcon.BLUETOOTH,
            NitroTints.bluetooth
        ) {
            NitroHostControls.openBluetooth(activity).onFailure { toast(activity, "Couldn't open Bluetooth controls.") }
        }
        sheet.addView(connectRow(wifiCard, bluetoothCard))

        sheet.addView(sectionLabel("QUICK TOGGLES"))
        val grid = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val flash = buildOrb("Flashlight", NitroIcon.FLASHLIGHT, NitroTints.flashlight) {
            if (!NitroHostControls.torchAvailable) {
                toast(activity, "This device has no available flashlight.")
            } else {
                NitroHostControls.setTorch(!NitroHostControls.torchOn).onFailure {
                    toast(activity, it.message ?: "Couldn't switch the flashlight.")
                }
                refreshTorch()
            }
        }
        flashToggle = flash
        val dnd = buildOrb("Do Not Disturb", NitroIcon.MOON, NitroTints.dnd) {
            if (!NitroHostControls.dndAccessGranted(activity)) {
                NitroHostControls.openDndAccessSettings(activity).onFailure {
                    toast(activity, "Couldn't open notification access settings.")
                }
                toast(activity, "Allow NITRO notification access, then return here.")
            } else {
                val enable = !NitroHostControls.dndActive(activity)
                NitroHostControls.setDnd(activity, enable).onFailure {
                    toast(activity, it.message ?: "Couldn't change Do Not Disturb.")
                }
                refreshDnd()
            }
        }
        dndToggle = dnd
        val battery = buildOrb("Battery", NitroIcon.BATTERY, NitroTints.battery) {
            NitroHostControls.openBatterySettings(activity).onFailure { toast(activity, "Couldn't open battery settings.") }
        }
        val network = buildOrb("Network", NitroIcon.HOTSPOT, NitroTints.network) {
            NitroHostControls.openNetworkSettings(activity).onFailure { toast(activity, "Couldn't open network settings.") }
        }
        val alarm = buildOrb("Alarm", NitroIcon.ALARM, NitroTints.clock) {
            launchOrExplain(Intent(AlarmClock.ACTION_SHOW_ALARMS), "No alarm clock app is available on this device.")
        }
        val wallpaper = buildOrb("Wallpaper", NitroIcon.WALLPAPER, NitroTints.browser) {
            launchOrExplain(Intent(Intent.ACTION_SET_WALLPAPER), "No wallpaper picker is available on this device.")
        }
        val edit = buildOrb("Edit widgets", NitroIcon.EDIT, NitroTints.controls) {
            dismiss()
            callback.onEditWidgets()
        }
        val settings = buildOrb("Settings", NitroIcon.SETTINGS, NitroTints.weather) {
            dismiss()
            callback.onOpenSettings()
        }
        grid.addView(orbRow(listOf(flash, dnd, battery, network)))
        grid.addView(orbRow(listOf(alarm, wallpaper, edit, settings)))
        sheet.addView(grid)

        sheet.addView(sectionLabel("SLIDERS"))
        brightnessCard = buildBrightnessCard()
        volumeCard = buildVolumeCard()
        sheet.addView(brightnessCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = activity.dp(8) })
        sheet.addView(volumeCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        sheet.addView(NitroUi.text(
            activity,
            "Real Android controls only. Wi-Fi, Bluetooth, battery, network, alarm and wallpaper open the system surfaces that own those settings.",
            11f, p.soft
        ).apply {
            setPadding(activity.dp(4), activity.dp(10), activity.dp(4), 0)
            setLineSpacing(activity.dpF(2f), 1f)
        })
        return sheet
    }

    private fun sectionLabel(label: String): TextView = NitroUi.text(activity, label, 11f, p.soft, medium = true).apply {
        letterSpacing = 0.12f
        setPadding(activity.dp(4), activity.dp(8), 0, activity.dp(4))
    }

    private fun buildConnectCard(
        titleText: String,
        subtitleText: String,
        icon: NitroIcon,
        tint: Int,
        onClick: () -> Unit
    ): LinearLayout {
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(activity.dp(12), activity.dp(10), activity.dp(12), activity.dp(10))
            background = NitroUi.rippleWrap(
                NitroUi.glass(activity, dark, tint, 0.34f, 26, 1.0f),
                NitroUi.withAlpha(if (dark) Color.WHITE else Color.BLACK, 46)
            )
            isClickable = true
            isFocusable = true
            contentDescription = "$titleText. $subtitleText"
            setOnClickListener { onClick() }
        }
        NitroMotion.press(card, scale = 0.95f)
        val orb = FrameLayout(activity).apply { background = orbDrawable(tint, true) }
        orb.addView(NitroIconView(activity).apply { this.icon = icon; this.tint = Color.WHITE },
            FrameLayout.LayoutParams(activity.dp(22), activity.dp(22), Gravity.CENTER))
        card.addView(orb, LinearLayout.LayoutParams(activity.dp(40), activity.dp(40)).apply {
            rightMargin = activity.dp(10)
        })
        val texts = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(NitroUi.text(activity, titleText, 15f, p.ink, medium = true))
        texts.addView(NitroUi.text(activity, subtitleText, 11f, p.soft).apply {
            setPadding(0, activity.dp(2), 0, 0)
            maxLines = 2
        })
        card.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        card.alpha = 0f
        entranceTargets.add(card)
        return card
    }

    private fun connectRow(left: View, right: View): LinearLayout {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        row.addView(left, LinearLayout.LayoutParams(0, activity.dp(80), 1f).apply {
            rightMargin = activity.dp(5)
            bottomMargin = activity.dp(2)
        })
        row.addView(right, LinearLayout.LayoutParams(0, activity.dp(80), 1f).apply {
            leftMargin = activity.dp(5)
            bottomMargin = activity.dp(2)
        })
        return row
    }

    private fun buildOrb(label: String, icon: NitroIcon, tint: Int, onClick: () -> Unit): OrbToggle {
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(activity.dp(2), activity.dp(6), activity.dp(2), activity.dp(6))
            background = NitroUi.rippleWrap(
                NitroUi.solid(activity, Color.TRANSPARENT, 20),
                NitroUi.withAlpha(p.ink, 36)
            )
            isClickable = true
            isFocusable = true
            contentDescription = label
            setOnClickListener { onClick() }
        }
        NitroMotion.press(root, scale = 0.90f)
        val orb = FrameLayout(activity).apply { background = orbDrawable(tint, false) }
        val glyph = NitroIconView(activity).apply {
            this.icon = icon
            this.tint = p.ink
        }
        orb.addView(glyph, FrameLayout.LayoutParams(activity.dp(24), activity.dp(24), Gravity.CENTER))
        root.addView(orb, LinearLayout.LayoutParams(activity.dp(52), activity.dp(52)))
        val caption = NitroUi.text(activity, label, 11f, p.ink, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, activity.dp(5), 0, 0)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            minHeight = activity.dp(30)
        }
        root.addView(caption, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        root.alpha = 0f
        entranceTargets.add(root)
        return OrbToggle(root, orb, glyph, tint)
    }

    private fun orbRow(orbs: List<OrbToggle>): LinearLayout {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        orbs.forEach { toggle ->
            row.addView(toggle.root, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        return row
    }

    private fun orbDrawable(tint: Int, active: Boolean): Drawable {
        val drawable = if (active) {
            NitroUi.glass(activity, dark, tint, 0.82f, 28, 1.25f, stroke = NitroUi.withAlpha(Color.WHITE, 170))
        } else {
            NitroUi.glass(activity, dark, tint, 0.16f, 28, 0.98f)
        }
        return drawable.apply { shape = GradientDrawable.OVAL }
    }

    private fun applyOrbState(toggle: OrbToggle, active: Boolean) {
        toggle.orb.background = orbDrawable(toggle.tint, active)
        toggle.glyph.tint = if (active) Color.WHITE else p.ink
    }

    private fun launchOrExplain(intent: Intent, missing: String) {
        runCatching {
            if (intent.resolveActivity(activity.packageManager) == null) {
                toast(activity, missing)
            } else {
                activity.startActivity(intent)
            }
        }.onFailure { toast(activity, missing) }
    }

    private fun sliderCard(tint: Int): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        background = NitroUi.glass(activity, dark, tint, 0.14f, 24, 0.98f)
        setPadding(activity.dp(14), activity.dp(10), activity.dp(14), activity.dp(6))
        alpha = 0f
        entranceTargets.add(this)
    }

    private fun sliderHeader(icon: NitroIcon, title: TextView, value: TextView): LinearLayout {
        val top = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(NitroIconView(activity).apply { this.icon = icon; tint = p.ink },
            LinearLayout.LayoutParams(activity.dp(20), activity.dp(20)).apply { rightMargin = activity.dp(10) })
        top.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(value)
        return top
    }

    private fun styleSeek(seek: SeekBar) {
        seek.splitTrack = false
        seek.minimumHeight = activity.dp(36)
        seek.progressTintList = ColorStateList.valueOf(p.ink)
        seek.thumbTintList = ColorStateList.valueOf(p.ink)
        seek.progressBackgroundTintList = ColorStateList.valueOf(NitroUi.withAlpha(p.ink, 55))
    }

    private fun buildBrightnessCard(): LinearLayout {
        val card = sliderCard(NitroTints.flashlight).apply {
            isClickable = true
            isFocusable = true
            setOnClickListener {
                if (!NitroHostControls.canWriteSettings(activity)) {
                    NitroHostControls.openWriteSettings(activity).onFailure { toast(activity, "Couldn't open system settings.") }
                    toast(activity, "Allow NITRO to modify system settings, then return.")
                }
            }
        }
        brightnessHint = NitroUi.text(activity, "Brightness", 14f, p.ink, medium = true)
        brightnessValue = NitroUi.text(activity, "", 13f, p.soft, medium = true)
        card.addView(sliderHeader(NitroIcon.BRIGHTNESS, brightnessHint, brightnessValue))
        brightnessSeek = SeekBar(activity).apply {
            max = 255
            styleSeek(this)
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
        card.addView(brightnessSeek, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, activity.dp(36)))
        return card
    }

    private fun buildVolumeCard(): LinearLayout {
        val card = sliderCard(NitroTints.volume)
        volumeHint = NitroUi.text(activity, "Media volume", 14f, p.ink, medium = true)
        volumeValue = NitroUi.text(activity, "", 13f, p.soft, medium = true)
        card.addView(sliderHeader(NitroIcon.VOLUME, volumeHint, volumeValue))
        val audio = activity.getSystemService(AudioManager::class.java)
        val maxVolume = (audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 1).coerceAtLeast(1)
        volumeSeek = SeekBar(activity).apply {
            max = maxVolume
            styleSeek(this)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val manager = activity.getSystemService(AudioManager::class.java) ?: return
                    val target = progress.coerceIn(0, maxVolume)
                    runCatching { manager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
                        .onFailure { toast(activity, "This device doesn't allow apps to change media volume.") }
                    volumeValue.text = "${target * 100 / maxVolume}%"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        card.addView(volumeSeek, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, activity.dp(36)))
        return card
    }

    private fun updateClock() {
        if (!::clockLabel.isInitialized) return
        val pattern = if (DateFormat.is24HourFormat(activity)) "EEE d MMM · HH:mm" else "EEE d MMM · h:mm a"
        clockLabel.text = SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
    }

    private fun refreshAll() {
        refreshTorch()
        refreshDnd()
        refreshBrightness()
        refreshVolume()
    }

    private fun refreshTorch() {
        val toggle = flashToggle ?: return
        val supported = NitroHostControls.torchAvailable
        val on = supported && NitroHostControls.torchOn
        val state = when {
            !supported -> "Unavailable on this device"
            on -> "On"
            else -> "Off"
        }
        toggle.root.contentDescription = "Flashlight. $state"
        applyOrbState(toggle, on)
    }

    private fun refreshDnd() {
        val toggle = dndToggle ?: return
        val granted = NitroHostControls.dndAccessGranted(activity)
        val active = granted && NitroHostControls.dndActive(activity)
        val state = when {
            !granted -> "Needs access. Tap to allow."
            active -> "On"
            else -> "Off"
        }
        toggle.root.contentDescription = "Do Not Disturb. $state"
        applyOrbState(toggle, active)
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
        brightnessCard.background = NitroUi.glass(activity, dark, NitroTints.flashlight, 0.14f, 24, 0.98f)
        brightnessCard.contentDescription = if (canWrite) {
            "Brightness ${value * 100 / 255} percent"
        } else {
            "Brightness. Needs system settings access. Tap to open settings."
        }
    }

    private fun refreshVolume() {
        if (!::volumeSeek.isInitialized) return
        val audio = activity.getSystemService(AudioManager::class.java)
        val fixed = audio == null || (Build.VERSION.SDK_INT >= 28 && audio.isVolumeFixed)
        val maxVolume = (audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 1).coerceAtLeast(1)
        val current = (audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0).coerceIn(0, maxVolume)
        volumeSeek.max = maxVolume
        volumeSeek.isEnabled = !fixed
        volumeSeek.alpha = if (fixed) 0.45f else 1f
        volumeSeek.progress = current
        volumeValue.text = if (fixed) "Fixed" else "${current * 100 / maxVolume}%"
        volumeHint.text = if (fixed) "Media volume — controlled by this device" else "Media volume"
        volumeCard.contentDescription = if (fixed) {
            "Media volume is controlled by this device or remote."
        } else {
            "Media volume ${current * 100 / maxVolume} percent"
        }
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
