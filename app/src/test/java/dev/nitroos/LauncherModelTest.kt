package dev.nitroos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherModelTest {
    private val entries = listOf(
        AppIndexEntry("com.whatsapp", "WhatsApp", AppCategory.SOCIAL),
        AppIndexEntry("com.spotify.music", "Spotify", AppCategory.MEDIA),
        AppIndexEntry("com.android.chrome", "Chrome", AppCategory.UTILITIES),
        AppIndexEntry("com.microsoft.office.outlook", "Outlook", AppCategory.PRODUCTIVITY),
        AppIndexEntry("com.king.candycrush", "Candy Crush", AppCategory.GAMES),
        AppIndexEntry("org.example.kite", "Kite", AppCategory.OTHER)
    )

    // ---- AppClassifier ----

    @Test
    fun explicitAndroidCategoryWins() {
        assertEquals(AppCategory.GAMES, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_GAME))
        assertEquals(AppCategory.SOCIAL, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_SOCIAL))
        assertEquals(AppCategory.MEDIA, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_AUDIO))
        assertEquals(AppCategory.MEDIA, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_VIDEO))
        assertEquals(AppCategory.MEDIA, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_IMAGE))
        assertEquals(AppCategory.MEDIA, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_NEWS))
        assertEquals(AppCategory.PRODUCTIVITY, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_PRODUCTIVITY))
        assertEquals(AppCategory.UTILITIES, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_MAPS))
    }

    @Test
    fun explicitUndefinedCategoryFallsBackToNameHeuristics() {
        assertEquals(AppCategory.OTHER, AppClassifier.categorize("com.example.unknown", "Mystery", AppClassifier.CATEGORY_UNDEFINED))
    }

    @Test
    fun packageTokensClassifyApps() {
        assertEquals(AppCategory.SOCIAL, AppClassifier.categorize("com.whatsapp", "WhatsApp"))
        assertEquals(AppCategory.SOCIAL, AppClassifier.categorize("com.android.dialer", "Phone"))
        assertEquals(AppCategory.GAMES, AppClassifier.categorize("com.mojang.minecraftpe", "Minecraft"))
        assertEquals(AppCategory.MEDIA, AppClassifier.categorize("com.google.android.youtube", "YouTube"))
        assertEquals(AppCategory.MEDIA, AppClassifier.categorize("com.spotify.music", "Spotify"))
        assertEquals(AppCategory.PRODUCTIVITY, AppClassifier.categorize("com.microsoft.office.outlook", "Outlook"))
        assertEquals(AppCategory.PRODUCTIVITY, AppClassifier.categorize("com.google.android.keep", "Keep Notes"))
        assertEquals(AppCategory.UTILITIES, AppClassifier.categorize("com.android.chrome", "Chrome"))
        assertEquals(AppCategory.UTILITIES, AppClassifier.categorize("com.android.settings", "Settings"))
        assertEquals(AppCategory.OTHER, AppClassifier.categorize("org.example.kite", "Kite"))
    }

    @Test
    fun labelTokensClassifyWhenPackageIsOpaque() {
        assertEquals(AppCategory.SOCIAL, AppClassifier.categorize("com.vendor.app42", "Instagram"))
        assertEquals(AppCategory.GAMES, AppClassifier.categorize("com.vendor.app43", "Chess"))
        assertEquals(AppCategory.MEDIA, AppClassifier.categorize("com.vendor.app44", "Netflix"))
        assertEquals(AppCategory.PRODUCTIVITY, AppClassifier.categorize("com.vendor.app45", "Calendar"))
        assertEquals(AppCategory.UTILITIES, AppClassifier.categorize("com.vendor.app46", "Calculator"))
    }

    @Test
    fun classificationIsCaseInsensitive() {
        assertEquals(AppCategory.SOCIAL, AppClassifier.categorize("COM.WHATSAPP", "WHATSAPP"))
        assertEquals(AppCategory.MEDIA, AppClassifier.categorize("com.example", "My SPOTIFY Player"))
    }

    @Test
    fun blankNameClassifiesAsOther() {
        assertEquals(AppCategory.OTHER, AppClassifier.categorize("", ""))
    }

    @Test
    fun displayCategoriesContainEveryNonSpecialCategory() {
        val categories = AppClassifier.displayCategories()
        assertEquals(
            listOf(
                AppCategory.SOCIAL, AppCategory.GAMES, AppCategory.MEDIA,
                AppCategory.PRODUCTIVITY, AppCategory.UTILITIES, AppCategory.OTHER
            ),
            categories
        )
    }

    // ---- AppSearch ----

    @Test
    fun filterMatchesLabelCaseInsensitively() {
        val result = AppSearch.filter(entries, "whats", AppCategory.ALL)
        assertEquals(listOf("WhatsApp"), result.map { it.label })
    }

    @Test
    fun filterMatchesPackageName() {
        val result = AppSearch.filter(entries, "spotify", AppCategory.ALL)
        assertEquals(listOf("Spotify"), result.map { it.label })
    }

    @Test
    fun blankQueryReturnsAllSortedByLabel() {
        val result = AppSearch.filter(entries, "   ", AppCategory.ALL)
        assertEquals(listOf("Candy Crush", "Chrome", "Kite", "Outlook", "Spotify", "WhatsApp"), result.map { it.label })
    }

    @Test
    fun filterAppliesCategory() {
        val result = AppSearch.filter(entries, "", AppCategory.MEDIA)
        assertEquals(listOf("Spotify"), result.map { it.label })
    }

    @Test
    fun frequentCategoryOnlyShowsFrequentApps() {
        val result = AppSearch.filter(entries, "", AppCategory.FREQUENT, frequent = setOf("com.android.chrome", "org.example.kite"))
        assertEquals(listOf("Chrome", "Kite"), result.map { it.label })
        assertTrue(AppSearch.filter(entries, "", AppCategory.FREQUENT).isEmpty())
    }

    @Test
    fun hiddenAppsAreAlwaysExcluded() {
        val hidden = setOf("com.spotify.music")
        assertTrue(AppSearch.filter(entries, "spot", AppCategory.ALL, hidden = hidden).isEmpty())
        assertEquals(
            listOf("Candy Crush", "Chrome", "Kite", "Outlook", "WhatsApp"),
            AppSearch.filter(entries, "", AppCategory.ALL, hidden = hidden).map { it.label }
        )
    }

    @Test
    fun queryAndCategoryCombine() {
        val result = AppSearch.filter(entries, "o", AppCategory.UTILITIES)
        assertEquals(listOf("Chrome"), result.map { it.label })
    }

    @Test
    fun categoriesForOmitsEmptyAndHiddenOnlyCategories() {
        val categories = AppSearch.categoriesFor(
            entries,
            frequent = setOf("com.whatsapp", "com.spotify.music", "org.example.kite"),
            hidden = setOf("com.spotify.music", "org.example.kite")
        )
        assertEquals(
            listOf(
                AppCategory.ALL, AppCategory.FREQUENT, AppCategory.SOCIAL,
                AppCategory.GAMES, AppCategory.PRODUCTIVITY, AppCategory.UTILITIES
            ),
            categories
        )
    }

    // ---- GridPolicy ----

    @Test
    fun gridColumnsStayWithinSupportedBounds() {
        for (width in listOf(240, 320, 360, 400, 600, 700, 900, 1400)) {
            for (layout in listOf(null, "Minimal", "Balanced", "Dense", "Unexpected")) {
                val columns = GridPolicy.columns(width, layout)
                assertTrue("columns=$columns for width=$width layout=$layout", columns in 3..8)
            }
        }
    }

    @Test
    fun gridColumnsFollowSavedLayout() {
        assertEquals(3, GridPolicy.columns(400, "Minimal"))
        assertEquals(4, GridPolicy.columns(400, "Balanced"))
        assertEquals(5, GridPolicy.columns(400, "Dense"))
        assertEquals(4, GridPolicy.columns(400, null))
    }

    // ---- WidgetLayout ----

    @Test
    fun normalizeOrderFillsDefaultsAndDropsUnknown() {
        assertEquals(WidgetLayout.defaultOrder, WidgetLayout.normalizeOrder(null))
        assertEquals(WidgetLayout.defaultOrder, WidgetLayout.normalizeOrder("bogus,"))
        assertEquals(
            listOf(WidgetKind.WEATHER, WidgetKind.CLOCK, WidgetKind.CONTROLS),
            WidgetLayout.normalizeOrder("weather, weather, unknown")
        )
        assertEquals(
            listOf(WidgetKind.CONTROLS, WidgetKind.CLOCK, WidgetKind.WEATHER),
            WidgetLayout.normalizeOrder("controls")
        )
    }

    @Test
    fun encodeDecodeOrderRoundTrips() {
        val custom = listOf(WidgetKind.CONTROLS, WidgetKind.WEATHER, WidgetKind.CLOCK)
        val encoded = WidgetLayout.encodeOrder(custom)
        assertEquals("controls,weather,clock", encoded)
        assertEquals(custom, WidgetLayout.normalizeOrder(encoded))
    }

    @Test
    fun disabledWidgetsRoundTripAndIgnoreUnknown() {
        val disabled = setOf(WidgetKind.CLOCK, WidgetKind.CONTROLS)
        assertEquals("clock,controls", WidgetLayout.encodeDisabled(disabled))
        assertEquals(disabled, WidgetLayout.normalizeDisabled("clock,controls,unexpected"))
        assertTrue(WidgetLayout.normalizeDisabled(null).isEmpty())
    }

    @Test
    fun visibleWidgetsRespectOrderAndDisabledSet() {
        val order = listOf(WidgetKind.WEATHER, WidgetKind.CLOCK, WidgetKind.CONTROLS)
        assertEquals(
            listOf(WidgetKind.WEATHER, WidgetKind.CONTROLS),
            WidgetLayout.visible(order, setOf(WidgetKind.CLOCK))
        )
    }

    @Test
    fun moveReordersAndIgnoresInvalidIndexes() {
        val order = WidgetLayout.defaultOrder
        assertEquals(listOf(WidgetKind.WEATHER, WidgetKind.CLOCK, WidgetKind.CONTROLS), WidgetLayout.move(order, 0, 1))
        assertEquals(listOf(WidgetKind.WEATHER, WidgetKind.CONTROLS, WidgetKind.CLOCK), WidgetLayout.move(order, 0, 2))
        assertEquals(order, WidgetLayout.move(order, 1, 1))
        assertEquals(order, WidgetLayout.move(order, -1, 2))
        assertEquals(order, WidgetLayout.move(order, 0, 9))
    }

    @Test
    fun moveNormalizesIncompleteOrders() {
        val partial = listOf(WidgetKind.WEATHER)
        assertEquals(listOf(WidgetKind.CLOCK, WidgetKind.WEATHER, WidgetKind.CONTROLS), WidgetLayout.move(partial, 0, 1))
    }

    @Test
    fun setVisibleAddsAndRemovesFromDisabled() {
        val hidden = setOf(WidgetKind.CLOCK)
        assertEquals(setOf(WidgetKind.CLOCK, WidgetKind.WEATHER),
            WidgetLayout.setVisible(hidden, WidgetKind.WEATHER, false))
        assertEquals(emptySet<WidgetKind>(),
            WidgetLayout.setVisible(hidden, WidgetKind.CLOCK, true))
    }

    @Test
    fun widgetKindLookupIsCaseInsensitiveAndTrimmed() {
        assertEquals(WidgetKind.WEATHER, WidgetKind.fromId(" Weather "))
        assertEquals(null, WidgetKind.fromId("clocks"))
        assertEquals(null, WidgetKind.fromId(null))
    }

    // ---- LaunchCounts ----

    @Test
    fun decodeSkipsMalformedEntriesAndClampsCounts() {
        val decoded = LaunchCounts.decode("com.a:3;broken;com.b:-2;com.c:notanumber;:4;com.d:12000;;com.e:1")
        assertEquals(mapOf("com.a" to 3, "com.d" to 9999, "com.e" to 1), decoded)
        assertTrue(LaunchCounts.decode(null).isEmpty())
        assertTrue(LaunchCounts.decode("").isEmpty())
    }

    @Test
    fun encodeSortsByCountThenPackageAndSkipsInvalid() {
        val encoded = LaunchCounts.encode(
            linkedMapOf("z.pkg" to 2, "a.pkg" to 2, "top.pkg" to 9, "zero.pkg" to 0, " " to 5)
        )
        assertEquals("top.pkg:9;a.pkg:2;z.pkg:2", encoded)
    }

    @Test
    fun recordIncrementsAndIgnoresBlank() {
        val start = mapOf("com.a" to 2)
        assertEquals(mapOf("com.a" to 3), LaunchCounts.record(start, "com.a"))
        assertEquals(start, LaunchCounts.record(start, ""))
        assertEquals(start, LaunchCounts.record(start, "   "))
        assertEquals(mapOf("com.b" to 1), LaunchCounts.record(emptyMap(), "com.b"))
    }

    @Test
    fun topReturnsMostUsedWithDeterministicTieBreak() {
        val counts = mapOf("com.b" to 2, "com.a" to 2, "com.c" to 7, "com.d" to 0)
        assertEquals(listOf("com.c", "com.a", "com.b"), LaunchCounts.top(counts, 3))
        assertEquals(listOf("com.c", "com.a"), LaunchCounts.top(counts, 2))
        assertTrue(LaunchCounts.top(counts, 0).isEmpty())
        assertTrue(LaunchCounts.top(emptyMap(), 5).isEmpty())
    }

    // ---- WeatherCodes ----

    @Test
    fun weatherCodeGroupsMapToConditions() {
        assertEquals(WeatherCondition.CLEAR, WeatherCodes.condition(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCodes.condition(1))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCodes.condition(2))
        assertEquals(WeatherCondition.CLOUDY, WeatherCodes.condition(3))
        assertEquals(WeatherCondition.FOG, WeatherCodes.condition(45))
        assertEquals(WeatherCondition.FOG, WeatherCodes.condition(48))
        for (code in listOf(51, 53, 55, 56, 57)) assertEquals(WeatherCondition.DRIZZLE, WeatherCodes.condition(code))
        for (code in listOf(61, 63, 65, 66, 67, 80, 81, 82)) assertEquals(WeatherCondition.RAIN, WeatherCodes.condition(code))
        for (code in listOf(71, 73, 75, 77, 85, 86)) assertEquals(WeatherCondition.SNOW, WeatherCodes.condition(code))
        for (code in listOf(95, 96, 99)) assertEquals(WeatherCondition.THUNDER, WeatherCodes.condition(code))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCodes.condition(null))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCodes.condition(-1))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCodes.condition(42))
    }

    @Test
    fun temperatureAndWindFormattingIsStable() {
        assertEquals("23°", WeatherCodes.temperature(23.4))
        assertEquals("-5°", WeatherCodes.temperature(-5.2))
        assertEquals("--°", WeatherCodes.temperature(Double.NaN))
        assertEquals("--°", WeatherCodes.temperature(Double.POSITIVE_INFINITY))
        assertEquals("14 km/h", WeatherCodes.wind(13.6))
        assertEquals("--", WeatherCodes.wind(Double.NaN))
    }

    @Test
    fun stalenessUsesThreeHourThreshold() {
        val now = 1_000_000_000_000L
        val threeHours = 3 * 60 * 60 * 1000L
        assertTrue(WeatherCodes.stale(0L, now))
        assertTrue(WeatherCodes.stale(now + 1L, now))
        assertFalse(WeatherCodes.stale(now, now))
        assertFalse(WeatherCodes.stale(now - threeHours, now))
        assertTrue(WeatherCodes.stale(now - threeHours - 1L, now))
    }

    // ---- CallFormat ----

    @Test
    fun callDurationFormatsMinutesAndHours() {
        assertEquals("00:00", CallFormat.duration(0))
        assertEquals("00:09", CallFormat.duration(9))
        assertEquals("01:05", CallFormat.duration(65))
        assertEquals("59:59", CallFormat.duration(3599))
        assertEquals("1:00:00", CallFormat.duration(3600))
        assertEquals("1:01:01", CallFormat.duration(3661))
        assertEquals("00:00", CallFormat.duration(-8))
    }

    @Test
    fun callDisplayNamePrefersNameThenHandleThenFallback() {
        assertEquals("Asha Rao", CallFormat.displayName(" Asha Rao ", "+15550100"))
        assertEquals("+15550100", CallFormat.displayName("   ", " +15550100 "))
        assertEquals("+15550100", CallFormat.displayName(null, "+15550100"))
        assertEquals("Unknown caller", CallFormat.displayName(null, null))
        assertEquals("Unknown caller", CallFormat.displayName("", "  "))
    }

    @Test
    fun callInitialFindsFirstLetterOrDigit() {
        assertEquals("A", CallFormat.initial("Asha"))
        assertEquals("4", CallFormat.initial("  +44 7700"))
        assertEquals("?", CallFormat.initial(""))
        assertEquals("?", CallFormat.initial("   + "))
    }
}
