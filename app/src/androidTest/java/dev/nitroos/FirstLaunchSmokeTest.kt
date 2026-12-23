package dev.nitroos

import android.content.Intent
import android.test.InstrumentationTestCase

/**
 * Verifies the exact fresh-install route that previously crashed:
 * launcher icon -> MainActivity -> NitroOnboardingActivity.
 */
class FirstLaunchSmokeTest : InstrumentationTestCase() {

    fun testFreshInstallOpensOnboardingFromLauncherEntryPoint() {
        val instrumentation = getInstrumentation()
        val context = instrumentation.targetContext

        context.getSharedPreferences(
            NitroSetupPreferences.PREFS_NAME,
            android.content.Context.MODE_PRIVATE
        ).edit().clear().commit()

        val onboardingMonitor = instrumentation.addMonitor(
            NitroOnboardingActivity::class.java.name,
            null,
            false
        )

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val launcherActivity = instrumentation.startActivitySync(launchIntent)
        val onboardingActivity = instrumentation.waitForMonitorWithTimeout(
            onboardingMonitor,
            5000
        )

        assertNotNull(
            "A fresh install must route from MainActivity to the onboarding screen",
            onboardingActivity
        )

        onboardingActivity.finish()
        launcherActivity.finish()
        instrumentation.removeMonitor(onboardingMonitor)
    }
}
