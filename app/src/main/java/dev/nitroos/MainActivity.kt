package dev.nitroos

import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Nitro Environment preview.
 *
 * This is an app-hosted alternate device environment, not a replacement OS or
 * default-home launcher. System actions are delegated to the host platform.
 */
class MainActivity : Activity() {
    private val canvas get() = getColor(R.color.nitro_canvas)
    private val surface get() = getColor(R.color.nitro_surface)
    private val raised get() = getColor(R.color.nitro_surface_elevated)
    private val ink get() = getColor(R.color.nitro_text_primary)
    private val muted get() = getColor(R.color.nitro_text_secondary)
    private val accent get() = getColor(R.color.nitro_accent)
    private val accentOn get() = getColor(R.color.nitro_accent_on)
    private val line get() = getColor(R.color.nitro_outline_subtle)
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!NitroSetupPreferences.isComplete(this)) {
            startActivity(Intent(this, NitroOnboardingActivity::class.java))
            finish()
            return
        }
        window.statusBarColor = canvas
        window.navigationBarColor = canvas
        val nightMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (nightMode) 0 else (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
        renderEnvironment()
    }

    private fun renderEnvironment() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(canvas)
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(dp(22), dp(18), dp(22), dp(22))
            setBackgroundColor(canvas)
        }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(text("NITRO", 13, accent, true).apply { letterSpacing = 0.18f },
            LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("COMPANION", 10, muted, true))
        content.addView(top)

        content.addView(text("Your device,\norganised.", 31, ink, true).apply {
            setPadding(0, dp(28), 0, dp(9))
            letterSpacing = -0.035f
        })
        content.addView(text("NITRO Home, device insight and supported controls in one place.", 14, muted, false))

        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
        val identity = card().apply {
            setPadding(dp(19), dp(18), dp(19), dp(18))
            addView(text("YOUR SPACE  /  TODAY", 10, accent, true))
            addView(text(time, 48, ink, true).apply { setPadding(0, dp(8), 0, 0); letterSpacing = -0.04f })
            addView(text(date, 13, muted, false).apply { setPadding(0, dp(1), 0, dp(14)) })
            addView(text("A calm starting point. Your apps and device remain exactly where they are.", 12, muted, false))
        }
        content.addView(identity, bottom())

        content.addView(section("YOUR ENVIRONMENT", "Independent surfaces. Real host actions."))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(actionCard("Control room", "Network, display and sound", "Open host settings") { openControls() },
            LinearLayout.LayoutParams(0, dp(132), 1f).apply { rightMargin = dp(7) })
        controls.addView(actionCard("App space", "Find and open installed apps", "Browse apps") { openAppSpace() },
            LinearLayout.LayoutParams(0, dp(132), 1f).apply { leftMargin = dp(7) })
        content.addView(controls, bottom())

        val home = card().apply {
            addView(text("NITRO HOME", 10, accent, true))
            addView(text("Make NITRO your home screen.", 18, ink, true).apply { setPadding(0, dp(8), 0, dp(6)) })
            addView(text("A One UI-inspired home and app library, with search, categories and pinned apps.", 12, muted, false).apply { setPadding(0, 0, 0, dp(12)) })
            addView(button("Open NITRO Home", true) { safeStart(Intent(this@MainActivity, NitroHomeActivity::class.java)) })
            addView(button("Set as default Home app", false) { requestHomeRole() })
        }
        content.addView(home, bottom())

        val personal = actionCard("Personalisation", "Set the tone of your Nitro space. More appearance controls will arrive in a later build.", "Preview options") {
            showPersonalisation()
        }
        content.addView(personal, bottom())

        val connection = card().apply {
            addView(text("BUILT AROUND YOUR DEVICE", 10, accent, true))
            addView(text("Nitro does not replace your system software.", 18, ink, true).apply { setPadding(0, dp(8), 0, dp(6)) })
            addView(text("Protected system functions stay with your device. Nitro opens supported settings and apps through normal system permissions.", 12, muted, false))
            addView(button("Device settings", false) { safeStart(Intent(Settings.ACTION_SETTINGS)) })
        }
        content.addView(connection, bottom())

        content.addView(text("NITRO COMPANION  •  IN DEVELOPMENT", 10, muted, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        })
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(bottomBar(), LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun requestHomeRole() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    if (roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                        openNitroHome()
                    } else {
                        startActivity(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    }
                    return
                }
            }
            safeStart(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Exception) {
            safeStart(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun openNitroHome() {
        safeStart(Intent(this, NitroHomeActivity::class.java))
    }

    private fun openControls() {
        val labels = arrayOf("Internet and Wi-Fi", "Bluetooth", "Display", "Sound", "All device settings")
        val intents = arrayOf(
            Intent(Settings.ACTION_WIFI_SETTINGS),
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SOUND_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        AlertDialog.Builder(this)
            .setTitle("Control room")
            .setMessage("These controls open the real settings provided by your device. Nitro does not show simulated system switches.")
            .setItems(labels) { _, which -> safeStart(intents[which]) }
            .setNegativeButton("Close", null)
            .show()
    }

    private data class AppItem(val label: String, val packageName: String, val launchIntent: Intent)

    private fun openAppSpace() {
        val apps = runCatching {
            packageManager.getInstalledApplications(0)
                .mapNotNull { info ->
                    val launch = packageManager.getLaunchIntentForPackage(info.packageName) ?: return@mapNotNull null
                    val name = runCatching { packageManager.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)
                    AppItem(name, info.packageName, launch)
                }
                .filter { it.packageName != packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
        }.getOrDefault(emptyList())

        if (apps.isEmpty()) {
            AlertDialog.Builder(this).setTitle("App space")
                .setMessage("No launchable apps were found. Check app visibility permissions on your device.")
                .setPositiveButton("Close", null).show()
            return
        }

        val search = EditText(this).apply {
            hint = "Search installed apps"
            setSingleLine(true)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val listScroll = ScrollView(this).apply { addView(list) }
        val dialogBody = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), 0, dp(20), dp(8))
            addView(search)
            addView(listScroll, LinearLayout.LayoutParams(-1, dp(390)))
        }
        val dialog = AlertDialog.Builder(this).setTitle("App space")
            .setView(dialogBody)
            .setNegativeButton("Close", null)
            .create()

        fun draw(query: String) {
            list.removeAllViews()
            val filtered = apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }
            if (filtered.isEmpty()) {
                list.addView(text("No matching apps.", 13, muted, false).apply { setPadding(0, dp(18), 0, dp(18)) })
            }
            filtered.forEach { app ->
                val row = TextView(this).apply {
                    text = app.label
                    textSize = 15f
                    setTextColor(ink)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), 0, dp(10), 0)
                    minHeight = dp(50)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        dialog.dismiss()
                        safeStart(app.launchIntent)
                    }
                }
                list.addView(row)
                list.addView(View(this).apply { setBackgroundColor(line) }, LinearLayout.LayoutParams(-1, dp(1)))
            }
        }
        draw("")
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { draw(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        dialog.show()
    }

    private fun showPersonalisation() {
        val choices = arrayOf("Warm neutral", "Cool slate", "High contrast")
        AlertDialog.Builder(this)
            .setTitle("Personalisation")
            .setMessage("This preview uses one temporary visual theme. Theme switching and wallpaper-aware materials are planned for the design-system pass.")
            .setItems(choices) { _, which ->
                val message = when (which) {
                    0 -> "Warm neutral is the active preview direction."
                    1 -> "Cool slate is recorded as a future theme direction."
                    else -> "High contrast is recorded as an accessibility direction."
                }
                AlertDialog.Builder(this).setMessage(message).setPositiveButton("OK", null).show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun bottomBar() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(14), dp(10), dp(14), dp(10))
        setBackgroundColor(surface)
        addView(button("Environment", true) { renderEnvironment() }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(5) })
        addView(button("Controls", false) { openControls() }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(5); rightMargin = dp(5) })
        addView(button("Apps", false) { openAppSpace() }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(5) })
    }

    private fun actionCard(title: String, description: String, actionLabel: String, action: () -> Unit) =
        card().apply {
            addView(text(title, 17, ink, true))
            addView(text(description, 12, muted, false).apply {
                setPadding(0, dp(7), 0, dp(12))
            })
            addView(text(actionLabel + "  →", 12, accent, true).apply {
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
            })
        }

    private fun section(title: String, subtitle: String): View {
        val group = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        group.addView(text(title, 10, accent, true))
        group.addView(text(subtitle, 12, muted, false).apply { setPadding(0, dp(4), 0, dp(10)) })
        return group
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = shape(surface, 19)
        elevation = dp(1).toFloat()
    }

    private fun button(label: String, primary: Boolean, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 13f
        setTextColor(if (primary) accentOn else ink)
        background = shape(if (primary) accent else raised, 13)
        minHeight = dp(44)
        stateListAnimator = null
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), line)
    }

    private fun bottom() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) }

    private fun safeStart(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure {
            AlertDialog.Builder(this)
                .setMessage("This device does not provide that destination.")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
