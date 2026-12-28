package dev.nitroos

import android.app.Activity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * JVM-side smoke test for the two TV editions (tvlauncher and tvos). [BuildConfig].EDITION
 * is checked with an assumption so the shared test source simply skips on the mobile
 * variant, which has its own [StartupRenderTest] in src/testMobile.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "land-television")
class TvStartupRenderTest {
    @Test
    fun tvEditionRendersItsHomeShell() {
        assumeTrue("TV smoke test only runs on TV editions", BuildConfig.EDITION != "mobile")
        val activity: Activity = Robolectric.buildActivity(NitroTvActivity::class.java).setup().get()
        assertNotNull("TV shell should have a content view", activity.findViewById(android.R.id.content))
        assertFalse("TV shell must stay open on startup", activity.isFinishing)
    }
}
