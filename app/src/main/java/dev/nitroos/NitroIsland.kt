package dev.nitroos

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/** Pages inside the live island. Swipe sideways or pinch to move between them. */
enum class IslandPage(val title: String) {
    NOW("LIVE NOW"),
    WEATHER("LIVE WEATHER"),
    POWER("POWER"),
    TIMER("STOPWATCH"),
    PORTAL("MAGIC PORTAL")
}

/** Host actions the island can trigger. Every one is wired to a real feature. */
class NitroIslandCallbacks {
    var weather: () -> WeatherSnapshot? = { null }
    var onChooseCity: () -> Unit = {}
    var onOpenControls: () -> Unit = {}
    var onOpenSettings: () -> Unit = {}
    var onOpenLibrary: () -> Unit = {}
    var onOpenWidgetEditor: () -> Unit = {}
    var onOpenDialer: () -> Unit = {}
    var onOpenBatterySettings: () -> Unit = {}
}

/** Controller that owns one island view attached to an activity's overlay host. */
class NitroIsland(
    private val activity: NitroBaseActivity,
    private val host: ViewGroup,
    dark: Boolean,
    palette: NitroPalette
) {
    val callbacks = NitroIslandCallbacks()
    private val view = NitroIslandView(activity, dark, palette, callbacks)

    fun install() {
        if (view.parent == null) {
            host.addView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
    }

    fun refresh() = view.refreshAll()
    fun setActive(active: Boolean) = view.setActive(active)
    fun collapseIfExpanded(): Boolean = view.collapseIfExpanded()
    fun destroy() {
        view.setActive(false)
        (view.parent as? ViewGroup)?.removeView(view)
    }
}

/**
 * Apple-style Dynamic Island / Honor Magic Capsule hybrid built from scratch on
 * Android views. It contracts to a live pill, springs open into five pages, can be
 * dragged sideways, pinched, tapped, and swiped through. Everything it reports is
 * real device data (clock, Open-Meteo forecast, battery, stopwatch).
 */
class NitroIslandView(
    context: Context,
    private val dark: Boolean,
    internal val palette: NitroPalette,
    val callbacks: NitroIslandCallbacks
) : FrameLayout(context) {

    internal val card: FrameLayout
    internal val cardBg: GradientDrawable
    internal val pageHost: FrameLayout
    internal val pageLabel: TextView
    internal val hintText: TextView
    internal var pageRefs: IslandPageRefs? = null
    internal var batteryPct: Int = -1
    internal var batteryCharging: Boolean = false
    internal var batteryStatusText: String = "Battery status unavailable"
    internal var batteryDetail: String = ""
    internal var batteryReadAt: Long = 0L

    private val pageDots: LinearLayout
    private val dotIndicators = mutableListOf<View>()
    private val collapsedRow: FrameLayout
    private val expandedContent: LinearLayout
    private val timeText: TextView
    private val rightText: TextView
    private val dot: View

    private val collapsedW = dp(132)
    private val collapsedH = dp(36)
    private var expandedW = dp(388)
    private val expandedH = dp(270)
    private var progress = 0f
    private var targetExpanded = false
    private var animator: ValueAnimator? = null
    private var pageIndex = 0
    internal var activePage: IslandPage = IslandPage.NOW
        private set

    private var insetTop = 0
    private var active = true
    private var attached = false
    private var dotPulse: ValueAnimator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val density = resources.displayMetrics.density
    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            if (detector.scaleFactor > 1.12f && !targetExpanded) setExpanded(true)
            else if (detector.scaleFactor < 0.9f && targetExpanded) setExpanded(false)
            return true
        }
    })

    // Drag state
    private var downRawX = 0f
    private var downRawY = 0f
    private var downTime = 0L
    private var moved = false
    private var ignoringGesture = false
    private var lastTickMinute = -1L
    private var lastRightText = ""

    private val ticker = object : Runnable {
        override fun run() {
            if (!attached || !active) return
            tickLive()
            handler.postDelayed(this, 100L)
        }
    }

    init {
        isClickable = false
        isFocusable = false
        clipChildren = false
        setWillNotDraw(true)
        expandedW = min(resources.displayMetrics.widthPixels - dp(28), dp(404))

        cardBg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(NitroUi.rgb(24, 26, 38), NitroUi.rgb(7, 8, 13))
        ).apply {
            cornerRadius = dpF(22f)
            setStroke(dp(1), NitroUi.withAlpha(palette.accent, 110))
        }
        card = FrameLayout(context).apply {
            background = cardBg
            clipToOutline = true
            elevation = dpF(20f)
            isClickable = true
            contentDescription = "NITRO Live Island"
            setOnTouchListener { _, event -> handleTouch(event) }
        }
        addView(card, LayoutParams(collapsedW, collapsedH).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            topMargin = dp(6)
        })

        // Collapsed pill
        collapsedRow = FrameLayout(context).apply {
            setPadding(dp(15), 0, dp(15), 0)
        }
        timeText = NitroUi.text(context, "--:--", 13f, Color.WHITE, medium = true).apply {
            gravity = Gravity.CENTER_VERTICAL
            includeFontPadding = false
        }
        collapsedRow.addView(timeText, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT).apply {
            gravity = Gravity.START
        })
        val dotWrap = FrameLayout(context)
        dot = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.accent)
                setStroke(dp(1), NitroUi.argb(170, 255, 255, 255))
            }
        }
        dotWrap.addView(dot, LayoutParams(dp(8), dp(8), Gravity.CENTER))
        collapsedRow.addView(dotWrap, LayoutParams(dp(18), LayoutParams.MATCH_PARENT, Gravity.CENTER))
        rightText = NitroUi.text(context, "", 12.5f, NitroUi.argb(214, 255, 255, 255), medium = true).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            includeFontPadding = false
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        collapsedRow.addView(rightText, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT).apply {
            gravity = Gravity.END
        })
        card.addView(collapsedRow, LayoutParams(LayoutParams.MATCH_PARENT, collapsedH, Gravity.TOP))

        // Expanded sheet
        expandedContent = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(13), dp(18), dp(12))
            alpha = 0f
            visibility = View.INVISIBLE
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        pageLabel = NitroUi.text(context, IslandPage.NOW.title, 11.5f, NitroAccents.onDark(palette.accent), medium = true).apply {
            letterSpacing = 0.14f
            includeFontPadding = false
        }
        header.addView(pageLabel, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        pageDots = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        repeat(IslandPage.values().size) { index ->
            val indicator = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(NitroUi.argb(60, 255, 255, 255))
                }
            }
            dotIndicators.add(indicator)
            pageDots.addView(indicator, LinearLayout.LayoutParams(dp(6), dp(6)).apply {
                leftMargin = dp(3); rightMargin = dp(3)
            })
            indicator.setOnClickListener {
                NitroMotion.haptic(card)
                animatePageTo(index)
            }
        }
        header.addView(pageDots, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(28)))
        val close = FrameLayout(context).apply {
            background = NitroUi.rippleWrap(
                NitroUi.solid(context, NitroUi.argb(34, 255, 255, 255), 15, NitroUi.argb(40, 255, 255, 255)),
                NitroUi.argb(64, 255, 255, 255)
            )
            contentDescription = "Close live island"
            isClickable = true
            isFocusable = true
            setOnClickListener {
                NitroMotion.haptic(it)
                setExpanded(false)
            }
            addView(NitroIconView(context).apply {
                icon = NitroIcon.CLOSE
                tint = Color.WHITE
            }, LayoutParams(dp(12), dp(12), Gravity.CENTER))
        }
        NitroMotion.press(close, scale = 0.88f, haptic = false)
        header.addView(close, LinearLayout.LayoutParams(dp(30), dp(30)).apply { leftMargin = dp(6) })
        expandedContent.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(30)))

        pageHost = FrameLayout(context)
        expandedContent.addView(pageHost, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(194)).apply {
            topMargin = dp(2)
        })
        hintText = NitroUi.text(
            context,
            "Swipe to switch  ·  Pinch to resize  ·  Tap to close",
            10f, NitroUi.argb(120, 255, 255, 255), gravity = Gravity.CENTER
        ).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            letterSpacing = 0.03f
            includeFontPadding = false
        }
        expandedContent.addView(hintText, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(18)).apply {
            topMargin = dp(2)
        })
        card.addView(expandedContent, LayoutParams(LayoutParams.MATCH_PARENT, expandedH, Gravity.TOP))

        updateIndicators()
        applyProgress(0f)
    }

    internal fun dp(value: Int): Int = (value * density).toInt()
    internal fun dpF(value: Float): Float = value * density

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    fun setActive(value: Boolean) {
        active = value
        handler.removeCallbacks(ticker)
        if (active && attached) {
            tickLive()
            handler.postDelayed(ticker, 100L)
        }
    }

    fun refreshAll() {
        refreshCollapsed(force = true)
        if (targetExpanded) buildCurrentPage()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        card.alpha = 0f
        card.translationY = -dpF(26f)
        card.animate().alpha(1f).translationY(0f).setStartDelay(120L).setDuration(540L)
            .setInterpolator(NitroMotion.EASE_OUT).start()
        dotPulse = ValueAnimator.ofFloat(0.38f, 1f).apply {
            duration = 1000L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            addUpdateListener { dot.alpha = it.animatedValue as Float }
            start()
        }
        refreshCollapsed(force = true)
        if (active) {
            handler.removeCallbacks(ticker)
            handler.post(ticker)
        }
    }

    override fun onDetachedFromWindow() {
        attached = false
        handler.removeCallbacks(ticker)
        dotPulse?.cancel()
        dotPulse = null
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0) {
            expandedW = min(w - dp(28), dp(404))
            if (progress > 0f) applyProgress(progress)
        }
    }

    // -------------------------------------------------------------------------
    // Expand / collapse and pages
    // -------------------------------------------------------------------------

    private fun applyProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        val lp = card.layoutParams
        lp.width = (collapsedW + (expandedW - collapsedW) * progress).roundToInt()
        lp.height = (collapsedH + (expandedH - collapsedH) * progress).roundToInt()
        card.layoutParams = lp
        cardBg.cornerRadius = dpF(22f + 12f * progress)
        collapsedRow.alpha = (1f - progress * 1.9f).coerceIn(0f, 1f)
        expandedContent.visibility = if (progress > 0.5f) View.VISIBLE else View.INVISIBLE
        expandedContent.alpha = ((progress - 0.34f) / 0.66f).coerceIn(0f, 1f)
        expandedContent.translationY = (1f - progress) * dpF(10f)
    }

    internal fun collapseIfExpanded(): Boolean {
        if (!targetExpanded) return false
        setExpanded(false)
        return true
    }

    internal fun setExpanded(expand: Boolean, silent: Boolean = false) {
        if (targetExpanded == expand && animator == null) return
        targetExpanded = expand
        if (!silent) NitroMotion.haptic(card)
        val old = animator
        animator = null
        old?.cancel()
        val start = progress
        if (expand) buildCurrentPage()
        animator = ValueAnimator.ofFloat(start, if (expand) 1f else 0f).apply {
            duration = if (expand) 440L else 290L
            interpolator = if (expand) NitroMotion.EASE_OUT else NitroMotion.EASE_IN_OUT
            addUpdateListener { applyProgress(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (animator !== animation) return
                    animator = null
                    applyProgress(if (targetExpanded) 1f else 0f)
                    if (targetExpanded) {
                        tickOpenPage()
                    }
                }
            })
        }
        animator?.start()
    }

    private fun animatePageTo(index: Int) {
        val count = IslandPage.values().size
        val target = ((index % count) + count) % count
        if (target == pageIndex) return
        val dir = if ((pageIndex + 1) % count == target) 1 else -1
        pageIndex = target
        activePage = IslandPage.values()[pageIndex]
        pageLabel.text = activePage.title
        pageLabel.setTextColor(if (activePage == IslandPage.PORTAL) NitroUi.rgb(255, 196, 120) else NitroAccents.onDark(palette.accent))
        updateIndicators()
        refreshCollapsed(force = true)
        if (targetExpanded) {
            pageHost.animate().cancel()
            pageHost.animate().alpha(0f).translationX(-dir * dpF(24f)).setDuration(95L)
                .withEndAction {
                    buildCurrentPage()
                    pageHost.alpha = 0f
                    pageHost.translationX = dir * dpF(28f)
                    pageHost.animate().alpha(1f).translationX(0f).setDuration(300L)
                        .setInterpolator(NitroMotion.EASE_OUT).start()
                }.start()
        } else {
            NitroMotion.pulse(card)
        }
    }

    private fun updateIndicators() {
        dotIndicators.forEachIndexed { index, indicator ->
            val selected = index == pageIndex
            (indicator.background as? GradientDrawable)?.setColor(
                if (selected) NitroAccents.onDark(palette.accent) else NitroUi.argb(56, 255, 255, 255)
            )
            val lp = indicator.layoutParams as LinearLayout.LayoutParams
            lp.width = dp(if (selected) 16 else 6)
            lp.height = dp(6)
            indicator.layoutParams = lp
        }
    }

    private fun buildCurrentPage() {
        buildIslandPage(activePage)
    }

    private fun refreshCollapsed(force: Boolean = false) {
        val now = System.currentTimeMillis()
        val minute = now / 60000L
        if (force || minute != lastTickMinute || timeText.text.isNullOrEmpty() || timeText.text == "--:--") {
            lastTickMinute = minute
            timeText.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
        }
        refreshBattery()
        val right = when (activePage) {
            IslandPage.NOW -> SimpleDateFormat("EEE d", Locale.getDefault()).format(Date(now))
            IslandPage.WEATHER -> callbacks.weather()?.let { WeatherCodes.temperature(it.temperatureC) } ?: "Weather"
            IslandPage.POWER -> if (batteryPct >= 0) "$batteryPct%" else "--"
            IslandPage.TIMER -> if (NitroStopwatch.running || NitroStopwatch.accumulated() >= 1000L) NitroStopwatch.short() else "Timer"
            IslandPage.PORTAL -> "Portal"
        }
        if (force || right != lastRightText) {
            lastRightText = right
            rightText.text = right
        }
        val accent = when (activePage) {
            IslandPage.NOW -> palette.accent
            IslandPage.WEATHER -> NitroTints.weather
            IslandPage.POWER -> if (batteryPct in 0..20) NitroTints.flashlight else NitroTints.battery
            IslandPage.TIMER -> palette.accentSecond
            IslandPage.PORTAL -> NitroUi.rgb(255, 178, 104)
        }
        (dot.background as? GradientDrawable)?.setColor(accent)
        card.contentDescription = "NITRO Live Island. ${timeText.text}, $right. ${activePage.title}. Tap to ${if (targetExpanded) "close" else "expand"}."
    }

    private fun tickLive() {
        refreshCollapsed()
        tickOpenPage()
    }

    // -------------------------------------------------------------------------
    // Touch: tap, drag, swipe and pinch
    // -------------------------------------------------------------------------

    private fun settleTranslation() {
        card.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(420L).setInterpolator(NitroMotion.SPRING).start()
    }

    private fun handleTouch(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        if (scaleDetector.isInProgress) {
            ignoringGesture = true
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                ignoringGesture = false
                settleTranslation()
            }
            return true
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                downTime = android.os.SystemClock.uptimeMillis()
                moved = false
                ignoringGesture = false
                card.animate().cancel()
                card.animate().scaleX(0.975f).scaleY(0.975f).setDuration(80L).setInterpolator(NitroMotion.EASE_OUT).start()
            }
            MotionEvent.ACTION_MOVE -> {
                if (ignoringGesture) return true
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!moved && hypot(dx.toDouble(), dy.toDouble()) > dpF(7f)) moved = true
                if (!targetExpanded) {
                    val maxDrag = (resources.displayMetrics.widthPixels - collapsedW) * 0.5f - dpF(8f)
                    card.translationX = (dx * 0.88f).coerceIn(-maxDrag.coerceAtLeast(0f), maxDrag.coerceAtLeast(0f))
                    if (dy > 0f && abs(dy) > abs(dx)) {
                        card.translationY = min(dy * 0.22f, dpF(26f))
                    }
                    if (dy < -dpF(26f) && abs(dy) > abs(dx) * 1.25f) {
                        card.translationX = 0f
                        card.translationY = 0f
                        setExpanded(true)
                        ignoringGesture = true
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                if (ignoringGesture) {
                    ignoringGesture = false
                    settleTranslation()
                    return true
                }
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                val elapsed = android.os.SystemClock.uptimeMillis() - downTime
                val density = resources.displayMetrics.density
                if (targetExpanded) {
                    when {
                        dy > 44f * density && abs(dy) > abs(dx) * 1.15f -> setExpanded(false)
                        abs(dx) > 54f * density && abs(dx) > abs(dy) * 1.3f -> {
                            NitroMotion.haptic(card)
                            animatePageTo(pageIndex + if (dx < 0f) 1 else -1)
                        }
                        !moved && elapsed < 320L -> setExpanded(false)
                    }
                    settleTranslation()
                } else {
                    val dragged = card.translationX
                    when {
                        abs(dx) > 48f * density && abs(dx) > abs(dy) * 1.25f && elapsed < 560L -> {
                            NitroMotion.haptic(card)
                            animatePageTo(pageIndex + if (dx < 0f) 1 else -1)
                            settleTranslation()
                        }
                        !moved && elapsed < 320L -> {
                            settleTranslation()
                            setExpanded(true)
                        }
                        else -> settleTranslation()
                    }
                    if (abs(dragged) < 1f && !moved) settleTranslation()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                ignoringGesture = false
                settleTranslation()
            }
        }
        return true
    }
}
