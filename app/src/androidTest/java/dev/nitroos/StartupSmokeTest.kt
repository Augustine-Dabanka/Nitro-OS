package dev.nitroos

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real Android-process launch checks. These catch startup exceptions that local
 * JVM unit tests and APK compilation cannot detect.
 */
@RunWith(AndroidJUnit4::class)
class StartupSmokeTest {
    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearSetupState() {
        targetContext.getSharedPreferences(NitroSetupPreferences.PREFS_NAME, 0)
            .edit().clear().commit()
    }

    @After
    fun clearSetupStateAfterTest() {
        targetContext.getSharedPreferences(NitroSetupPreferences.PREFS_NAME, 0)
            .edit().clear().commit()
    }

    @Test
    fun launcherIconEntryRoutesFreshInstallIntoOnboarding() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val monitor = instrumentation.addMonitor(
            NitroOnboardingActivity::class.java.name,
            null,
            false
        )
        try {
            instrumentation.startActivitySync(
                Intent(targetContext, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            val onboarding = instrumentation.waitForMonitorWithTimeout(monitor, 5_000)
            assertNotNull(
                "MainActivity should open onboarding on a fresh install, not crash",
                onboarding
            )
            assertTrue("Onboarding should remain available for interaction", !onboarding!!.isFinishing)
            onboarding.finish()
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    @Test
    fun onboardingScreenCanRender() {
        val scenario = ActivityScenario.launch(NitroOnboardingActivity::class.java)
        try {
            scenario.onActivity { activity ->
                assertNotNull("Onboarding window should have a content view", activity.findViewById(android.R.id.content))
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun mainEnvironmentCanRenderAfterSetupIsComplete() {
        val saved = NitroSetupPreferences.complete(
            targetContext,
            NitroSetupPreferences.THEME_SYSTEM,
            NitroSetupPreferences.LAYOUT_BALANCED,
            NitroSetupPreferences.ICON_ADAPTIVE,
            NitroSetupPreferences.CLOCK_DIGITAL
        )
        assertTrue("Test setup preferences should be persisted", saved)

        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                assertNotNull("Main environment should have a content view", activity.findViewById(android.R.id.content))
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun homeLauncherCanRenderAfterSetupIsComplete() {
        val saved = NitroSetupPreferences.complete(
            targetContext,
            NitroSetupPreferences.THEME_SYSTEM,
            NitroSetupPreferences.LAYOUT_BALANCED,
            NitroSetupPreferences.ICON_ADAPTIVE,
            NitroSetupPreferences.CLOCK_DIGITAL
        )
        assertTrue("Test setup preferences should be persisted", saved)

        val scenario = ActivityScenario.launch(NitroHomeActivity::class.java)
        try {
            scenario.onActivity { activity ->
                assertNotNull("NITRO Home should have a content view", activity.findViewById(android.R.id.content))
            }
        } finally {
            scenario.close()
        }
    }
}
