package dev.nitroos

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView

/**
 * Manual city picker for live Open-Meteo weather. No device location is requested:
 * the user searches by name, chooses a result, and only that city is stored.
 */
class NitroWeatherCityActivity : NitroBaseActivity() {
    private lateinit var overlay: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var resultsContainer: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var currentCard: LinearLayout
    private lateinit var progress: ProgressBar

    private var repo: NitroWeatherRepository? = null
    private val handler = Handler(Looper.getMainLooper())
    private var searchToken = 0
    private var searching = false
    private var lastQuery = ""
    private var wallpaperTint: Int = NitroTints.weather
    private val debounce = Runnable { runSearch(searchInput.text?.toString().orEmpty()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = NitroWeatherRepository(this)
        this.repo = repo
        val backdrop = NitroBackdrop.load(this, darkTheme)
        wallpaperTint = backdrop.tint
        buildRoot(backdrop)
        renderCurrentCity()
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
            setPadding(dp(16), dp(8), dp(18), dp(8))
        }
        top.addView(NitroUi.iconButton(this, darkTheme, palette, NitroIcon.BACK, "Back") { finish() },
            LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(8) })
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(NitroUi.text(this, "Weather city", 22f, palette.ink, medium = true))
        titles.addView(NitroUi.text(this, "Open-Meteo · no location access requested", 11.5f, palette.soft).apply {
            setPadding(0, dp(2), 0, 0)
        })
        top.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        overlay.addView(top)

        val searchWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.glass(this@NitroWeatherCityActivity, darkTheme, wallpaperTint, 0.22f, 26, 1.0f)
            setPadding(dp(16), 0, dp(6), 0)
        }
        searchWrap.addView(NitroIconView(this).apply { icon = NitroIcon.SEARCH; tint = palette.soft },
            LinearLayout.LayoutParams(dp(20), dp(20)))
        searchInput = EditText(this).apply {
            hint = "Type a city name"
            setHintTextColor(palette.faint)
            setTextColor(palette.ink)
            textSize = 15.5f
            background = null
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(10), 0, dp(6), 0)
            includeFontPadding = false
            contentDescription = "Search for a city"
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    handler.removeCallbacks(debounce)
                    val text = s?.toString().orEmpty()
                    if (text.trim().length < 2) {
                        searchToken++
                        searching = false
                        lastQuery = ""
                        progress.visibility = View.GONE
                        showHint("Type at least two letters to search for a city.")
                    } else {
                        handler.postDelayed(debounce, 420L)
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    handler.removeCallbacks(debounce)
                    runSearch(text?.toString().orEmpty())
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.hideSoftInputFromWindow(windowToken, 0)
                    true
                } else false
            }
        }
        searchWrap.addView(searchInput, LinearLayout.LayoutParams(0, dp(50), 1f))
        overlay.addView(searchWrap, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
        ).apply { leftMargin = dp(18); rightMargin = dp(18) })

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = false
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(24))
        }
        currentCard = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(currentCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        }
        progress = ProgressBar(this).apply {
            isIndeterminate = true
            indeterminateTintList = ColorStateList.valueOf(palette.ink)
            visibility = View.GONE
        }
        statusRow.addView(progress, LinearLayout.LayoutParams(dp(26), dp(26)).apply { rightMargin = dp(10) })
        statusText = NitroUi.text(this, "", 13.5f, palette.soft)
        statusRow.addView(statusText)
        body.addView(statusRow)

        resultsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(resultsContainer, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        scroll.addView(body, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        overlay.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        showHint("Search for your city. Your phone's location is never requested.")
    }

    private fun showHint(message: String) {
        statusText.text = message
        resultsContainer.removeAllViews()
    }

    private fun renderCurrentCity() {
        currentCard.removeAllViews()
        val city = NitroHomeStore.city(this)
        if (city == null) {
            currentCard.visibility = View.GONE
            return
        }
        currentCard.visibility = View.VISIBLE
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NitroUi.glass(this@NitroWeatherCityActivity, darkTheme, wallpaperTint, 0.3f, 26, 1.0f)
            setPadding(dp(16), dp(12), dp(10), dp(12))
        }
        card.addView(NitroIconView(this).apply { icon = NitroIcon.LOCATION; tint = palette.ink },
            LinearLayout.LayoutParams(dp(24), dp(24)).apply { rightMargin = dp(12) })
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(NitroUi.text(this, "Current city", 11f, palette.soft, medium = true))
        texts.addView(NitroUi.text(this, city.displayName(), 16f, palette.ink, medium = true).apply {
            setPadding(0, dp(2), 0, 0)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        card.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val remove = NitroUi.pillButton(this, darkTheme, palette, "Remove") {
            if (NitroHomeStore.clearCity(this)) {
                renderCurrentCity()
                android.widget.Toast.makeText(this, "City removed. Weather will ask for a city again.",
                    android.widget.Toast.LENGTH_SHORT).show()
            } else {
                android.widget.Toast.makeText(this, "Couldn't remove the saved city.",
                    android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        card.addView(remove, LinearLayout.LayoutParams(dp(92), dp(44)))
        currentCard.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
    }

    private fun runSearch(raw: String) {
        val query = raw.trim()
        if (query.length < 2) {
            showHint("Type at least two letters to search for a city.")
            return
        }
        val repository = repo ?: return
        val token = ++searchToken
        searching = true
        lastQuery = query
        progress.visibility = View.VISIBLE
        statusText.text = "Searching for \"$query\"…"
        resultsContainer.removeAllViews()
        repository.searchCities(query) { result ->
            if (isFinishing || isDestroyed || token != searchToken) return@searchCities
            searching = false
            progress.visibility = View.GONE
            result.onSuccess { cities -> renderResults(query, cities) }
                .onFailure { error ->
                    statusText.text = NitroWeatherRepository.friendlyError(error)
                    resultsContainer.removeAllViews()
                    val retry = NitroUi.pillButton(this, darkTheme, palette, "Retry", primary = true) {
                        runSearch(query)
                    }
                    val row = LinearLayout(this).apply {
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(0, dp(12), 0, dp(8))
                    }
                    row.addView(retry, LinearLayout.LayoutParams(dp(150), dp(46)))
                    resultsContainer.addView(row)
                }
        }
    }

    private fun renderResults(query: String, cities: List<WeatherCity>) {
        resultsContainer.removeAllViews()
        if (cities.isEmpty()) {
            statusText.text = "No cities found for \"$query\". Check the spelling or try a nearby larger town."
            return
        }
        statusText.text = "${cities.size} result${if (cities.size == 1) "" else "s"} · tap to use a city"
        cities.forEach { city ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(13), dp(12), dp(13))
                isClickable = true
                isFocusable = true
                contentDescription = "Use ${city.displayName()} for weather"
                background = NitroUi.rippleWrap(
                    NitroUi.glass(this@NitroWeatherCityActivity, darkTheme, wallpaperTint, 0.16f, 22, 0.96f),
                    NitroUi.withAlpha(palette.ink, 36)
                )
                setOnClickListener { choose(city) }
                NitroMotion.press(this, scale = 0.965f)
            }
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(NitroUi.text(this, city.name, 16f, palette.ink, medium = true))
            val subtitle = listOf(city.region, city.country).filter { it.isNotBlank() }.distinct().joinToString(", ")
            if (subtitle.isNotEmpty()) {
                texts.addView(NitroUi.text(this, subtitle, 12.5f, palette.soft).apply {
                    setPadding(0, dp(2), 0, 0)
                })
            }
            card.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(NitroIconView(this).apply { icon = NitroIcon.CHEVRON_RIGHT; tint = palette.faint },
                LinearLayout.LayoutParams(dp(20), dp(20)))
            resultsContainer.addView(card, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) })
        }
    }

    private fun choose(city: WeatherCity) {
        if (!NitroHomeStore.saveCity(this, city)) {
            android.widget.Toast.makeText(this, "Couldn't save that city. Please try again.",
                android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_CITY, city.displayName()))
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        repo?.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_CITY = "city_name"
    }
}
