package dev.nitroos

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class RuntimeResearchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(30), dp(24), dp(28))
            setBackgroundColor(Color.rgb(247, 242, 234))
        }
        root.addView(TextView(this).apply {
            text = "NITRO RUNTIME RESEARCH"
            textSize = 12f
            setTextColor(Color.rgb(49, 112, 163))
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Native capability probe"
            textSize = 26f
            setTextColor(Color.rgb(27, 27, 29))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(14), 0, dp(12))
        })
        val report = runCatching { RuntimeProbe().nativeReport() }
            .getOrElse { "Native module unavailable.\n\n" + it.javaClass.simpleName + ": " + (it.message ?: "Unknown error") }
        root.addView(TextView(this).apply {
            text = report
            textSize = 15f
            setTextColor(Color.rgb(58, 55, 50))
            setLineSpacing(dp(5).toFloat(), 1f)
        })
        root.addView(TextView(this).apply {
            text = "Research milestone only. This does not run iOS, IPA, or Mach-O guest apps. No compatibility claims are made until a real guest runtime passes device tests."
            textSize = 13f
            setTextColor(Color.rgb(100, 94, 86))
            setPadding(0, dp(28), 0, 0)
        })
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
