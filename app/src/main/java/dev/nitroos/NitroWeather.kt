package dev.nitroos

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.Executors

class WeatherException(message: String) : Exception(message)

/**
 * Live weather from Open-Meteo (forecast + city geocoding). NITRO deliberately does not
 * request device location: the user chooses a city and the result is cached locally so
 * offline states remain useful. All network work happens on a private background thread.
 */
class NitroWeatherRepository(context: Context) {
    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun cached(): WeatherSnapshot? = NitroHomeStore.weather(appContext)
    fun city(): WeatherCity? = NitroHomeStore.city(appContext)

    fun refresh(city: WeatherCity, callback: (Result<WeatherSnapshot>) -> Unit) {
        executor.execute {
            val result = runCatching { fetchForecast(city) }
            result.onSuccess { snapshot -> NitroHomeStore.saveWeather(appContext, snapshot) }
            main.post { callback(result) }
        }
    }

    fun searchCities(query: String, callback: (Result<List<WeatherCity>>) -> Unit) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            callback(Result.success(emptyList()))
            return
        }
        executor.execute {
            val result = runCatching { fetchCities(trimmed) }
            main.post { callback(result) }
        }
    }

    fun shutdown() {
        executor.shutdownNow()
    }

    private fun fetchForecast(city: WeatherCity): WeatherSnapshot {
        val lat = String.format(Locale.US, "%.4f", city.latitude)
        val lon = String.format(Locale.US, "%.4f", city.longitude)
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,is_day,wind_speed_10m" +
            "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1"
        val body = httpGet(url)
        val root = runCatching { JSONObject(body) }.getOrElse { throw WeatherException("Weather service returned unreadable data.") }
        val current = root.optJSONObject("current") ?: throw WeatherException("Weather service returned incomplete data.")
        val temp = current.optDouble("temperature_2m", Double.NaN)
        val feels = current.optDouble("apparent_temperature", Double.NaN)
        val wind = current.optDouble("wind_speed_10m", 0.0)
        if (!temp.isFinite() || !feels.isFinite()) throw WeatherException("Weather service returned incomplete data.")
        val daily = root.optJSONObject("daily")
        val highs = daily?.optJSONArray("temperature_2m_max")
        val lows = daily?.optJSONArray("temperature_2m_min")
        val high = highs?.optDouble(0, temp)?.takeIf { it.isFinite() } ?: temp
        val low = lows?.optDouble(0, temp)?.takeIf { it.isFinite() } ?: temp
        return WeatherSnapshot(
            cityName = city.displayName(),
            temperatureC = temp,
            feelsLikeC = feels,
            highC = high,
            lowC = low,
            windKmh = if (wind.isFinite()) wind.coerceAtLeast(0.0) else 0.0,
            humidity = current.optInt("relative_humidity_2m", 0).coerceIn(0, 100),
            weatherCode = current.optInt("weather_code", -1),
            isDay = current.optInt("is_day", 1) == 1,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun fetchCities(query: String): List<WeatherCity> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val body = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json")
        val root = runCatching { JSONObject(body) }.getOrElse { throw WeatherException("City search returned unreadable data.") }
        val results = root.optJSONArray("results") ?: return emptyList()
        val cities = ArrayList<WeatherCity>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val name = item.optString("name", "").trim()
            val lat = item.optDouble("latitude", Double.NaN)
            val lon = item.optDouble("longitude", Double.NaN)
            if (name.isEmpty() || !lat.isFinite() || !lon.isFinite()) continue
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue
            cities += WeatherCity(
                name = name,
                region = item.optString("admin1", "").trim(),
                country = item.optString("country", "").trim(),
                latitude = lat,
                longitude = lon
            )
        }
        return cities
    }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NitroMobile/0.2 (Android)")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw WeatherException("Weather service returned an error ($code).")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        fun friendlyError(error: Throwable): String = when (error) {
            is WeatherException -> error.message ?: "Weather service returned an error."
            is UnknownHostException -> "No internet connection. Connect and try again."
            is SocketTimeoutException -> "The weather service timed out. Try again."
            is IOException -> "Couldn't reach the weather service. Check your connection and try again."
            else -> "Couldn't load weather right now. Please try again."
        }
    }
}
