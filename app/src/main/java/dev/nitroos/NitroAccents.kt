package dev.nitroos

/** Curated accent families that tint glass cards, chips, the island and ambient light. */
data class NitroAccent(
    val id: String,
    val label: String,
    val primary: Int,
    val secondary: Int,
    val onColor: Int
)

object NitroAccents {
    const val DEFAULT = "aurora"

    val all: List<NitroAccent> = listOf(
        NitroAccent(DEFAULT, "Aurora", NitroUi.rgb(116, 104, 255), NitroUi.rgb(48, 208, 255), NitroUi.rgb(255, 255, 255)),
        NitroAccent("sunset", "Sunset", NitroUi.rgb(232, 72, 92), NitroUi.rgb(245, 158, 66), NitroUi.rgb(255, 255, 255)),
        NitroAccent("ocean", "Ocean", NitroUi.rgb(30, 143, 255), NitroUi.rgb(43, 217, 200), NitroUi.rgb(255, 255, 255)),
        NitroAccent("mint", "Mint", NitroUi.rgb(18, 184, 134), NitroUi.rgb(140, 227, 90), NitroUi.rgb(6, 20, 15)),
        NitroAccent("rose", "Rose", NitroUi.rgb(229, 72, 154), NitroUi.rgb(183, 108, 255), NitroUi.rgb(255, 255, 255)),
        NitroAccent("gold", "Gold", NitroUi.rgb(240, 164, 28), NitroUi.rgb(255, 122, 69), NitroUi.rgb(26, 18, 4))
    )

    fun normalize(value: String?): String = if (all.any { it.id == value }) value!! else DEFAULT

    fun current(context: android.content.Context): NitroAccent =
        find(NitroSetupPreferences.accent(context))

    fun find(id: String?): NitroAccent = all.firstOrNull { it.id == id } ?: all.first()

    fun apply(base: NitroPalette, accent: NitroAccent): NitroPalette = base.copy(
        accent = accent.primary,
        accentSecond = accent.secondary,
        accentBg = accent.primary,
        onAccent = accent.onColor
    )

    fun lighten(color: Int, amount: Float): Int = NitroUi.blend(color, NitroUi.rgb(255, 255, 255), amount)

    /** Colour for text drawn directly on the dark island card. */
    fun onDark(color: Int): Int = NitroUi.blend(color, NitroUi.rgb(255, 255, 255), 0.28f)
}
