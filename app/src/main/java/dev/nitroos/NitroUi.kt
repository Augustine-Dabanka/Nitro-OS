package dev.nitroos

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Appearance resolution, edge-to-edge setup and shared helpers for every remastered screen. */
object NitroTheme {
    fun isDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun signature(context: Context): String =
        NitroSetupPreferences.theme(context) + ":" + (if (isDark(context)) "dark" else "light") + ":" +
            NitroSetupPreferences.accent(context) + ":" + NitroSetupPreferences.font(context) + ":" +
            NitroSetupPreferences.homeStyle(context)
}

abstract class NitroBaseActivity : Activity() {
    protected val darkTheme: Boolean get() = NitroTheme.isDark(this)
    protected val palette: NitroPalette get() = NitroAccents.apply(
        if (darkTheme) NitroPalettes.dark else NitroPalettes.light,
        NitroAccents.current(this)
    )

    override fun attachBaseContext(newBase: Context) {
        val mode = runCatching { NitroSetupPreferences.theme(newBase) }.getOrDefault(NitroSetupPreferences.THEME_SYSTEM)
        if (mode == NitroSetupPreferences.THEME_SYSTEM) {
            super.attachBaseContext(newBase)
            return
        }
        val config = Configuration(newBase.resources.configuration)
        val night = if (mode == NitroSetupPreferences.THEME_DARK) {
            Configuration.UI_MODE_NIGHT_YES
        } else {
            Configuration.UI_MODE_NIGHT_NO
        }
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    /** Starts a NITRO screen (or any activity) with the shared rise + fade transition. */
    protected fun openScreen(intent: Intent) {
        NitroMotion.push(this, intent)
    }

    protected fun openScreenForResult(intent: Intent, requestCode: Int) {
        NitroMotion.pushForResult(this, intent, requestCode)
    }

    override fun finish() {
        super.finish()
        NitroMotion.applyCloseTransition(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureWindow()
    }

    protected fun configureWindow() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        if (Build.VERSION.SDK_INT >= 28) {
            val attrs = window.attributes
            attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = attrs
        }
        applyBarIcons()
    }

    /** Re-applies status/navigation icon contrast after a theme change or explicit call. */
    protected fun applyBarIcons() {
        val dark = NitroTheme.isDark(this)
        if (Build.VERSION.SDK_INT >= 30) {
            // PhoneWindow.getInsetsController() dereferences its decor view, which does not
            // exist yet when onCreate() calls this through configureWindow() (before
            // setContentView). That threw a NullPointerException and closed every screen
            // instantly on Android 11+. Touch decorView first so the decor is installed.
            window.decorView
            val controller = window.insetsController ?: return
            val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            controller.setSystemBarsAppearance(if (dark) 0 else mask, mask)
        } else {
            @Suppress("DEPRECATION")
            val base = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            @Suppress("DEPRECATION")
            val light = if (dark) 0 else (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
            @Suppress("DEPRECATION")
            run { window.decorView.systemUiVisibility = base or light }
        }
    }

    /** Adds system-bar and cutout insets to the view's original padding. */
    protected fun applyInsets(view: View) {
        val baseLeft = view.paddingLeft
        val baseTop = view.paddingTop
        val baseRight = view.paddingRight
        val baseBottom = view.paddingBottom
        view.setOnApplyWindowInsetsListener { target, insets ->
            val left: Int
            val top: Int
            val right: Int
            val bottom: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                left = bars.left
                top = bars.top
                right = bars.right
                bottom = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                left = insets.systemWindowInsetLeft
                @Suppress("DEPRECATION")
                top = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                right = insets.systemWindowInsetRight
                @Suppress("DEPRECATION")
                bottom = insets.systemWindowInsetBottom
            }
            target.setPadding(baseLeft + left, baseTop + top, baseRight + right, baseBottom + bottom)
            insets
        }
        view.requestApplyInsets()
    }
}

data class NitroPalette(
    val dark: Boolean,
    val ink: Int,
    val soft: Int,
    val faint: Int,
    val scrimTop: Int,
    val scrimBottom: Int,
    val success: Int,
    val danger: Int,
    val warning: Int,
    val sheet: Int,
    val divider: Int,
    val accent: Int,
    val accentSecond: Int,
    val accentBg: Int,
    val onAccent: Int
)

object NitroPalettes {
    val dark = NitroPalette(
        dark = true,
        ink = NitroUi.rgb(247, 247, 250),
        soft = NitroUi.rgb(205, 209, 220),
        faint = NitroUi.rgb(146, 151, 167),
        scrimTop = NitroUi.argb(48, 5, 8, 16),
        scrimBottom = NitroUi.argb(168, 4, 7, 14),
        success = NitroUi.rgb(78, 221, 148),
        danger = NitroUi.rgb(255, 104, 110),
        warning = NitroUi.rgb(255, 199, 112),
        sheet = NitroUi.rgb(20, 23, 33),
        divider = NitroUi.argb(42, 255, 255, 255),
        accent = NitroUi.rgb(116, 104, 255),
        accentSecond = NitroUi.rgb(48, 208, 255),
        accentBg = NitroUi.rgb(116, 104, 255),
        onAccent = NitroUi.rgb(255, 255, 255)
    )

    val light = NitroPalette(
        dark = false,
        ink = NitroUi.rgb(16, 19, 28),
        soft = NitroUi.rgb(64, 70, 86),
        faint = NitroUi.rgb(108, 114, 130),
        scrimTop = NitroUi.argb(28, 255, 252, 246),
        scrimBottom = NitroUi.argb(104, 244, 240, 232),
        success = NitroUi.rgb(22, 142, 94),
        danger = NitroUi.rgb(210, 54, 62),
        warning = NitroUi.rgb(164, 102, 16),
        sheet = NitroUi.rgb(249, 249, 251),
        divider = NitroUi.argb(42, 16, 20, 30),
        accent = NitroUi.rgb(116, 104, 255),
        accentSecond = NitroUi.rgb(48, 208, 255),
        accentBg = NitroUi.rgb(116, 104, 255),
        onAccent = NitroUi.rgb(255, 255, 255)
    )
}

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
fun Context.dpF(value: Float): Float = value * resources.displayMetrics.density

object NitroUi {
    fun rgb(r: Int, g: Int, b: Int): Int = Color.rgb(r, g, b)
    fun argb(a: Int, r: Int, g: Int, b: Int): Int = Color.argb(a, r, g, b)
    fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    fun blend(base: Int, tint: Int, amount: Float): Int {
        val t = amount.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(base) * (1f - t) + Color.red(tint) * t).toInt().coerceIn(0, 255),
            (Color.green(base) * (1f - t) + Color.green(tint) * t).toInt().coerceIn(0, 255),
            (Color.blue(base) * (1f - t) + Color.blue(tint) * t).toInt().coerceIn(0, 255)
        )
    }

    /**
     * Coloured glass material. When a tint is supplied (wallpaper colour, weather mood,
     * dock shortcut) it is blended into the translucent base so every card still reads
     * as glass rather than an opaque block.
     */
    fun glass(
        context: Context,
        dark: Boolean,
        tint: Int? = null,
        strength: Float = 0f,
        radiusDp: Int = 28,
        alphaScale: Float = 1f,
        stroke: Int? = null
    ): GradientDrawable {
        val topBase = if (dark) rgb(40, 45, 60) else rgb(255, 255, 255)
        val bottomBase = if (dark) rgb(18, 21, 32) else rgb(238, 241, 247)
        val amount = strength.coerceIn(0f, 1f)
        val topRgb = blend(topBase, tint ?: topBase, amount)
        val bottomRgb = blend(bottomBase, tint ?: bottomBase, amount * 0.72f)
        val topAlpha = (((if (dark) 188 else 226) * alphaScale).toInt()).coerceIn(0, 255)
        val bottomAlpha = (((if (dark) 128 else 186) * alphaScale).toInt()).coerceIn(0, 255)
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(withAlpha(topRgb, topAlpha), withAlpha(bottomRgb, bottomAlpha))
        ).apply {
            cornerRadius = context.dpF(radiusDp.toFloat())
            setStroke(
                context.dp(1),
                stroke ?: if (dark) argb(64, 255, 255, 255) else argb(155, 255, 255, 255)
            )
        }
    }

    fun solid(context: Context, color: Int, radiusDp: Int, strokeColor: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = context.dpF(radiusDp.toFloat())
            if (strokeColor != null) setStroke(context.dp(1), strokeColor)
        }

    fun rippleWrap(content: Drawable, rippleColor: Int): Drawable =
        RippleDrawable(ColorStateList.valueOf(rippleColor), content, null)

    fun text(
        context: Context,
        value: String,
        sizeSp: Float,
        color: Int,
        medium: Boolean = false,
        light: Boolean = false,
        gravity: Int = Gravity.START
    ): TextView = TextView(context).apply {
        text = value
        textSize = sizeSp
        setTextColor(color)
        typeface = NitroFonts.typeface(context, light = light, medium = medium)
        includeFontPadding = false
        this.gravity = gravity
    }

    fun label(
        context: Context,
        value: String,
        sizeSp: Float,
        color: Int,
        medium: Boolean = false,
        light: Boolean = false,
        gravity: Int = Gravity.START
    ): TextView = text(context, value, sizeSp, color, medium, light, gravity)

    fun setMargins(view: View, left: Int, top: Int, right: Int, bottom: Int) {
        val lp = view.layoutParams
        if (lp is LinearLayout.LayoutParams) {
            lp.setMargins(left, top, right, bottom)
            view.layoutParams = lp
        } else if (lp is FrameLayout.LayoutParams) {
            lp.setMargins(left, top, right, bottom)
            view.layoutParams = lp
        }
    }

    fun iconButton(
        context: Context,
        dark: Boolean,
        palette: NitroPalette,
        icon: NitroIcon,
        description: String,
        sizeDp: Int = 48,
        tint: Int? = null,
        filled: Boolean = false,
        onClick: (() -> Unit)? = null
    ): FrameLayout {
        val size = context.dp(sizeDp)
        val bg = rippleWrap(
            glass(
                context, dark, tint ?: palette.ink,
                if (filled) 0.6f else 0f, sizeDp / 2, 0.9f
            ),
            withAlpha(if (dark) Color.WHITE else Color.BLACK, 42)
        )
        val v = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = bg
            contentDescription = description
            isClickable = onClick != null
            isFocusable = onClick != null
            if (onClick != null) {
                setOnClickListener { onClick() }
                NitroMotion.press(this, scale = 0.9f)
            }
        }
        val glyph = NitroIconView(context).apply {
            this.icon = icon
            this.tint = if (filled) Color.WHITE else palette.ink
        }
        v.addView(glyph, FrameLayout.LayoutParams((size * 0.5f).toInt(), (size * 0.5f).toInt(), Gravity.CENTER))
        return v
    }

    fun pillButton(
        context: Context,
        dark: Boolean,
        palette: NitroPalette,
        text: String,
        primary: Boolean = false,
        tint: Int? = null,
        onClick: () -> Unit
    ): TextView {
        val bg = if (primary) {
            solid(context, tint ?: palette.accentBg, 24)
        } else {
            glass(context, dark, tint, if (tint != null) 0.5f else 0f, 24, 1f)
        }
        return TextView(context).apply {
            this.text = text
            textSize = 14.5f
            gravity = Gravity.CENTER
            typeface = NitroFonts.typeface(context, medium = true)
            setTextColor(if (primary) palette.onAccent else palette.ink)
            includeFontPadding = false
            minHeight = context.dp(48)
            background = rippleWrap(bg, withAlpha(if (dark) Color.WHITE else Color.BLACK, 42))
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
            NitroMotion.press(this, scale = 0.95f)
        }
    }

    fun chip(
        context: Context,
        dark: Boolean,
        palette: NitroPalette,
        text: String,
        selected: Boolean,
        onClick: () -> Unit
    ): TextView {
        val bg = if (selected) solid(context, palette.accentBg, 22)
        else glass(context, dark, null, 0f, 22, 0.9f)
        return TextView(context).apply {
            this.text = text
            textSize = 13.5f
            gravity = Gravity.CENTER
            typeface = NitroFonts.typeface(context, medium = true)
            setTextColor(if (selected) palette.onAccent else palette.ink)
            includeFontPadding = false
            setPadding(context.dp(16), context.dp(11), context.dp(16), context.dp(11))
            minHeight = context.dp(44)
            background = rippleWrap(bg, withAlpha(if (dark) Color.WHITE else Color.BLACK, 42))
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
            NitroMotion.press(this, scale = 0.94f)
            if (selected) {
                background = rippleWrap(solid(context, palette.accentBg, 22), withAlpha(Color.WHITE, 72))
            }
        }
    }
}

/** Blurred wallpaper backdrop plus a tint extracted from the wallpaper itself. */
object NitroBackdrop {
    data class Backdrop(val bitmap: Bitmap?, val tint: Int, val crispBitmap: Bitmap? = null)

    /**
     * [crisp] keeps a sharp copy of the current system wallpaper for the wallpaper-first
     * Smart Home style. The blurred sample is always kept for tint extraction and for the
     * glass treatment used by every other screen.
     */
    fun load(context: Context, dark: Boolean, crisp: Boolean = false): Backdrop {
        val fallbackTint = if (dark) NitroUi.rgb(54, 104, 134) else NitroUi.rgb(128, 164, 194)
        val wallpaper = runCatching { android.app.WallpaperManager.getInstance(context).drawable }.getOrNull()
        val bitmap = runCatching { wallpaper?.let { blur(it) } }.getOrNull()
        val crispBitmap = if (crisp && wallpaper != null) runCatching { crispCopy(wallpaper) }.getOrNull() else null
        return if (bitmap != null) Backdrop(bitmap, extractTint(bitmap), crispBitmap) else Backdrop(null, fallbackTint, null)
    }

    fun applyTo(image: ImageView, backdrop: Backdrop, dark: Boolean) {
        val crisp = backdrop.crispBitmap
        if (crisp != null) {
            image.scaleType = ImageView.ScaleType.CENTER_CROP
            image.setImageBitmap(crisp)
        } else if (backdrop.bitmap != null) {
            image.scaleType = ImageView.ScaleType.CENTER_CROP
            image.setImageBitmap(backdrop.bitmap)
        } else {
            image.scaleType = ImageView.ScaleType.FIT_XY
            image.setImageDrawable(fallbackGradient(dark))
        }
    }

    private fun crispCopy(drawable: Drawable): Bitmap {
        val maxSide = 1440
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1920
        val factor = min(1f, maxSide.toFloat() / maxOf(rawW, rawH))
        val outW = (rawW * factor).toInt().coerceAtLeast(1)
        val outH = (rawH * factor).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        return bitmap
    }

    fun fallbackGradient(dark: Boolean): GradientDrawable =
        if (dark) {
            GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(NitroUi.rgb(13, 29, 51), NitroUi.rgb(34, 76, 98), NitroUi.rgb(98, 70, 104), NitroUi.rgb(198, 128, 86))
            )
        } else {
            GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(NitroUi.rgb(166, 206, 228), NitroUi.rgb(214, 224, 228), NitroUi.rgb(238, 212, 190), NitroUi.rgb(247, 232, 214))
            )
        }

    fun scrimDrawable(dark: Boolean): Drawable {
        val colors = if (dark) {
            intArrayOf(NitroUi.argb(46, 5, 8, 16), NitroUi.argb(112, 6, 9, 18), NitroUi.argb(182, 5, 8, 16))
        } else {
            intArrayOf(NitroUi.argb(16, 255, 252, 246), NitroUi.argb(58, 250, 246, 238), NitroUi.argb(118, 242, 238, 230))
        }
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors)
    }

    private const val SIZE = 64

    private fun blur(drawable: Drawable): Bitmap {
        val raw = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(raw)
        drawable.setBounds(0, 0, SIZE, SIZE)
        drawable.draw(canvas)
        var src = IntArray(SIZE * SIZE)
        raw.getPixels(src, 0, SIZE, 0, 0, SIZE, SIZE)
        raw.recycle()
        val temp = IntArray(src.size)
        repeat(3) {
            blurHorizontal(src, temp)
            blurVertical(temp, src)
        }
        val result = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        result.setPixels(src, 0, SIZE, 0, 0, SIZE, SIZE)
        return result
    }

    private fun blurHorizontal(src: IntArray, dst: IntArray) {
        val radius = 3
        for (y in 0 until SIZE) {
            for (x in 0 until SIZE) {
                var a = 0; var r = 0; var g = 0; var b = 0; var n = 0
                for (dx in -radius..radius) {
                    val xx = (x + dx).coerceIn(0, SIZE - 1)
                    val c = src[y * SIZE + xx]
                    a += Color.alpha(c); r += Color.red(c); g += Color.green(c); b += Color.blue(c); n++
                }
                dst[y * SIZE + x] = Color.argb(a / n, r / n, g / n, b / n)
            }
        }
    }

    private fun blurVertical(src: IntArray, dst: IntArray) {
        val radius = 3
        for (y in 0 until SIZE) {
            for (x in 0 until SIZE) {
                var a = 0; var r = 0; var g = 0; var b = 0; var n = 0
                for (dy in -radius..radius) {
                    val yy = (y + dy).coerceIn(0, SIZE - 1)
                    val c = src[yy * SIZE + x]
                    a += Color.alpha(c); r += Color.red(c); g += Color.green(c); b += Color.blue(c); n++
                }
                dst[y * SIZE + x] = Color.argb(a / n, r / n, g / n, b / n)
            }
        }
    }

    private fun extractTint(bitmap: Bitmap): Int {
        var r = 0L; var g = 0L; var b = 0L; var n = 0
        for (y in 0 until bitmap.height step 2) {
            for (x in 0 until bitmap.width step 2) {
                val c = bitmap.getPixel(x, y)
                r += Color.red(c); g += Color.green(c); b += Color.blue(c); n++
            }
        }
        if (n == 0) return NitroUi.rgb(64, 96, 124)
        val hsv = floatArrayOf(0f, 0f, 0f)
        Color.colorToHSV(Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt()), hsv)
        hsv[1] = (hsv[1] * 1.45f).coerceAtMost(1f)
        hsv[2] = hsv[2].coerceIn(0.42f, 0.9f)
        return Color.HSVToColor(hsv)
    }
}

enum class NitroIcon {
    SEARCH, SETTINGS, APPS, PHONE, MESSAGE, GLOBE, CAMERA, WIFI, BLUETOOTH, FLASHLIGHT,
    MOON, BRIGHTNESS, BATTERY, HOTSPOT, EDIT, CLOSE, BACK, DRAG, CHEVRON_RIGHT, CHEVRON_UP,
    CHEVRON_DOWN, PLUS, CHECK, LOCATION, REFRESH, SUN, CLOUD, PARTLY_CLOUDY, RAIN, SNOW,
    THUNDER, FOG, UNKNOWN, MORE, VOLUME, ALARM, WALLPAPER
}

/** Dependency-free vector glyphs drawn on a 24-unit grid, tinted to the active palette. */
class NitroIconView(context: Context) : View(context) {
    var icon: NitroIcon = NitroIcon.APPS
        set(value) { field = value; invalidate() }
    var tint: Int = Color.WHITE
        set(value) {
            field = value
            strokePaint.color = value
            fillPaint.color = value
            invalidate()
        }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = tint
        strokeWidth = 1.85f
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = tint
    }
    private val tempRect = RectF()

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        if (size <= 0f) return
        val unit = size / 24f
        canvas.save()
        canvas.translate((width - size) / 2f, (height - size) / 2f)
        canvas.scale(unit, unit)
        strokePaint.strokeWidth = 1.85f
        drawGlyph(canvas)
        canvas.restore()
    }

    private fun line(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) =
        c.drawLine(x1, y1, x2, y2, strokePaint)

    private fun circle(c: Canvas, x: Float, y: Float, r: Float, filled: Boolean = false) =
        c.drawCircle(x, y, r, if (filled) fillPaint else strokePaint)

    private fun rrect(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, filled: Boolean = false) {
        tempRect.set(l, t, r, b)
        c.drawRoundRect(tempRect, rad, rad, if (filled) fillPaint else strokePaint)
    }

    private fun drawGlyph(c: Canvas) {
        when (icon) {
            NitroIcon.SEARCH -> {
                circle(c, 10.5f, 10.5f, 6.2f)
                line(c, 15.2f, 15.2f, 20.2f, 20.2f)
            }
            NitroIcon.SETTINGS -> {
                line(c, 4f, 7f, 20f, 7f); line(c, 4f, 12f, 20f, 12f); line(c, 4f, 17f, 20f, 17f)
                circle(c, 9f, 7f, 2.1f, true); circle(c, 15.5f, 12f, 2.1f, true); circle(c, 8f, 17f, 2.1f, true)
            }
            NitroIcon.APPS -> {
                rrect(c, 4f, 4f, 10.4f, 10.4f, 2.6f, true)
                rrect(c, 13.6f, 4f, 20f, 10.4f, 2.6f, true)
                rrect(c, 4f, 13.6f, 10.4f, 20f, 2.6f, true)
                rrect(c, 13.6f, 13.6f, 20f, 20f, 2.6f, true)
            }
            NitroIcon.PHONE -> {
                val path = Path().apply {
                    moveTo(7f, 3.4f); lineTo(10.2f, 6.4f); lineTo(8.8f, 8.9f)
                    cubicTo(9.7f, 11.1f, 11.2f, 12.5f, 13.4f, 13.4f)
                    lineTo(15.8f, 12f); lineTo(18.8f, 15.1f)
                    cubicTo(18.2f, 17.8f, 15.9f, 19.4f, 13.2f, 18.6f)
                    cubicTo(8.6f, 17.1f, 5f, 13.5f, 3.5f, 8.9f)
                    cubicTo(2.8f, 6.2f, 4.4f, 4f, 7f, 3.4f); close()
                }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.MESSAGE -> {
                rrect(c, 4f, 5f, 20f, 16.4f, 4f)
                val path = Path().apply { moveTo(8f, 16.4f); lineTo(8f, 20.2f); lineTo(12.8f, 16.4f) }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.GLOBE -> {
                circle(c, 12f, 12f, 8.5f)
                tempRect.set(8f, 3.5f, 16f, 20.5f)
                c.drawOval(tempRect, strokePaint)
                line(c, 3.5f, 12f, 20.5f, 12f)
            }
            NitroIcon.CAMERA -> {
                rrect(c, 3.5f, 7f, 20.5f, 19f, 3.2f)
                val path = Path().apply { moveTo(8.4f, 7f); lineTo(9.8f, 4.7f); lineTo(14.2f, 4.7f); lineTo(15.6f, 7f) }
                c.drawPath(path, strokePaint)
                circle(c, 12f, 13.2f, 3.4f)
            }
            NitroIcon.WIFI -> {
                for (radius in floatArrayOf(4.5f, 8.5f, 12.5f)) {
                    tempRect.set(12f - radius, 17.5f - radius, 12f + radius, 17.5f + radius)
                    c.drawArc(tempRect, 222f, 96f, false, strokePaint)
                }
                circle(c, 12f, 17.5f, 1.45f, true)
            }
            NitroIcon.BLUETOOTH -> {
                val path = Path().apply {
                    moveTo(12f, 3f); lineTo(12f, 21f)
                    moveTo(7f, 8f); lineTo(17f, 16f); lineTo(12f, 21f)
                    moveTo(12f, 3f); lineTo(17f, 8f); lineTo(7f, 16f)
                }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.FLASHLIGHT -> {
                val path = Path().apply {
                    moveTo(9f, 3f); lineTo(15f, 3f); lineTo(15f, 8f); lineTo(17.5f, 12.2f)
                    lineTo(17.5f, 20.5f); lineTo(6.5f, 20.5f); lineTo(6.5f, 12.2f); lineTo(9f, 8f); close()
                }
                c.drawPath(path, strokePaint)
                line(c, 10f, 15.8f, 14f, 15.8f)
            }
            NitroIcon.MOON -> {
                val path = Path().apply {
                    moveTo(15.5f, 4.2f)
                    cubicTo(10.2f, 3.2f, 5.5f, 7f, 5.5f, 12.2f)
                    cubicTo(5.5f, 17.4f, 9.6f, 20.8f, 14.3f, 20.8f)
                    cubicTo(16.8f, 20.8f, 19f, 19.8f, 20.4f, 18.3f)
                    cubicTo(15.3f, 18.3f, 10.8f, 14.6f, 11.2f, 9.4f)
                    cubicTo(11.4f, 7.4f, 12.8f, 5.4f, 15.5f, 4.2f)
                    close()
                }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.BRIGHTNESS, NitroIcon.SUN -> {
                circle(c, 12f, 12f, if (icon == NitroIcon.SUN) 4.2f else 3.7f)
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val cs = cos(a).toFloat(); val sn = sin(a).toFloat()
                    line(c, 12f + cs * 6.6f, 12f + sn * 6.6f, 12f + cs * 9.3f, 12f + sn * 9.3f)
                }
            }
            NitroIcon.BATTERY -> {
                rrect(c, 2.8f, 8f, 19.2f, 16.5f, 3f)
                line(c, 21.3f, 10.8f, 21.3f, 13.7f)
                rrect(c, 5.4f, 10.6f, 11.6f, 13.9f, 1f, true)
            }
            NitroIcon.HOTSPOT -> {
                circle(c, 12f, 12f, 1.7f, true)
                for (radius in floatArrayOf(4.5f, 8.5f)) {
                    tempRect.set(12f - radius, 12f - radius, 12f + radius, 12f + radius)
                    c.drawArc(tempRect, -55f, 110f, false, strokePaint)
                    c.drawArc(tempRect, 125f, 110f, false, strokePaint)
                }
            }
            NitroIcon.EDIT -> {
                val path = Path().apply {
                    moveTo(4f, 20f); lineTo(5.2f, 15.4f); lineTo(16f, 4.6f); lineTo(19.4f, 8f)
                    lineTo(8.6f, 18.8f); close()
                }
                c.drawPath(path, strokePaint)
                line(c, 13.4f, 7.2f, 16.8f, 10.6f)
            }
            NitroIcon.CLOSE -> {
                line(c, 6f, 6f, 18f, 18f); line(c, 18f, 6f, 6f, 18f)
            }
            NitroIcon.BACK -> {
                val path = Path().apply { moveTo(14.5f, 5.5f); lineTo(8f, 12f); lineTo(14.5f, 18.5f) }
                c.drawPath(path, strokePaint)
                line(c, 8.5f, 12f, 20f, 12f)
            }
            NitroIcon.DRAG -> {
                for (y in intArrayOf(6, 12, 18)) {
                    circle(c, 9f, y.toFloat(), 1.5f, true)
                    circle(c, 15f, y.toFloat(), 1.5f, true)
                }
            }
            NitroIcon.CHEVRON_RIGHT -> {
                val path = Path().apply { moveTo(9.5f, 5.5f); lineTo(16f, 12f); lineTo(9.5f, 18.5f) }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.CHEVRON_UP -> {
                val path = Path().apply { moveTo(5.5f, 15f); lineTo(12f, 8.5f); lineTo(18.5f, 15f) }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.CHEVRON_DOWN -> {
                val path = Path().apply { moveTo(5.5f, 9f); lineTo(12f, 15.5f); lineTo(18.5f, 9f) }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.PLUS -> {
                line(c, 12f, 5f, 12f, 19f); line(c, 5f, 12f, 19f, 12f)
            }
            NitroIcon.CHECK -> {
                val path = Path().apply { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7.5f) }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.LOCATION -> {
                val path = Path().apply {
                    moveTo(12f, 21f)
                    cubicTo(9.5f, 18f, 5.5f, 14.6f, 5.5f, 10f)
                    arcTo(RectF(5.5f, 3.5f, 18.5f, 16.5f), 180f, 180f, false)
                    cubicTo(18.5f, 14.6f, 14.5f, 18f, 12f, 21f)
                    close()
                }
                c.drawPath(path, strokePaint)
                circle(c, 12f, 10f, 2.4f)
            }
            NitroIcon.REFRESH -> {
                tempRect.set(4.5f, 4.5f, 19.5f, 19.5f)
                c.drawArc(tempRect, -40f, 300f, false, strokePaint)
                val path = Path().apply { moveTo(18f, 3.4f); lineTo(18f, 7.6f); lineTo(13.8f, 7.6f) }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.CLOUD -> drawCloud(c, 0f)
            NitroIcon.PARTLY_CLOUDY -> {
                circle(c, 9f, 8.4f, 2.7f)
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val cs = cos(a).toFloat(); val sn = sin(a).toFloat()
                    line(c, 9f + cs * 4.2f, 8.4f + sn * 4.2f, 9f + cs * 5.8f, 8.4f + sn * 5.8f)
                }
                drawCloud(c, 2.6f)
            }
            NitroIcon.RAIN -> {
                drawCloud(c, -2.2f)
                line(c, 9f, 19.8f, 8f, 22f); line(c, 13f, 19.8f, 12f, 22f); line(c, 17f, 19.8f, 16f, 22f)
            }
            NitroIcon.SNOW -> {
                drawCloud(c, -2.4f)
                circle(c, 8f, 21f, 1f, true); circle(c, 12f, 21.8f, 1f, true); circle(c, 16f, 21f, 1f, true)
            }
            NitroIcon.THUNDER -> {
                drawCloud(c, -3f)
                val path = Path().apply {
                    moveTo(13f, 17.4f); lineTo(10.4f, 20.6f); lineTo(13f, 20.6f); lineTo(11.6f, 23.2f)
                }
                c.drawPath(path, strokePaint)
            }
            NitroIcon.FOG -> {
                drawCloud(c, -3f)
                line(c, 5f, 20.4f, 19f, 20.4f); line(c, 7.5f, 22.4f, 16.5f, 22.4f)
            }
            NitroIcon.UNKNOWN -> drawCloud(c, 0f)
            NitroIcon.MORE -> {
                circle(c, 5.5f, 12f, 1.5f, true); circle(c, 12f, 12f, 1.5f, true); circle(c, 18.5f, 12f, 1.5f, true)
            }
            NitroIcon.VOLUME -> {
                val path = Path().apply {
                    moveTo(4f, 9.4f); lineTo(8f, 9.4f); lineTo(13f, 5.2f); lineTo(13f, 18.8f)
                    lineTo(8f, 14.6f); lineTo(4f, 14.6f); close()
                }
                c.drawPath(path, strokePaint)
                tempRect.set(11.5f, 8.6f, 17.5f, 15.4f)
                c.drawArc(tempRect, -52f, 104f, false, strokePaint)
                tempRect.set(11.5f, 5.2f, 22.5f, 18.8f)
                c.drawArc(tempRect, -50f, 100f, false, strokePaint)
            }
            NitroIcon.ALARM -> {
                circle(c, 12f, 13.2f, 7f)
                line(c, 12f, 13.2f, 12f, 9.2f); line(c, 12f, 13.2f, 15f, 14.8f)
                line(c, 4.2f, 6.6f, 7.2f, 4f); line(c, 19.8f, 6.6f, 16.8f, 4f)
                line(c, 6.6f, 20.2f, 9f, 18.6f); line(c, 17.4f, 20.2f, 15f, 18.6f)
            }
            NitroIcon.WALLPAPER -> {
                rrect(c, 3.5f, 4.5f, 20.5f, 19.5f, 3.2f)
                circle(c, 8.6f, 9.4f, 1.8f)
                val path = Path().apply {
                    moveTo(4.6f, 17.2f); lineTo(10f, 12.6f); lineTo(13.4f, 15.4f)
                    lineTo(16.2f, 12.8f); lineTo(19.6f, 16.4f)
                }
                c.drawPath(path, strokePaint)
            }
        }
    }

    private fun drawCloud(c: Canvas, yOffset: Float) {
        c.save()
        c.translate(0f, yOffset)
        val path = Path().apply {
            moveTo(7.5f, 18.5f); lineTo(16.5f, 18.5f)
            cubicTo(20f, 18.5f, 21f, 14f, 18.3f, 12.2f)
            cubicTo(18.2f, 7.6f, 12.8f, 6.5f, 10.4f, 9.4f)
            cubicTo(6.6f, 8.6f, 4f, 12.2f, 5.6f, 15.2f)
            cubicTo(6.1f, 17.2f, 6.8f, 18.5f, 7.5f, 18.5f)
            close()
        }
        c.drawPath(path, strokePaint)
        c.restore()
    }
}
