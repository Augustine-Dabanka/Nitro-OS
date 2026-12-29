package dev.nitroos

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure launcher domain logic. This file deliberately has no Android imports so the
 * behaviour used by the glass launcher, app library, widget editor and call screen
 * can be verified with fast JVM tests.
 */

enum class AppCategory(val label: String) {
    ALL("All"),
    FREQUENT("Frequent"),
    SOCIAL("Social"),
    GAMES("Games"),
    MEDIA("Media"),
    PRODUCTIVITY("Work"),
    UTILITIES("Tools"),
    OTHER("Other")
}

data class AppIndexEntry(
    val packageName: String,
    val label: String,
    val category: AppCategory
)

object AppClassifier {
    // Values mirror android.content.pm.ApplicationInfo.CATEGORY_* without importing Android.
    const val CATEGORY_UNDEFINED = -1
    const val CATEGORY_GAME = 0
    const val CATEGORY_AUDIO = 1
    const val CATEGORY_VIDEO = 2
    const val CATEGORY_IMAGE = 3
    const val CATEGORY_SOCIAL = 4
    const val CATEGORY_NEWS = 5
    const val CATEGORY_MAPS = 6
    const val CATEGORY_PRODUCTIVITY = 7
    const val CATEGORY_ACCESSIBILITY = 8

    private val social = setOf(
        "whatsapp", "telegram", "instagram", "facebook", "messenger", "signal", "discord",
        "snapchat", "tiktok", "twitter", "linkedin", "threads", "sms", "messages", "messaging",
        "dialer", "phone", "contacts", "mastodon", "bluesky", "wechat", "viber", "line"
    )
    private val games = setOf(
        "game", "games", "gaming", "pubg", "freefire", "minecraft", "roblox", "candy", "clash",
        "among", "brawl", "genshin", "pokemon", "chess", "fortnite", "stumble", "ludo", "sudoku"
    )
    private val media = setOf(
        "youtube", "spotify", "netflix", "music", "video", "gallery", "photos", "camera",
        "podcast", "podcasts", "radio", "vlc", "twitch", "primevideo", "disney", "media",
        "player", "movies", "shazam", "audible", "recorder"
    )
    private val productivity = setOf(
        "gmail", "mail", "outlook", "calendar", "docs", "drive", "sheets", "slides", "notes",
        "keep", "office", "word", "excel", "powerpoint", "slack", "teams", "zoom", "meet",
        "notion", "trello", "asana", "files", "file", "docs", "dropbox", "todo", "tasks"
    )
    private val utilities = setOf(
        "clock", "calculator", "weather", "settings", "browser", "chrome", "firefox", "opera",
        "brave", "edge", "store", "play", "compass", "scanner", "maps", "navigation", "wallet",
        "tools", "utility", "utilities", "vpn", "translate", "keyboard", "cleaner"
    )

    fun categorize(packageName: String, label: String, androidCategory: Int = CATEGORY_UNDEFINED): AppCategory {
        // An explicit category published by the app is the strongest signal.
        when (androidCategory) {
            CATEGORY_GAME -> return AppCategory.GAMES
            CATEGORY_SOCIAL -> return AppCategory.SOCIAL
            CATEGORY_AUDIO, CATEGORY_VIDEO, CATEGORY_IMAGE, CATEGORY_NEWS -> return AppCategory.MEDIA
            CATEGORY_MAPS -> return AppCategory.UTILITIES
            CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
        }
        val tokens = tokens(packageName) + tokens(label)
        return when {
            tokens.any { it in social } -> AppCategory.SOCIAL
            tokens.any { it in games } -> AppCategory.GAMES
            tokens.any { it in media } -> AppCategory.MEDIA
            tokens.any { it in productivity } -> AppCategory.PRODUCTIVITY
            tokens.any { it in utilities } -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }

    fun displayCategories(): List<AppCategory> = listOf(
        AppCategory.SOCIAL, AppCategory.GAMES, AppCategory.MEDIA,
        AppCategory.PRODUCTIVITY, AppCategory.UTILITIES, AppCategory.OTHER
    )

    private fun tokens(value: String): List<String> =
        value.lowercase(Locale.US).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
}

object AppSearch {
    fun filter(
        items: List<AppIndexEntry>,
        query: String,
        category: AppCategory,
        frequent: Set<String> = emptySet(),
        hidden: Set<String> = emptySet()
    ): List<AppIndexEntry> {
        val needle = query.trim().lowercase(Locale.US)
        return items.asSequence()
            .filter { it.packageName !in hidden }
            .filter { item ->
                when (category) {
                    AppCategory.ALL -> true
                    AppCategory.FREQUENT -> item.packageName in frequent
                    else -> item.category == category
                }
            }
            .filter { item ->
                needle.isEmpty() ||
                    item.label.lowercase(Locale.US).contains(needle) ||
                    item.packageName.lowercase(Locale.US).contains(needle) ||
                    item.category.label.lowercase(Locale.US).contains(needle)
            }
            .sortedWith { a, b -> a.label.compareTo(b.label, ignoreCase = true) }
            .toList()
    }

    fun categoriesFor(items: List<AppIndexEntry>, frequent: Set<String>, hidden: Set<String>): List<AppCategory> {
        val visible = items.filter { it.packageName !in hidden }
        val result = mutableListOf(AppCategory.ALL)
        if (visible.any { it.packageName in frequent }) result += AppCategory.FREQUENT
        for (category in AppClassifier.displayCategories()) {
            if (visible.any { it.category == category }) result += category
        }
        return result
    }
}

object GridPolicy {
    fun columns(widthDp: Int, layout: String?): Int =
        DeviceLayoutPolicy.columnsForLayout(layout, widthDp).coerceIn(3, 8)
}

enum class WidgetKind(val id: String, val title: String, val description: String) {
    CLOCK("clock", "Clock", "Large live time and date"),
    WEATHER("weather", "Weather", "Live conditions for your city"),
    CONTROLS("controls", "Quick controls", "Flashlight switch and host shortcuts");

    companion object {
        fun fromId(value: String?): WidgetKind? = entries.firstOrNull { it.id == value?.trim()?.lowercase(Locale.US) }
    }
}

object WidgetLayout {
    val defaultOrder: List<WidgetKind> = listOf(WidgetKind.CLOCK, WidgetKind.WEATHER, WidgetKind.CONTROLS)

    fun normalizeOrder(raw: String?): List<WidgetKind> {
        val parsed = raw.orEmpty().split(',').mapNotNull { WidgetKind.fromId(it) }.distinct()
        return parsed + defaultOrder.filterNot { it in parsed }
    }

    fun encodeOrder(order: List<WidgetKind>): String =
        normalizeOrder(order.joinToString(",") { it.id }).joinToString(",") { it.id }

    fun normalizeDisabled(raw: String?): Set<WidgetKind> =
        raw.orEmpty().split(',').mapNotNull { WidgetKind.fromId(it) }.toSet()

    fun encodeDisabled(disabled: Set<WidgetKind>): String =
        disabled.sortedBy { it.ordinal }.joinToString(",") { it.id }

    fun visible(order: List<WidgetKind>, disabled: Set<WidgetKind>): List<WidgetKind> =
        normalizeOrder(order.joinToString(",") { it.id }).filterNot { it in disabled }

    fun move(order: List<WidgetKind>, from: Int, to: Int): List<WidgetKind> {
        val current = normalizeOrder(order.joinToString(",") { it.id }).toMutableList()
        if (from !in current.indices || to !in current.indices || from == to) return current
        val item = current.removeAt(from)
        current.add(to, item)
        return current
    }

    fun setVisible(disabled: Set<WidgetKind>, kind: WidgetKind, visible: Boolean): Set<WidgetKind> =
        if (visible) disabled - kind else disabled + kind
}

object LaunchCounts {
    private const val MAX_ENTRIES = 80
    private const val MAX_COUNT = 9999

    fun decode(raw: String?): Map<String, Int> {
        val result = LinkedHashMap<String, Int>()
        raw.orEmpty().split(';').forEach { part ->
            val separator = part.lastIndexOf(':')
            if (separator <= 0) return@forEach
            val key = part.substring(0, separator).trim()
            val count = part.substring(separator + 1).trim().toIntOrNull() ?: return@forEach
            if (key.isNotEmpty() && count > 0) result[key] = count.coerceAtMost(MAX_COUNT)
        }
        return result
    }

    fun encode(counts: Map<String, Int>): String =
        counts.entries
            .filter { it.key.isNotBlank() && it.value > 0 }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(MAX_ENTRIES)
            .joinToString(";") { "${it.key}:${it.value.coerceAtMost(MAX_COUNT)}" }

    fun record(counts: Map<String, Int>, packageName: String): Map<String, Int> {
        if (packageName.isBlank()) return counts
        val updated = LinkedHashMap(counts)
        updated[packageName] = ((updated[packageName] ?: 0) + 1).coerceAtMost(MAX_COUNT)
        return decode(encode(updated))
    }

    fun top(counts: Map<String, Int>, limit: Int): List<String> {
        if (limit <= 0) return emptyList()
        return counts.entries
            .filter { it.key.isNotBlank() && it.value > 0 }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { it.key }
    }
}

enum class WeatherCondition(val label: String) {
    CLEAR("Clear"),
    PARTLY_CLOUDY("Partly cloudy"),
    CLOUDY("Cloudy"),
    FOG("Fog"),
    DRIZZLE("Drizzle"),
    RAIN("Rain"),
    SNOW("Snow"),
    THUNDER("Thunderstorm"),
    UNKNOWN("Weather")
}

object WeatherCodes {
    fun condition(code: Int?): WeatherCondition = when (code) {
        0 -> WeatherCondition.CLEAR
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDER
        else -> WeatherCondition.UNKNOWN
    }

    fun temperature(celsius: Double): String =
        if (celsius.isFinite()) "${celsius.roundToInt()}°" else "--°"

    fun wind(kmh: Double): String =
        if (kmh.isFinite()) "${kmh.roundToInt()} km/h" else "--"

    fun stale(updatedAt: Long, now: Long, maxAgeMs: Long = 3 * 60 * 60 * 1000L): Boolean =
        updatedAt <= 0L || now < updatedAt || now - updatedAt > maxAgeMs
}

object CallFormat {
    fun duration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun displayName(callerName: String?, handle: String?): String =
        callerName?.trim()?.takeIf { it.isNotEmpty() }
            ?: handle?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Unknown caller"

    fun initial(name: String): String =
        name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "?"
}
