package dev.nitroos

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * NITRO Companion hub: the launcher-icon entry point. It routes fresh installs into
 * onboarding and, once set up, gives quick access to NITRO Home, the app library,
 * appearance settings, roles and honest host information.
 */
class MainActivity : NitroBaseActivity() {
    private lateinit var overlay: LinearLayout
    private var heroTime: TextView? = null
    private var heroDate: TextView? = null
    private var homeRoleText: TextView? = null
    private var homeRoleButton: TextView? = null
    private var dialerRoleText: TextView? = null
    private var dialerRoleButton: TextView? = null
    private var wallpaperTint: Int = NitroTints.clock

    private val handler = Handler(Looper.getMainLooper())
    private val clockTicker = object : Runnable {
        override fun run() {
            updateClock()
            handler.postDelayed(this, 30_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isTelevision()) {
            startActivity(Intent(this, NitroTvActivity::class.java))
            finish()
            return
        }
        if (!NitroSetupPreferences.isComplete(this)) {
            startActivity(Intent(this, NitroOnboardingActivity::class.java))
            finish()
            return
        }
        NitroHostControls.init(applicationContext)
        val backdrop = NitroBackdrop.load(this, darkTheme)
        wallpaperTint = backdrop.tint
        buildRoot(backdrop)
        updateClock()
        renderRoles()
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
        overlay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        applyInsets(overlay)
        root.addView(overlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(10), dp(18), dp(6))
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.glass(this@MainActivity, darkTheme, null, 0f, 24, 0.95f)
            setPadding(dp(7), dp(6), dp(14), dp(6))
        }
        brand.addView(FrameLayout(this).apply {
            background = NitroUi.solid(this@MainActivity, palette.ink, 14)
            addView(NitroUi.text(this@MainActivity, "N", 13f, palette.onAccent, medium = true, gravity = Gravity.CENTER),
                FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
        })
        brand.addView(NitroUi.text(this, "NITRO", 12.5f, palette.ink, medium = true).apply {
            letterSpacing = 0.16f
            setPadding(dp(9), 0, 0, 0)
        })
        top.addView(brand, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        top.addView(NitroUi.text(this, "COMPANION", 10.5f, palette.soft, medium = true).apply {
            letterSpacing = 0.16f
        })
        overlay.addView(top)

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(24))
        }

        content.addView(NitroUi.text(this, "Your device,\norganised.", 34f, palette.ink, light = true).apply {
            letterSpacing = -0.025f
            setLineSpacing(dpF(2f), 1f)
        })
        content.addView(NitroUi.text(this, "Glass Home, a categorised app library, real controls and live weather in one place.",
            14f, palette.soft).apply {
            setPadding(0, dp(10), 0, dp(18))
            setLineSpacing(dpF(2.5f), 1f)
        })

        // Hero card
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(this@MainActivity, darkTheme, wallpaperTint, 0.34f, 30, 1.02f)
            setPadding(dp(20), dp(17), dp(20), dp(17))
        }
        hero.addView(NitroUi.text(this, "YOUR SPACE  /  TODAY", 10.5f, palette.soft, medium = true).apply {
            letterSpacing = 0.12f
        })
        val time = NitroUi.text(this, "", 52f, palette.ink, light = true).apply {
            setPadding(0, dp(7), 0, 0)
            letterSpacing = -0.03f
        }
        val date = NitroUi.text(this, "", 13.5f, palette.soft, medium = true).apply {
            setPadding(0, dp(2), 0, dp(12))
        }
        hero.addView(time)
        hero.addView(date)
        heroTime = time
        heroDate = date
        hero.addView(NitroUi.text(this, "A calm starting point. Your apps and device stay right where they are.",
            12.5f, palette.soft).apply { setLineSpacing(dpF(2f), 1f) })
        content.addView(hero, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(16) })

        // Quick actions
        content.addView(sectionLabel("EXPLORE NITRO", "Launcher surfaces that are ready to use."))
        val firstRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        firstRow.addView(actionCard("NITRO Home", "Glass widgets, live weather and quick controls.",
            NitroIcon.APPS, NitroTints.clock) { safeStart(Intent(this@MainActivity, NitroHomeActivity::class.java)) },
            LinearLayout.LayoutParams(0, dp(150), 1f).apply { rightMargin = dp(6) })
        firstRow.addView(actionCard("App library", "Search and browse apps by category.",
            NitroIcon.SEARCH, NitroTints.browser) { safeStart(Intent(this@MainActivity, NitroLibraryActivity::class.java)) },
            LinearLayout.LayoutParams(0, dp(150), 1f).apply { leftMargin = dp(6) })
        content.addView(firstRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })
        val secondRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        secondRow.addView(actionCard("Settings", "Theme, layout, icons and default roles.",
            NitroIcon.SETTINGS, NitroTints.controls) { safeStart(Intent(this@MainActivity, NitroSettingsActivity::class.java)) },
            LinearLayout.LayoutParams(0, dp(150), 1f).apply { rightMargin = dp(6) })
        secondRow.addView(actionCard("Phone", "Dialer and default phone app setup.",
            NitroIcon.PHONE, NitroTints.phone) { safeStart(Intent(this@MainActivity, NitroDialerActivity::class.java)) },
            LinearLayout.LayoutParams(0, dp(150), 1f).apply { leftMargin = dp(6) })
        content.addView(secondRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(16) })

        // Roles
        content.addView(sectionLabel("DEFAULT APPS", "Roles are granted by Android — you stay in control."))
        content.addView(roleCard(
            title = "Home app",
            description = "Set NITRO as your Home app to use the glass Home screen every time you press Home.",
            tint = NitroTints.clock,
            onButton = {
                if (NitroHostControls.isDefaultHome(this)) {
                    safeStart(Intent(this@MainActivity, NitroHomeActivity::class.java))
                } else {
                    NitroHostControls.requestRole(this, RoleManager.ROLE_HOME)
                        .onFailure { toast(it.message ?: "This device didn't offer the Home role.") }
                }
            },
            statusView = { homeRoleText = it },
            buttonView = { homeRoleButton = it }
        ), bottomMargin())
        content.addView(roleCard(
            title = "Phone app",
            description = "Set NITRO as your phone app to see the NITRO call screen for incoming and outgoing calls.",
            tint = NitroTints.phone,
            onButton = {
                if (NitroHostControls.isDefaultDialer(this)) {
                    safeStart(Intent(this@MainActivity, NitroDialerActivity::class.java))
                } else {
                    NitroHostControls.requestRole(this, RoleManager.ROLE_DIALER)
                        .onFailure { toast(it.message ?: "This device didn't offer the phone role.") }
                }
            },
            statusView = { dialerRoleText = it },
            buttonView = { dialerRoleButton = it }
        ), bottomMargin())

        // Honest host card
        val hostCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(this@MainActivity, darkTheme, null, 0f, 28, 0.92f)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        hostCard.addView(NitroUi.text(this, "BUILT AROUND YOUR DEVICE", 10.5f, palette.soft, medium = true).apply {
            letterSpacing = 0.12f
        })
        hostCard.addView(NitroUi.text(this, "A launcher, not a replacement OS.", 19f, palette.ink, medium = true).apply {
            setPadding(0, dp(8), 0, dp(6))
        })
        hostCard.addView(NitroUi.text(
            this,
            "Protected system functions stay with Android. NITRO opens supported settings and apps through normal system permissions, and never draws simulated system switches.",
            12.5f, palette.soft
        ).apply { setLineSpacing(dpF(2.5f), 1f) })
        val device = "${Build.MANUFACTURER.trim().replaceFirstChar { it.uppercase() }} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        hostCard.addView(NitroUi.text(this, device, 11.5f, palette.faint).apply {
            setPadding(0, dp(10), 0, dp(12))
        })
        val hostButtons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
        }
        hostButtons.addView(NitroUi.pillButton(this, darkTheme, palette, "Weather city") {
            safeStart(Intent(this@MainActivity, NitroWeatherCityActivity::class.java))
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(5) })
        hostButtons.addView(NitroUi.pillButton(this, darkTheme, palette, "Android settings") {
            safeStart(Intent(Settings.ACTION_SETTINGS))
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(5) })
        hostCard.addView(hostButtons)
        content.addView(hostCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(14) })

        val buildLabel = "NITRO Mobile ${BuildConfig.VERSION_NAME}" + if (BuildConfig.DEBUG) " · debug build" else ""
        content.addView(NitroUi.text(this, buildLabel, 11.5f, palette.faint, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(4), 0, dp(8))
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        scroll.addView(content, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        overlay.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun sectionLabel(title: String, subtitle: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(4), dp(2), dp(4), dp(10))
        addView(NitroUi.text(this@MainActivity, title, 10.5f, palette.soft, medium = true).apply {
            letterSpacing = 0.12f
        })
        addView(NitroUi.text(this@MainActivity, subtitle, 12f, palette.faint).apply {
            setPadding(0, dp(3), 0, 0)
        })
    }

    private fun bottomMargin() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = dp(10) }

    private fun actionCard(
        title: String,
        description: String,
        icon: NitroIcon,
        tint: Int,
        onClick: () -> Unit
    ): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = NitroUi.rippleWrap(
            NitroUi.glass(this@MainActivity, darkTheme, tint, 0.22f, 26, 0.98f),
            NitroUi.withAlpha(palette.ink, 40)
        )
        setPadding(dp(14), dp(13), dp(12), dp(12))
        isClickable = true
        isFocusable = true
        contentDescription = "$title. $description"
        setOnClickListener { onClick() }
        NitroMotion.press(this, scale = 0.95f)
        addView(FrameLayout(this@MainActivity).apply {
            background = NitroUi.solid(this@MainActivity, NitroUi.withAlpha(tint, 160), 15,
                NitroUi.withAlpha(Color.WHITE, 80))
            addView(NitroIconView(this@MainActivity).apply { this.icon = icon; this.tint = Color.WHITE },
                FrameLayout.LayoutParams(dp(23), dp(23), Gravity.CENTER))
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
        })
        addView(NitroUi.text(this@MainActivity, title, 15.5f, palette.ink, medium = true).apply {
            setPadding(0, dp(11), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        addView(NitroUi.text(this@MainActivity, description, 11.5f, palette.soft).apply {
            setPadding(0, dp(3), 0, 0)
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            setLineSpacing(dpF(1.5f), 1f)
        })
    }

    private fun roleCard(
        title: String,
        description: String,
        tint: Int,
        onButton: () -> Unit,
        statusView: (TextView) -> Unit,
        buttonView: (TextView) -> Unit
    ): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = NitroUi.glass(this@MainActivity, darkTheme, tint, 0.16f, 26, 0.95f)
            setPadding(dp(17), dp(14), dp(14), dp(14))
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(NitroUi.text(this, title, 16f, palette.ink, medium = true))
        val status = NitroUi.text(this, "", 11.5f, palette.soft, medium = true).apply {
            setPadding(0, dp(3), 0, 0)
        }
        texts.addView(status)
        row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val button = NitroUi.pillButton(this, darkTheme, palette, "Open", primary = false, tint = tint) {
            onButton()
        }
        row.addView(button, LinearLayout.LayoutParams(dp(124), dp(44)).apply { leftMargin = dp(8) })
        card.addView(row)
        card.addView(NitroUi.text(this, description, 12f, palette.soft).apply {
            setPadding(0, dp(8), 0, 0)
            setLineSpacing(dpF(2f), 1f)
        })
        statusView(status)
        buttonView(button)
        return card
    }

    private fun renderRoles() {
        val homeDefault = NitroHostControls.isDefaultHome(this)
        homeRoleText?.text = if (homeDefault) "Default Home · On" else "Default Home · Not set"
        homeRoleButton?.text = if (homeDefault) "Open Home" else "Set default"
        val dialerDefault = NitroHostControls.isDefaultDialer(this)
        dialerRoleText?.text = if (dialerDefault) "Default Phone · On" else "Default Phone · Not set"
        dialerRoleButton?.text = if (dialerDefault) "Open Phone" else "Set default"
    }

    private fun updateClock() {
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
        heroTime?.text = time
        heroDate?.text = date
    }

    @Deprecated("Activity result for role requests")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_ROLE) renderRoles()
    }

    override fun onResume() {
        super.onResume()
        if (!NitroSetupPreferences.isComplete(this)) return
        renderRoles()
        handler.removeCallbacks(clockTicker)
        handler.post(clockTicker)
    }

    override fun onPause() {
        handler.removeCallbacks(clockTicker)
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun safeStart(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure {
            Toast.makeText(this, "This device does not provide that destination.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val REQUEST_ROLE = 7001
    }
}
