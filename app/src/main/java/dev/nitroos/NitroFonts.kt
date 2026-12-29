package dev.nitroos

import android.content.Context
import android.graphics.Typeface
import java.util.concurrent.ConcurrentHashMap

/**
 * Typeface selection shared by every NITRO screen. "Metropolis" bundles the public-domain
 * geometric sans (see third_party/Metropolis/UNLICENSE.txt) and falls back to the platform
 * sans-serif family if the resource cannot be loaded. "System" keeps the stock Android font.
 */
object NitroFonts {
    const val SYSTEM = "System"
    const val METROPOLIS = "Metropolis"

    val families = listOf(SYSTEM, METROPOLIS)

    private val cache = ConcurrentHashMap<String, Typeface>()

    fun normalize(value: String?): String = if (value == METROPOLIS) METROPOLIS else SYSTEM

    fun typeface(context: Context, light: Boolean = false, medium: Boolean = false, bold: Boolean = false): Typeface {
        val family = NitroSetupPreferences.font(context)
        if (family != METROPOLIS) return system(light, medium, bold)
        val weight = when {
            light -> "light"
            bold -> "bold"
            medium -> "medium"
            else -> "regular"
        }
        val key = "metropolis:$weight"
        cache[key]?.let { return it }
        val resolved = runCatching {
            val resId = when (weight) {
                "light" -> R.font.metropolis_light
                "bold" -> R.font.metropolis_semibold
                "medium" -> R.font.metropolis_medium
                else -> R.font.metropolis_regular
            }
            context.resources.getFont(resId)
        }.getOrNull() ?: return system(light, medium, bold)
        cache[key] = resolved
        return resolved
    }

    private fun system(light: Boolean, medium: Boolean, bold: Boolean): Typeface = when {
        bold -> Typeface.create("sans-serif", Typeface.BOLD)
        light -> Typeface.create("sans-serif-light", Typeface.NORMAL)
        medium -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        else -> Typeface.create("sans-serif", Typeface.NORMAL)
    }
}
