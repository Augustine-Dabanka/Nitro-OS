package dev.nitroos

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Native motion language for the remaster: one easing vocabulary, springy press
 * feedback, staggered entrances, haptics and a gesture-aware root layout.
 * Animations use the platform animator so Android's "remove animations" setting
 * is always respected.
 */
object NitroMotion {
    val EASE_OUT: Interpolator = PathInterpolator(0.16f, 1f, 0.3f, 1f)
    val EASE_IN_OUT: Interpolator = PathInterpolator(0.65f, 0f, 0.35f, 1f)
    val SPRING: Interpolator = PathInterpolator(0.34f, 1.42f, 0.64f, 1f)

    fun haptic(view: View, constant: Int = HapticFeedbackConstants.CLOCK_TICK) {
        runCatching { view.performHapticFeedback(constant) }
    }

    /** Adds a springy press scale without stealing clicks: OnTouchListener returns false. */
    fun press(view: View, scale: Float = 0.94f, haptic: Boolean = true, onPress: ((Boolean) -> Unit)? = null) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().cancel()
                    v.animate().scaleX(scale).scaleY(scale).setDuration(90L).setInterpolator(EASE_OUT).start()
                    if (haptic) haptic(v)
                    onPress?.invoke(true)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().cancel()
                    v.animate().scaleX(1f).scaleY(1f).setDuration(360L).setInterpolator(SPRING).start()
                    onPress?.invoke(false)
                }
            }
            false
        }
    }

    /** Springy entrance used by cards and list rows. */
    fun enter(view: View, delay: Long = 0L, fromY: Float = 22f, fromScale: Float = 0.98f, duration: Long = 520L) {
        val density = view.resources.displayMetrics.density
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = fromY * density
        view.scaleX = fromScale
        view.scaleY = fromScale
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(delay)
            .setDuration(duration)
            .setInterpolator(EASE_OUT)
            .withLayer()
            .start()
    }

    fun pop(view: View, delay: Long = 0L) {
        view.alpha = 0f
        view.scaleX = 0.82f
        view.scaleY = 0.82f
        view.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(delay)
            .setDuration(420L).setInterpolator(SPRING).start()
    }

    fun pulse(view: View) {
        view.animate().cancel()
        view.animate().scaleX(1.07f).scaleY(1.07f).setDuration(120L).setInterpolator(EASE_OUT)
            .withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(320L).setInterpolator(SPRING).start()
            }.start()
    }

    /** Gently cross-fades content in place while keeping the layout stable. */
    fun refreshFlash(view: View) {
        view.animate().cancel()
        view.animate().alpha(0.55f).setDuration(70L).withEndAction {
            view.animate().alpha(1f).setDuration(260L).setInterpolator(EASE_OUT).start()
        }.start()
    }

    fun hex(color: Int): Int = color

    /**
     * Starts [intent] with NITRO's shared screen transition (rise + fade). Android's
     * "remove animations" accessibility setting wins automatically because these are
     * ordinary window animations.
     */
    fun push(activity: android.app.Activity, intent: android.content.Intent) {
        activity.startActivity(intent)
        applyOpenTransition(activity)
    }

    fun pushForResult(activity: android.app.Activity, intent: android.content.Intent, requestCode: Int) {
        @Suppress("DEPRECATION")
        activity.startActivityForResult(intent, requestCode)
        applyOpenTransition(activity)
    }

    fun applyOpenTransition(activity: android.app.Activity) {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                activity.overrideActivityTransition(
                    android.app.Activity.OVERRIDE_TRANSITION_OPEN,
                    R.anim.nitro_enter,
                    R.anim.nitro_exit
                )
            } else {
                @Suppress("DEPRECATION")
                activity.overridePendingTransition(R.anim.nitro_enter, R.anim.nitro_exit)
            }
        }
    }

    fun applyCloseTransition(activity: android.app.Activity) {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                activity.overrideActivityTransition(
                    android.app.Activity.OVERRIDE_TRANSITION_CLOSE,
                    R.anim.nitro_pop_enter,
                    R.anim.nitro_pop_exit
                )
            } else {
                @Suppress("DEPRECATION")
                activity.overridePendingTransition(R.anim.nitro_pop_enter, R.anim.nitro_pop_exit)
            }
        }
    }
}

/** Root container that watches gestures without ever consuming them. */
class NitroRootLayout(context: Context) : android.widget.FrameLayout(context) {
    var onSwipeUpFromBottom: (() -> Unit)? = null
    var onEdgeSwipeRight: (() -> Unit)? = null
    var onTouchPoint: ((Float, Float) -> Unit)? = null

    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var tracking = false

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x; downY = ev.y; downTime = ev.eventTime; tracking = true
                onTouchPoint?.invoke(ev.x, ev.y)
            }
            MotionEvent.ACTION_MOVE -> onTouchPoint?.invoke(ev.x, ev.y)
            MotionEvent.ACTION_UP -> {
                onTouchPoint?.invoke(ev.x, ev.y)
                if (tracking) {
                    tracking = false
                    val dx = ev.x - downX
                    val dy = ev.y - downY
                    val elapsed = ev.eventTime - downTime
                    val density = resources.displayMetrics.density
                    val fromBottom = downY > height * 0.72f
                    if (fromBottom && dy < -64f * density && abs(dy) > abs(dx) * 1.35f && elapsed < 650L) {
                        runCatching { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                        onSwipeUpFromBottom?.invoke()
                    } else if (downX < width * 0.16f && dx > 92f * density && abs(dy) < 84f * density && elapsed < 600L) {
                        onEdgeSwipeRight?.invoke()
                    }
                }
            }
            MotionEvent.ACTION_CANCEL -> tracking = false
        }
        return super.dispatchTouchEvent(ev)
    }
}

/**
 * Ambient coloured light that drifts slowly over the blurred wallpaper and leans
 * toward the user's finger. Draws three pre-built radial gradients, so there are
 * no per-frame allocations.
 */
class NitroAuraView(context: Context) : View(context) {
    private val paints = Array(3) { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val startedAt = SystemClock.uptimeMillis()
    private var touchX = 0.5f
    private var touchY = 0.5f
    private var targetX = 0.5f
    private var targetY = 0.5f
    private var running = false
    private var lightMode = false

    private val frame = object : Runnable {
        override fun run() {
            if (!running) return
            touchX += (targetX - touchX) * 0.08f
            touchY += (targetY - touchY) * 0.08f
            invalidate()
            postDelayed(this, 16L)
        }
    }

    fun setColors(accent: Int, accentSecond: Int, wallpaperTint: Int, dark: Boolean) {
        lightMode = !dark
        val strength = if (dark) 1f else 0.62f
        paints[0].shader = radial(accent, (108 * strength).toInt())
        paints[1].shader = radial(accentSecond, (86 * strength).toInt())
        paints[2].shader = radial(wallpaperTint, (78 * strength).toInt())
        invalidate()
    }

    private fun radial(color: Int, alpha: Int): RadialGradient = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(NitroUi.withAlpha(color, alpha), NitroUi.withAlpha(color, alpha / 3), NitroUi.withAlpha(color, 0)),
        floatArrayOf(0f, 0.52f, 1f),
        Shader.TileMode.CLAMP
    )

    fun nudge(x: Float, y: Float) {
        if (width == 0 || height == 0) return
        targetX = (x / width).coerceIn(0f, 1f)
        targetY = (y / height).coerceIn(0f, 1f)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        running = true
        postDelayed(frame, 16L)
    }

    override fun onDetachedFromWindow() {
        running = false
        removeCallbacks(frame)
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        running = visibility == VISIBLE && isAttachedToWindow
        if (running) postDelayed(frame, 16L) else removeCallbacks(frame)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val t = (SystemClock.uptimeMillis() - startedAt) / 1000f
        val lean = if (lightMode) 0.10f else 0.16f
        val tx = (touchX - 0.5f) * lean
        val ty = (touchY - 0.5f) * lean
        drawGlow(canvas, paints[0], w * (0.20f + 0.08f * sin(t * 0.21f) + tx), h * (0.18f + 0.06f * cos(t * 0.17f) + ty), w * 0.78f)
        drawGlow(canvas, paints[1], w * (0.84f + 0.06f * cos(t * 0.19f) + tx * 0.7f), h * (0.32f + 0.09f * sin(t * 0.23f) + ty), w * 0.66f)
        drawGlow(canvas, paints[2], w * (0.48f + 0.18f * sin(t * 0.14f + 1.4f) + tx * 0.5f), h * (0.82f + 0.05f * cos(t * 0.16f) + ty * 0.5f), w * 0.72f)
    }

    private fun drawGlow(canvas: Canvas, paint: Paint, cx: Float, cy: Float, radius: Float) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(radius, radius)
        canvas.drawCircle(0f, 0f, 1f, paint)
        canvas.restore()
    }
}
