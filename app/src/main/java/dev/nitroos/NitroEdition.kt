package dev.nitroos

/**
 * Describes which artifact this build is. Each edition is selected by a Gradle product
 * flavor (see app/build.gradle.kts), so the label, manifest components and behavior can
 * never drift apart at runtime.
 *
 * TV builds are genuinely TV-only packages, but "NITRO TV OS Experience" is still an
 * app shell on top of Android TV — never firmware or a ROM.
 */
object NitroEdition {
    const val MOBILE = "mobile"
    const val TV_LAUNCHER = "tvlauncher"
    const val TV_OS = "tvos"

    val id: String get() = BuildConfig.EDITION
    val isTvOnly: Boolean get() = id != MOBILE
    val isTvOs: Boolean get() = id == TV_OS

    val productName: String
        get() = when (id) {
            TV_OS -> "NITRO TV OS Experience"
            TV_LAUNCHER -> "NITRO TV Launcher"
            else -> "NITRO Mobile"
        }

    val tvBadge: String
        get() = if (isTvOs) "TV OS SHELL · PREVIEW" else "TV GLASS LAUNCHER"
}
