package dev.nitroos

import android.app.Activity
import android.content.Context
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * JVM-side startup smoke tests. Unlike the pure JVM policy tests these inflate and
 * lay out every entry screen with real Android resources, catching startup crashes
 * without needing a connected device. [StartupSmokeTest] remains the on-device check.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StartupRenderTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun clearSetupState() {
        context.getSharedPreferences(NitroSetupPreferences.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun clearSetupStateAfter() {
        context.getSharedPreferences(NitroSetupPreferences.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun completeSetup(theme: String = NitroSetupPreferences.THEME_SYSTEM) {
        assertTrue(
            NitroSetupPreferences.complete(
                context,
                theme,
                NitroSetupPreferences.LAYOUT_BALANCED,
                NitroSetupPreferences.ICON_ADAPTIVE,
                NitroSetupPreferences.CLOCK_DIGITAL
            )
        )
        assertTrue(NitroSetupPreferences.setAccent(context, NitroAccents.DEFAULT))
    }

    private fun launch(activityClass: Class<out Activity>): Activity {
        val controller = Robolectric.buildActivity(activityClass).setup()
        val activity = controller.get()
        assertNotNull("${activityClass.simpleName} should have a content view", activity.findViewById(android.R.id.content))
        return activity
    }

    @Test
    fun onboardingRendersOnFreshInstall() {
        val activity = launch(NitroOnboardingActivity::class.java)
        assertFalse("Onboarding must stay open on a fresh install", activity.isFinishing)
    }

    @Test
    fun launcherEntryRoutesFreshInstallToOnboarding() {
        val activity = launch(MainActivity::class.java)
        val next = Shadows.shadowOf(activity).nextStartedActivity
        assertNotNull("MainActivity should start onboarding on a fresh install", next)
        assertTrue(next.component?.className == NitroOnboardingActivity::class.java.name)
    }

    @Test
    fun companionHubRendersAfterSetup() {
        completeSetup(NitroSetupPreferences.THEME_SYSTEM)
        launch(MainActivity::class.java)
    }

    @Test
    fun homeLauncherRendersAfterSetup() {
        completeSetup(NitroSetupPreferences.THEME_DARK)
        launch(NitroHomeActivity::class.java)
    }

    @Test
    fun libraryAndSettingsRenderAfterSetup() {
        completeSetup(NitroSetupPreferences.THEME_LIGHT)
        launch(NitroLibraryActivity::class.java)
        launch(NitroSettingsActivity::class.java)
        launch(NitroWeatherCityActivity::class.java)
    }

    @Test
    fun dialerRendersAfterSetup() {
        completeSetup(NitroSetupPreferences.THEME_SYSTEM)
        launch(NitroDialerActivity::class.java)
    }

    @Test
    fun smartHomeRendersWithGlassIconsAndMetropolis() {
        completeSetup(NitroSetupPreferences.THEME_DARK)
        assertTrue(NitroSetupPreferences.setIconStyle(context, NitroSetupPreferences.ICON_GLASS))
        assertTrue(NitroSetupPreferences.setFont(context, NitroFonts.METROPOLIS))
        assertTrue(NitroSetupPreferences.setHomeStyle(context, NitroSetupPreferences.HOME_SMART))
        launch(NitroHomeActivity::class.java)
    }

    @Test
    fun classicHomeRendersWithCircularIcons() {
        completeSetup(NitroSetupPreferences.THEME_LIGHT)
        assertTrue(NitroSetupPreferences.setIconStyle(context, NitroSetupPreferences.ICON_CIRCULAR))
        assertTrue(NitroSetupPreferences.setHomeStyle(context, NitroSetupPreferences.HOME_CLASSIC))
        launch(NitroHomeActivity::class.java)
    }
}
