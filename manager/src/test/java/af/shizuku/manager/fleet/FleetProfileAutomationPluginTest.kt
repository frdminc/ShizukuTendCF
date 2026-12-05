package af.shizuku.manager.fleet

import af.shizuku.manager.ShizukuSettings
import android.app.Application
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The fleet turns the Tasker/Locale plugin (an unauthenticated start/stop receiver) off centrally. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FleetProfileAutomationPluginTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        val prefs = context.getSharedPreferences("profile-automation-plugin", Context.MODE_PRIVATE)
        prefs
            .edit()
            .clear()
            .putBoolean("allow_automation_plugin", true)
            .commit()
        ShizukuSettings.setPreferencesForTesting(prefs)
    }

    @After
    fun cleanup() {
        ShizukuSettings.setPreferencesForTesting(null)
    }

    @Test
    fun profileTurnsTheAutomationPluginOff() {
        assertTrue(ShizukuSettings.isAutomationPluginAllowed())
        val result = FleetProfileApplier.applyJson(context, """{"allow_automation_plugin":false}""")
        assertTrue(result.message, result.success)
        assertEquals(1, result.appliedCount)
        assertEquals(0, result.skippedCount)
        assertFalse(ShizukuSettings.isAutomationPluginAllowed())
    }

    @Test
    fun aNonBooleanValueIsSkippedAndChangesNothing() {
        val result = FleetProfileApplier.applyJson(context, """{"allow_automation_plugin":"maybe"}""")
        assertEquals(1, result.skippedCount)
        assertTrue(ShizukuSettings.isAutomationPluginAllowed())
    }

    @Test
    fun clearExistingResetsItToTheSafeDefault() {
        val result = FleetProfileApplier.applyJson(context, """{"_meta":{"clear_existing":true},"watchdog":true}""")
        assertTrue(result.message, result.success)
        assertFalse(ShizukuSettings.isAutomationPluginAllowed())
    }
}
