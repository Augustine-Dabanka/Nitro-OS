package dev.nitroos

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.TelecomManager
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import java.util.Locale

/**
 * NITRO dialer. Handles ACTION_DIAL (tel:) when set as the default phone app, offers a
 * manual keypad, and places real calls through Telecom once the Phone permission is granted.
 * Incoming-call UI only appears when NITRO holds the default-dialer role.
 */
class NitroDialerActivity : NitroBaseActivity() {
    private lateinit var numberText: android.widget.TextView
    private lateinit var roleCard: LinearLayout
    private lateinit var roleText: android.widget.TextView
    private var number: String = ""
    private var pendingCall = false
    private var wallpaperTint: Int = NitroTints.phone

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        number = extractNumber(intent)
        val backdrop = NitroBackdrop.load(this, darkTheme)
        wallpaperTint = backdrop.tint
        buildRoot(backdrop)
        updateNumber()
        renderRole()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val incoming = extractNumber(intent)
        if (incoming.isNotEmpty()) {
            number = incoming
            updateNumber()
        }
    }

    private fun extractNumber(intent: Intent?): String {
        val data = intent?.data ?: return ""
        return if (data.scheme.equals("tel", ignoreCase = true)) {
            Uri.decode(data.schemeSpecificPart.orEmpty()).trim()
        } else ""
    }

    private fun buildRoot(backdrop: NitroBackdrop.Backdrop) {
        val root = FrameLayout(this)
        val image = ImageView(this)
        NitroBackdrop.applyTo(image, backdrop, darkTheme)
        root.addView(image, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(View(this).apply { background = NitroBackdrop.scrimDrawable(darkTheme) },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val overlay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        applyInsets(overlay)
        root.addView(overlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(18), dp(6))
        }
        top.addView(NitroUi.iconButton(this, darkTheme, palette, NitroIcon.BACK, "Back") {
            if (isTaskRoot) finish() else finish()
        }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(8) })
        top.addView(NitroUi.text(this, "Phone", 22f, palette.ink, medium = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(NitroUi.iconButton(this, darkTheme, palette, NitroIcon.SETTINGS, "Dialer settings") {
            startActivity(Intent(this@NitroDialerActivity, NitroSettingsActivity::class.java))
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        overlay.addView(top)

        // Default-dialer role card
        roleCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(10), dp(10))
        }
        roleText = NitroUi.text(this, "", 12.5f, palette.ink).apply {
            setPadding(0, 0, dp(8), 0)
        }
        roleCard.addView(roleText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val roleButton = NitroUi.pillButton(this, darkTheme, palette, "Set as default") {
            NitroHostControls.requestRole(this, android.app.role.RoleManager.ROLE_DIALER)
                .onFailure { toast(it.message ?: "This device didn't offer the phone role.") }
        }
        roleCard.addView(roleButton, LinearLayout.LayoutParams(dp(128), dp(44)))
        overlay.addView(roleCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { leftMargin = dp(18); rightMargin = dp(18); topMargin = dp(4) })

        // Number display
        val display = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(16), dp(18), dp(12))
            background = NitroUi.glass(this@NitroDialerActivity, darkTheme, wallpaperTint, 0.3f, 30, 1.0f)
        }
        numberText = NitroUi.text(this, "", 34f, palette.ink, light = true, gravity = Gravity.CENTER).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.START
        }
        display.addView(numberText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        val hint = NitroUi.text(this, "Tap keys to dial a number", 12f, palette.soft, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(6), 0, 0)
        }
        display.addView(hint)
        overlay.addView(display, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { leftMargin = dp(18); rightMargin = dp(18); topMargin = dp(10) })

        overlay.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        // Keypad
        val keypad = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(26), 0, dp(26), 0)
        }
        val keys = arrayOf(
            arrayOf("1" to "", "2" to "ABC", "3" to "DEF"),
            arrayOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
            arrayOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
            arrayOf("*" to "", "0" to "+", "#" to "")
        )
        keys.forEach { rowKeys ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
            }
            rowKeys.forEach { (digit, letters) ->
                row.addView(keyButton(digit, letters), LinearLayout.LayoutParams(0, dp(64), 1f).apply {
                    leftMargin = dp(5); rightMargin = dp(5); bottomMargin = dp(4)
                })
            }
            keypad.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        overlay.addView(keypad)

        // Bottom call action row
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(34), dp(6), dp(34), dp(18))
        }
        val backspace = NitroUi.iconButton(this@NitroDialerActivity, darkTheme, palette, NitroIcon.BACK, "Delete last digit") {
            if (number.isNotEmpty()) {
                number = number.dropLast(1)
                updateNumber()
            }
        }
        actions.addView(backspace, LinearLayout.LayoutParams(dp(56), dp(56)))
        actions.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        val callButton = FrameLayout(this).apply {
            background = NitroUi.rippleWrap(
                NitroUi.solid(this@NitroDialerActivity, NitroTints.phone, 32),
                NitroUi.withAlpha(android.graphics.Color.WHITE, 64)
            )
            contentDescription = "Call"
            isClickable = true
            isFocusable = true
            setOnClickListener { placeCall() }
            NitroMotion.press(this, scale = 0.9f)
        }
        callButton.addView(NitroIconView(this).apply { icon = NitroIcon.PHONE; tint = android.graphics.Color.WHITE },
            FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
        actions.addView(callButton, LinearLayout.LayoutParams(dp(68), dp(68)))
        actions.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        actions.addView(NitroUi.iconButton(this@NitroDialerActivity, darkTheme, palette, NitroIcon.CLOSE, "Clear number") {
            number = ""
            updateNumber()
        }, LinearLayout.LayoutParams(dp(56), dp(56)))
        overlay.addView(actions)

        setContentView(root)
    }

    private fun keyButton(digit: String, letters: String): LinearLayout {
        val key = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = if (letters.isNotEmpty()) "Key $digit, $letters" else "Key $digit"
            background = NitroUi.rippleWrap(
                NitroUi.glass(this@NitroDialerActivity, darkTheme, wallpaperTint, 0.14f, 26, 0.82f),
                NitroUi.withAlpha(palette.ink, 40)
            )
            setOnClickListener { appendDigit(digit) }
            NitroMotion.press(this, scale = 0.88f)
            if (digit == "0") setOnLongClickListener {
                number += "+"
                updateNumber()
                true
            }
        }
        key.addView(NitroUi.text(this, digit, 24f, palette.ink, light = true, gravity = Gravity.CENTER))
        if (letters.isNotEmpty()) {
            key.addView(NitroUi.text(this, letters, 9f, palette.soft, medium = true, gravity = Gravity.CENTER).apply {
                letterSpacing = 0.12f
                setPadding(0, dp(1), 0, 0)
            })
        }
        return key
    }

    private fun appendDigit(digit: String) {
        if (number.length >= MAX_NUMBER_LENGTH) return
        number += digit
        updateNumber()
    }

    private fun updateNumber() {
        numberText.text = number.ifEmpty { "Enter a number" }
        numberText.setTextColor(if (number.isEmpty()) palette.faint else palette.ink)
    }

    private fun renderRole() {
        val isDefault = NitroHostControls.isDefaultDialer(this)
        roleText.text = if (isDefault) {
            "NITRO is your default phone app. Incoming calls open the NITRO call screen."
        } else {
            "NITRO is not your default phone app. Outgoing calls still work; incoming calls stay with your current phone app."
        }
        roleCard.background = NitroUi.glass(this, darkTheme, if (isDefault) NitroTints.phone else NitroTints.controls, 0.2f, 24, 0.92f)
    }

    private fun placeCall() {
        val target = number.trim()
        if (target.isEmpty()) {
            toast("Enter a number first.")
            return
        }
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            pendingCall = true
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQUEST_CALL_PHONE)
            return
        }
        startCall(target)
    }

    private fun startCall(target: String) {
        val uri = Uri.fromParts("tel", target, null)
        if (NitroHostControls.isDefaultDialer(this)) {
            val telecom = getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            if (telecom != null) {
                val extras = Bundle().apply { putBoolean(TelecomManager.EXTRA_START_CALL_WITH_SPEAKERPHONE, false) }
                val placed = runCatching { telecom.placeCall(uri, extras) }.isSuccess
                if (placed) return
            }
        }
        runCatching {
            startActivity(
                Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            toast("Couldn't place the call on this device.")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CALL_PHONE) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (granted && pendingCall) {
                startCall(number.trim())
            } else {
                toast("Phone permission is needed to place calls.")
            }
            pendingCall = false
        }
    }

    @Deprecated("Activity result for the default-dialer role request")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_ROLE) renderRole()
    }

    override fun onResume() {
        super.onResume()
        renderRole()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val REQUEST_CALL_PHONE = 5101
        private const val REQUEST_ROLE = 7001
        private const val MAX_NUMBER_LENGTH = 24
    }
}

/**
 * Full-screen glass call screen driven by real Telecom Call state from NitroInCallService.
 * It supports answer, decline, hang up, mute and speaker controls for the active call.
 */
class NitroCallActivity : NitroBaseActivity() {
    private lateinit var overlay: LinearLayout
    private lateinit var avatar: FrameLayout
    private lateinit var initialView: android.widget.TextView
    private lateinit var nameView: android.widget.TextView
    private lateinit var handleView: android.widget.TextView
    private lateinit var stateView: android.widget.TextView
    private lateinit var timerView: android.widget.TextView
    private lateinit var controlsHost: LinearLayout
    private lateinit var extraCallsView: android.widget.TextView
    private lateinit var noCallView: LinearLayout

    private var currentId: String? = null
    private var currentState: Int = -1
    private var currentMuted = false
    private var currentSpeaker = false
    private var wallpaperTint: Int = NitroTints.phone
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 250L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        val backdrop = NitroBackdrop.load(this, darkTheme)
        wallpaperTint = backdrop.tint
        buildRoot(backdrop)
    }

    private fun buildRoot(backdrop: NitroBackdrop.Backdrop) {
        val root = FrameLayout(this)
        val image = ImageView(this)
        NitroBackdrop.applyTo(image, backdrop, darkTheme)
        root.addView(image, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        val strongScrim = View(this).apply {
            background = NitroUi.solid(this@NitroCallActivity, if (darkTheme) NitroUi.argb(176, 5, 8, 18) else NitroUi.argb(96, 12, 18, 30), 0)
        }
        root.addView(strongScrim, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        applyInsets(overlay)
        root.addView(overlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        // No active call placeholder
        noCallView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(dp(28), dp(28), dp(28), dp(28))
        }
        noCallView.addView(NitroUi.text(this, "No active call", 24f, palette.ink, medium = true, gravity = Gravity.CENTER))
        noCallView.addView(NitroUi.text(this, "The call screen opens from the NITRO phone app when a call starts.",
            14f, palette.soft, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(10), 0, dp(18))
        })
        noCallView.addView(NitroUi.pillButton(this, darkTheme, palette, "Close", primary = true) { finish() },
            LinearLayout.LayoutParams(dp(160), dp(48)))
        overlay.addView(noCallView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        // Call content
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(24), dp(22), dp(22))
        }
        content.addView(NitroUi.text(this, "NITRO CALL", 11f, palette.soft, medium = true).apply {
            letterSpacing = 0.2f
            gravity = Gravity.CENTER
        })
        avatar = FrameLayout(this).apply {
            background = NitroUi.glass(this@NitroCallActivity, darkTheme, wallpaperTint, 0.5f, 70, 1.05f,
                stroke = NitroUi.withAlpha(android.graphics.Color.WHITE, 110))
        }
        initialView = NitroUi.text(this, "?", 46f, palette.ink, light = true, gravity = Gravity.CENTER)
        avatar.addView(initialView, FrameLayout.LayoutParams(dp(128), dp(128), Gravity.CENTER))
        content.addView(avatar, LinearLayout.LayoutParams(dp(128), dp(128)).apply { topMargin = dp(34) })

        nameView = NitroUi.text(this, "", 28f, palette.ink, light = true, gravity = Gravity.CENTER).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(22), 0, 0)
        }
        content.addView(nameView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        handleView = NitroUi.text(this, "", 15f, palette.soft, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(6), 0, 0)
        }
        content.addView(handleView)
        stateView = NitroUi.text(this, "", 15f, palette.ink, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(14), 0, 0)
        }
        content.addView(stateView)
        timerView = NitroUi.text(this, "", 15f, palette.soft, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(4), 0, 0)
        }
        content.addView(timerView)
        extraCallsView = NitroUi.text(this, "", 12f, palette.soft, gravity = Gravity.CENTER)
        content.addView(extraCallsView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })
        content.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        controlsHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        content.addView(controlsHost, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        overlay.addView(content, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        callContent = content
        setContentView(root)
    }

    private lateinit var callContent: LinearLayout

    private fun refresh() {
        val calls = NitroCallCenter.snapshot()
        if (calls.isEmpty()) {
            showNoCall("No active call")
            currentId = null
            currentState = -1
            return
        }
        noCallView.visibility = View.GONE
        callContent.visibility = View.VISIBLE
        val focus = calls.firstOrNull { it.state == Call.STATE_RINGING }
            ?: calls.firstOrNull { it.state == Call.STATE_ACTIVE }
            ?: calls.firstOrNull { it.state == Call.STATE_DIALING }
            ?: calls.firstOrNull { it.state == Call.STATE_HOLDING }
            ?: calls.first()
        val nameChanged = focus.id != currentId
        currentId = focus.id
        if (nameChanged) {
            initialView.text = CallFormat.initial(focus.displayName)
            nameView.text = focus.displayName
            handleView.text = if (focus.handle.isNotBlank() && focus.handle != focus.displayName) focus.handle else ""
            handleView.visibility = if (handleView.text.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        stateView.text = when (focus.state) {
            Call.STATE_RINGING -> "Incoming call"
            Call.STATE_DIALING, Call.STATE_SELECT_PHONE_ACCOUNT -> "Calling…"
            Call.STATE_ACTIVE -> "Connected"
            Call.STATE_HOLDING -> "On hold"
            Call.STATE_DISCONNECTED -> "Call ended"
            Call.STATE_NEW -> "Connecting…"
            else -> "In call"
        }
        timerView.text = if (focus.connectedAtElapsed != null && (focus.state == Call.STATE_ACTIVE || focus.state == Call.STATE_HOLDING)) {
            val seconds = ((android.os.SystemClock.elapsedRealtime() - focus.connectedAtElapsed) / 1000L).coerceAtLeast(0L)
            CallFormat.duration(seconds)
        } else ""
        timerView.visibility = if (timerView.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        extraCallsView.text = if (calls.size > 1) "+${calls.size - 1} other call${if (calls.size - 1 == 1) "" else "s"} in progress" else ""
        extraCallsView.visibility = if (calls.size > 1) View.VISIBLE else View.GONE
        if (nameChanged || focus.state != currentState || focus.muted != currentMuted ||
            controlsHost.childCount == 0) {
            currentState = focus.state
            currentMuted = focus.muted
            currentSpeaker = focus.speaker
            buildControls(focus)
        }
    }

    private fun showNoCall(message: String) {
        if (currentId != null) {
            // A call just ended; close the call screen unless Telecom immediately adds another call.
            finish()
            return
        }
        noCallView.visibility = View.VISIBLE
        callContent.visibility = View.GONE
        val first = noCallView.getChildAt(1)
        if (first is android.widget.TextView) first.text = message
    }

    private fun buildControls(info: NitroCallInfo) {
        controlsHost.removeAllViews()
        val id = info.id
        when (info.state) {
            Call.STATE_RINGING -> {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    isBaselineAligned = false
                }
                row.addView(callActionButton("Decline", NitroIcon.CLOSE, NitroUi.rgb(232, 68, 82)) {
                    NitroCallCenter.reject(id)
                }, LinearLayout.LayoutParams(0, dp(118), 1f).apply { rightMargin = dp(10) })
                row.addView(callActionButton("Answer", NitroIcon.PHONE, NitroTints.phone) {
                    NitroCallCenter.answer(id)
                }, LinearLayout.LayoutParams(0, dp(118), 1f).apply { leftMargin = dp(10) })
                controlsHost.addView(row, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    leftMargin = dp(18); rightMargin = dp(18); bottomMargin = dp(18)
                })
            }
            Call.STATE_DIALING, Call.STATE_NEW, Call.STATE_SELECT_PHONE_ACCOUNT -> {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                }
                row.addView(callActionButton("Hang up", NitroIcon.CLOSE, NitroUi.rgb(232, 68, 82)) {
                    NitroCallCenter.disconnect(id)
                }, LinearLayout.LayoutParams(dp(150), dp(118)))
                controlsHost.addView(row, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(18) })
            }
            else -> {
                val toggleRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    isBaselineAligned = false
                }
                toggleRow.addView(callToggle("Mute", NitroIcon.MOON, info.muted) {
                    NitroCallCenter.setMuted(id, !info.muted)
                    currentMuted = !info.muted
                    buildControls(info.copy(muted = !info.muted))
                }, LinearLayout.LayoutParams(0, dp(92), 1f).apply { rightMargin = dp(8) })
                toggleRow.addView(callToggle("Speaker", NitroIcon.HOTSPOT, info.speaker) {
                    NitroCallCenter.setSpeaker(id, !info.speaker)
                    currentSpeaker = !info.speaker
                    buildControls(info.copy(speaker = !info.speaker))
                }, LinearLayout.LayoutParams(0, dp(92), 1f).apply { leftMargin = dp(8) })
                controlsHost.addView(toggleRow, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { leftMargin = dp(18); rightMargin = dp(18); bottomMargin = dp(14) })
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                }
                row.addView(callActionButton("Hang up", NitroIcon.CLOSE, NitroUi.rgb(232, 68, 82)) {
                    NitroCallCenter.disconnect(id)
                }, LinearLayout.LayoutParams(dp(150), dp(112)))
                controlsHost.addView(row, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(18) })
            }
        }
    }

    private fun callActionButton(label: String, icon: NitroIcon, tint: Int, onClick: () -> Unit): LinearLayout {
        val button = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = label
            setOnClickListener { onClick() }
            NitroMotion.press(this, scale = 0.86f)
        }
        val circle = FrameLayout(this).apply {
            background = NitroUi.rippleWrap(
                NitroUi.glass(this@NitroCallActivity, darkTheme, tint, 0.82f, 34, 1.25f,
                    stroke = NitroUi.withAlpha(android.graphics.Color.WHITE, 110)),
                NitroUi.withAlpha(android.graphics.Color.WHITE, 70)
            )
        }
        circle.addView(NitroIconView(this).apply { this.icon = icon; this.tint = android.graphics.Color.WHITE },
            FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
        button.addView(circle, LinearLayout.LayoutParams(dp(64), dp(64)))
        button.addView(NitroUi.text(this, label, 12.5f, palette.ink, medium = true, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(8), 0, 0)
        })
        return button
    }

    private fun callToggle(label: String, icon: NitroIcon, active: Boolean, onClick: () -> Unit): LinearLayout {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = "$label. ${if (active) "On" else "Off"}."
            background = NitroUi.rippleWrap(
                if (active) NitroUi.glass(this@NitroCallActivity, darkTheme, wallpaperTint, 0.62f, 28, 1.15f,
                    stroke = NitroUi.withAlpha(android.graphics.Color.WHITE, 150))
                else NitroUi.glass(this@NitroCallActivity, darkTheme, null, 0f, 28, 0.9f),
                NitroUi.withAlpha(palette.ink, 44)
            )
            setOnClickListener { onClick() }
            NitroMotion.press(this, scale = 0.92f)
        }
        tile.addView(NitroIconView(this).apply { this.icon = icon; this.tint = palette.ink },
            LinearLayout.LayoutParams(dp(24), dp(24)))
        tile.addView(NitroUi.text(this, if (active) "$label · On" else label, 12f, palette.ink,
            medium = true, gravity = Gravity.CENTER).apply { setPadding(0, dp(7), 0, 0) })
        return tile
    }

    @Deprecated("Back handling while a call is active")
    override fun onBackPressed() {
        if (currentId == null) {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
        // While a call is active, back stays on the call screen; use Hang up or Answer/Decline.
    }

    override fun onStart() {
        super.onStart()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onStop() {
        handler.removeCallbacks(ticker)
        super.onStop()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
