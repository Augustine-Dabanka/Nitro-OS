package dev.nitroos

data class EnvironmentProfile(val id: String, val name: String, val description: String, val category: String)

object EnvironmentCatalog {
    val profiles = listOf(
        EnvironmentProfile("stock", "Stock Android", "A restrained, familiar Android interface.", "BASELINE"),
        EnvironmentProfile("oneui", "One UI-inspired", "A large-screen-friendly interface concept.", "DESIGN STUDY"),
        EnvironmentProfile("xos", "XOS-inspired", "A custom Android interface concept.", "DESIGN STUDY"),
        EnvironmentProfile("hios", "HiOS-inspired", "A custom Android interface concept.", "DESIGN STUDY"),
        EnvironmentProfile("ios-inspired", "iOS-inspired", "An iPhone-inspired home screen, app grid, dock and interaction study built on Android APIs.", "ANDROID EXPERIENCE")
    )
}
