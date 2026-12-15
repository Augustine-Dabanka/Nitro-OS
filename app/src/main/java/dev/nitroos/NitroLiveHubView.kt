package dev.nitroos

import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.provider.Settings.Secure
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/**
 * Native Nitro Live Hub surface for in-launcher activities.
 *
 * Includes a locally persisted countdown and opt-in controls for Android media sessions.
 * Third-party media sessions require the user's explicit notification-listener approval.
 * This view never reads notification text or message contents.
 */
class NitroLiveHubView(context: Context) : LinearLayout(context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("nitro_live_hub", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private val listenerComponent = ComponentName(context, NitroMediaSessionListener::class.java)
    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)

    private val compactLabel: TextView
    private val expandedPanel: LinearLayout
    private val mediaStatus: TextView
    private val mediaTitle: TextView
    private val mediaSubtitle: TextView
    private val mediaControls: LinearLayout
    private val connectMediaButton: TextView
    private val manageAccessButton: TextView
    private val playPauseButton: TextView
    private val previousButton: TextView
    private val nextButton: TextView
    private lateinit var activityToggleButton: TextView
    private lateinit var activityCardsContainer: LinearLayout
    private val activityObserver: () -> Unit = { handler.post { if (attached) refreshActivityCards() } }

    private var expanded = false
    private var attached = false
    private var listeningForSessions = false
    private var currentController: MediaController? = null

    private val ink = context.getColor(R.color.nitro_text_primary)
    private val muted = context.getColor(R.color.nitro_text_secondary)
    private val accent = context.getColor(R.color.nitro_accent)
    private val surface = context.getColor(R.color.nitro_surface)
    private val outline = context.getColor(R.color.nitro_outline_subtle)

    private val ticker = object : Runnable {
        override fun run() {
            refreshTimerState()
            if (attached && expiryTime() > System.currentTimeMillis()) {
                handler.postDelayed(this, 1_000L)
            }
        }
    }

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        updateSelectedController(controllers.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            renderCurrentMedia()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            renderCurrentMedia()
        }

    }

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
            contentDescription = "Nitro Live Hub"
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

        expandedPanel.addView(sectionTitle("Quick timer"))
        expandedPanel.addView(helperText("Start a countdown without leaving your home screen."))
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

        val mediaDivider = View(context).apply {
            setBackgroundColor(withAlpha(outline, 190))
        }
        expandedPanel.addView(mediaDivider, LayoutParams(LayoutParams.MATCH_PARENT, dp(1)).apply {
            topMargin = dp(10)
            bottomMargin = dp(11)
        })
        expandedPanel.addView(sectionTitle("Media activity"))
        mediaStatus = helperText("Media controls are disconnected.")
        expandedPanel.addView(mediaStatus)

        mediaTitle = TextView(context).apply {
            text = "Nothing playing"
            textSize = 13f
            setTextColor(ink)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(2))
            maxLines = 1
        }
        expandedPanel.addView(mediaTitle)

        mediaSubtitle = helperText("Connect media to show playback here.")
        expandedPanel.addView(mediaSubtitle)

        mediaControls = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
        }
        previousButton = actionChip("Previous") {
            runCatching { currentController?.transportControls?.skipToPrevious() }
        }
        playPauseButton = actionChip("Play") {
            val controller = currentController ?: return@actionChip
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            runCatching {
                if (playing) controller.transportControls.pause()
                else controller.transportControls.play()
            }
        }
        nextButton = actionChip("Next") {
            runCatching { currentController?.transportControls?.skipToNext() }
        }
        mediaControls.addView(previousButton, LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(7) })
        mediaControls.addView(playPauseButton, LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(7) })
        mediaControls.addView(nextButton, LayoutParams(0, dp(36), 1f))
        expandedPanel.addView(mediaControls, LayoutParams(LayoutParams.MATCH_PARENT, dp(36)).apply {
            topMargin = dp(9)
        })

        val mediaActions = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        connectMediaButton = actionChip("Connect media") { onMediaConnectionAction() }
        manageAccessButton = actionChip("Manage access") { openNotificationAccessSettings() }
        mediaActions.addView(connectMediaButton, LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(7) })
        mediaActions.addView(manageAccessButton, LayoutParams(0, dp(36), 1f))
        expandedPanel.addView(mediaActions, LayoutParams(LayoutParams.MATCH_PARENT, dp(36)).apply {
            topMargin = dp(10)
        })
        expandedPanel.addView(helperText(
            "Media access is optional. Android groups third-party media-session access with notification-listener access. Nitro uses media-session details and playback controls only; it does not read notification text or message contents."
        ).apply { setPadding(0, dp(8), 0, 0) })

        val activityDivider = View(context).apply { setBackgroundColor(withAlpha(outline, 190)) }
        expandedPanel.addView(activityDivider, LayoutParams(LayoutParams.MATCH_PARENT, dp(1)).apply {
            topMargin = dp(10)
            bottomMargin = dp(11)
        })
        expandedPanel.addView(sectionTitle("Ongoing activities"))
        activityToggleButton = actionChip("Enable activity cards") { onActivityCardsAction() }
        expandedPanel.addView(activityToggleButton, LayoutParams(LayoutParams.MATCH_PARENT, dp(36)))
        expandedPanel.addView(helperText(
            "Optional, on-device activity cards for supported ongoing notifications. Nitro reads only the app name and activity category — never notification titles, previews, message text or images."
        ).apply { setPadding(0, dp(7), 0, dp(7)) })
        activityCardsContainer = LinearLayout(context).apply { orientation = VERTICAL }
        expandedPanel.addView(activityCardsContainer)

        addView(expandedPanel) Android groups third-party media-session access with notification-listener access. Nitro uses media-session details and playback controls only; it does not read notification text or message contents."
        ).apply { setPadding(0, dp(8), 0, 0) })

        addView(expandedPanel)

        setOnClickListener {
            expanded = !expanded
            expandedPanel.visibility = if (expanded) View.VISIBLE else View.GONE
            contentDescription = if (expanded) "Collapse Nitro Live Hub" else "Expand Nitro Live Hub"
            if (expanded) refreshMedia()
        }
        refreshTimerState()
        refreshMediaUi()
        refreshActivityCards()
    }

    /** Refresh this surface after returning from Android's notification access settings. */
    fun refreshMedia() {
        if (!attached) {
            refreshMediaUi()
            return
        }
        if (!hasNotificationListenerAccess()) {
            stopSessionUpdates()
            NitroOngoingActivityStore.clear()
            mediaStatus.text = "Android access is not enabled."
            mediaTitle.text = "Media is disconnected"
            mediaSubtitle.text = "Connect only if you want media controls in Nitro."
            refreshMediaUi()
            refreshActivityCards()
            return
        }
        if (!prefs.getBoolean(KEY_MEDIA_ENABLED, false)) {
            stopSessionUpdates()
            mediaStatus.text = "Android access is available; Nitro media is paused."
            mediaTitle.text = "Media controls are paused"
            mediaSubtitle.text = "Enable the integration when you want to use it."
            refreshMediaUi()
            return
        }

        try {
            if (!listeningForSessions) {
                sessionManager.addOnActiveSessionsChangedListener(sessionListener, listenerComponent, handler)
                listeningForSessions = true
            }
            updateSelectedController(sessionManager.getActiveSessions(listenerComponent))
        } catch (_: SecurityException) {
            stopSessionUpdates()
            mediaStatus.text = "Waiting for Android to connect media access."
            mediaTitle.text = "Media is not available yet"
            mediaSubtitle.text = "Return to Nitro after Android finishes enabling access."
        } catch (_: RuntimeException) {
            stopSessionUpdates()
            mediaStatus.text = "Media sessions are unavailable on this device."
            mediaTitle.text = "No media connection"
            mediaSubtitle.text = "You can continue using the timer without media access."
        }
        refreshMediaUi()
        refreshActivityCards()
    }

    private fun onMediaConnectionAction() {
        if (!hasNotificationListenerAccess()) {
            AlertDialog.Builder(context)
                .setTitle("Connect media activity")
                .setMessage(
                    "Android requires notification-listener access before Nitro can see media sessions from other apps. This is a broad Android permission. Nitro will use the media-session API for playback title, artist, app and playback controls; it will not inspect notification text or message contents. You can revoke access in Android Settings at any time."
                )
                .setNegativeButton("Not now", null)
                .setPositiveButton("Open Android settings") { _, _ -> openNotificationAccessSettings() }
                .show()
            return
        }
        val enabled = prefs.getBoolean(KEY_MEDIA_ENABLED, false)
        prefs.edit().putBoolean(KEY_MEDIA_ENABLED, !enabled).apply()
        if (enabled) stopSessionUpdates()
        refreshMedia()
    }

    private fun onActivityCardsAction() {
        if (!hasNotificationListenerAccess()) {
            AlertDialog.Builder(context)
                .setTitle("Enable ongoing activity cards")
                .setMessage(
                    "Android requires notification-listener access. Nitro will use only the app name and the notification's activity category for supported ongoing activities. It will not read titles, previews, message text, images or notification actions. Activity data stays in memory and is cleared when the activity ends or you switch this feature off."
                )
                .setNegativeButton("Not now", null)
                .setPositiveButton("Open Android settings") { _, _ -> openNotificationAccessSettings() }
                .show()
            return
        }
        val enabled = prefs.getBoolean(KEY_ACTIVITY_CARDS_ENABLED, false)
        prefs.edit().putBoolean(KEY_ACTIVITY_CARDS_ENABLED, !enabled).apply()
        if (enabled) NitroOngoingActivityStore.clear()
        NitroMediaSessionListener.requestRefresh(context)
        refreshActivityCards()
    }

    private fun refreshActivityCards() {
        if (!::activityToggleButton.isInitialized || !::activityCardsContainer.isInitialized) return
        val enabled = prefs.getBoolean(KEY_ACTIVITY_CARDS_ENABLED, false) && hasNotificationListenerAccess()
        activityToggleButton.text = if (enabled) "Pause activity cards" else "Enable activity cards"
        activityCardsContainer.removeAllViews()
        if (!enabled) {
            NitroOngoingActivityStore.clear()
            activityCardsContainer.addView(helperText("Activity cards are off. Your media controls and timer work independently."))
            return
        }
        val cards = NitroOngoingActivityStore.snapshot().take(6)
        if (cards.isEmpty()) {
            activityCardsContainer.addView(helperText("No supported ongoing activities right now. Cards appear when a supported app starts an activity."))
            return
        }
        cards.forEach { card ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(withAlpha(surface, 225))
                    setStroke(dp(1), withAlpha(outline, 170))
                }
                setPadding(dp(11), dp(9), dp(11), dp(9))
            }
            row.addView(TextView(context).apply {
                text = card.appName
                textSize = 12f
                setTextColor(ink)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                maxLines = 1
            }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(context).apply {
                text = card.categoryLabel
                textSize = 10f
                setTextColor(muted)
                gravity = Gravity.END
            })
            activityCardsContainer.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            })
        }
    }

    private fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    private fun hasNotificationListenerAccess(): Boolean {
        val enabled = Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == listenerComponent }
    }

    private fun onMediaAccessChanged() {
        if (!prefs.getBoolean(KEY_MEDIA_ENABLED, false)) return
        refreshMedia()
    }

    private fun updateSelectedController(controllers: List<MediaController>) {
        val selected = controllers.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING ||
                state == PlaybackState.STATE_CONNECTING
        } ?: controllers.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_PAUSED
        }
        if (currentController?.sessionToken != selected?.sessionToken) {
            detachController()
            currentController = selected
            runCatching { selected?.registerCallback(controllerCallback, handler) }
        }
        renderCurrentMedia()
    }

    private fun renderCurrentMedia() {
        val controller = currentController
        if (controller == null) {
            mediaStatus.text = "No active media session."
            mediaTitle.text = "Nothing playing"
            mediaSubtitle.text = "Start audio or video in another app."
            mediaControls.visibility = View.GONE
            refreshCompactLabel()
            return
        }

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "Untitled media"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?: "Media session"
        val appName = runCatching {
            context.packageManager.getApplicationLabel(
                context.packageManager.getApplicationInfo(controller.packageName, 0)
            ).toString()
        }.getOrDefault(controller.packageName)

        mediaStatus.text = if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
            "Playing now"
        } else {
            "Media session available"
        }
        mediaTitle.text = title
        mediaSubtitle.text = "$artist  ·  $appName"
        mediaControls.visibility = View.VISIBLE

        val state = controller.playbackState
        val actions = state?.actions ?: 0L
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING
        playPauseButton.text = if (isPlaying) "Pause" else "Play"
        playPauseButton.isEnabled = if (isPlaying) {
            actions and PlaybackState.ACTION_PAUSE != 0L ||
                actions and PlaybackState.ACTION_PLAY_PAUSE != 0L
        } else {
            actions and PlaybackState.ACTION_PLAY != 0L ||
                actions and PlaybackState.ACTION_PLAY_PAUSE != 0L
        }
        previousButton.isEnabled = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L
        nextButton.isEnabled = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L
        refreshCompactLabel()
    }

    private fun refreshMediaUi() {
        val access = hasNotificationListenerAccess()
        val enabled = prefs.getBoolean(KEY_MEDIA_ENABLED, false)
        connectMediaButton.text = when {
            !access -> "Connect media"
            enabled -> "Pause media"
            else -> "Enable media"
        }
        manageAccessButton.visibility = if (access) View.VISIBLE else View.GONE
        if (!access) {
            mediaControls.visibility = View.GONE
        } else if (!enabled) {
            mediaControls.visibility = View.GONE
        }
        refreshCompactLabel()
    }

    private fun stopSessionUpdates() {
        if (listeningForSessions) {
            runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionListener) }
            listeningForSessions = false
        }
        detachController()
    }

    private fun detachController() {
        currentController?.let { controller ->
            runCatching { controller.unregisterCallback(controllerCallback) }
        }
        currentController = null
        mediaControls.visibility = View.GONE
    }

    private fun startTimer(minutes: Int) {
        prefs.edit().putLong(KEY_EXPIRY, System.currentTimeMillis() + minutes * 60_000L).apply()
        expanded = true
        expandedPanel.visibility = View.VISIBLE
        refreshTimerState()
        refreshMedia()
        scheduleTicker()
    }

    private fun stopTimer() {
        prefs.edit().remove(KEY_EXPIRY).apply()
        refreshTimerState()
        handler.removeCallbacks(ticker)
    }

    private fun refreshTimerState() {
        val expiry = expiryTime()
        if (expiry > 0L && expiry <= System.currentTimeMillis()) {
            prefs.edit().remove(KEY_EXPIRY).apply()
        }
        val activeExpiry = expiryTime()
        val active = activeExpiry > System.currentTimeMillis()
        val stopRow = expandedPanel.findViewWithTag<LinearLayout>("stop_row")
        stopRow?.visibility = if (active) View.VISIBLE else View.GONE
        refreshCompactLabel()
        contentDescription = if (active) {
            "Nitro Live Hub, timer ${formatRemaining(activeExpiry - System.currentTimeMillis())}"
        } else {
            "Nitro Live Hub"
        }
    }

    private fun refreshCompactLabel() {
        val expiry = expiryTime()
        val timerActive = expiry > System.currentTimeMillis()
        val mediaActive = prefs.getBoolean(KEY_MEDIA_ENABLED, false) &&
            currentController?.playbackState?.state == PlaybackState.STATE_PLAYING
        compactLabel.text = when {
            timerActive -> "NITRO LIVE  ·  TIMER  ${formatRemaining(expiry - System.currentTimeMillis())}"
            mediaActive -> "NITRO LIVE  ·  MEDIA PLAYING"
            else -> "NITRO LIVE  ·  READY"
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
        NitroOngoingActivityStore.addObserver(activityObserver)
        refreshTimerState()
        refreshMedia()
        if (prefs.getBoolean(KEY_ACTIVITY_CARDS_ENABLED, false)) {
            NitroMediaSessionListener.requestRefresh(context)
        }
        refreshActivityCards()
        scheduleTicker()
    }

    override fun onDetachedFromWindow() {
        attached = false
        NitroOngoingActivityStore.removeObserver(activityObserver)
        handler.removeCallbacks(ticker)
        stopSessionUpdates()
        super.onDetachedFromWindow()
    }

    private fun expiryTime() = prefs.getLong(KEY_EXPIRY, 0L)

    private fun formatRemaining(milliseconds: Long): String {
        val totalSeconds = (milliseconds.coerceAtLeast(0L) + 999L) / 1_000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun sectionTitle(title: String) = TextView(context).apply {
        text = title
        textSize = 13f
        setTextColor(ink)
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }

    private fun helperText(value: String) = TextView(context).apply {
        text = value
        textSize = 11f
        setTextColor(muted)
        setPadding(0, dp(3), 0, dp(10))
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
        private const val KEY_MEDIA_ENABLED = "media_integration_enabled"
        private const val KEY_ACTIVITY_CARDS_ENABLED = "ongoing_activity_cards_enabled"
    }
}
