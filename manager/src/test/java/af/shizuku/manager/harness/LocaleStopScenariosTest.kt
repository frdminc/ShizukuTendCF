package af.shizuku.manager.harness

import af.shizuku.manager.automation.locale.LocalePluginContract
import af.shizuku.manager.receiver.ShizukuReceiverStarter
import af.shizuku.manager.utils.ShizukuStateMachine
import af.shizuku.manager.utils.ShizukuStateMachine.State
import af.shizuku.manager.utils.UserStopFlag
import android.app.Application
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

/**
 * The Tasker/Locale plugin's FIRE_SETTING receiver is exported with no permission, so with
 * "Allow automation apps" on (every upgraded install got it on) any installed app can fire its
 * STOP. A stop from it must not count as the user's deliberate stop: that flag (UserStopFlag) holds
 * the server down until the next boot or a start by hand, so an arbitrary app could keep it down
 * for good. The stop itself still happens; the next unlock, Wi-Fi return or boot revives the
 * server as after any other stop. A stop the user makes in the manager stays sticky.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LocaleStopScenariosTest {
    private lateinit var world: FakeWorld

    @Before
    fun setUp() {
        world = FakeWorld(RuntimeEnvironment.getApplication()).also { it.install() }
        // Plain saved-port mode is the path FakeAdbd models (see OnePromptScenariosTest).
        world.prefs
            .edit()
            .putBoolean("tcp_mode", false)
            .putBoolean("allow_automation_plugin", true)
            .commit()
        world.serverUp()
        ShizukuStateMachine.set(State.RUNNING)
        world.settle()
    }

    @After
    fun tearDown() = world.close()

    private fun scenario(block: Scenario.() -> Unit) = world.scenario(block)

    /** The server exits after a stop; Shizuku's binder-dead listener tells the state machine. */
    private fun serverExits() {
        world.serverDown()
        ShizukuStateMachine.setDead()
        world.settle()
    }

    @Test
    fun `locale-stop-from-any-app-does-not-hold-the-server-down`() =
        scenario {
            localeFire(LocalePluginContract.ACTION_STOP)
            check { assertEquals("the stop still happens", State.STOPPING, ShizukuStateMachine.get()) }
            serverExits()
            check { assertFalse("an unauthenticated stop is not the user's stop", UserStopFlag.isSet()) }
            userPresent()
            keyOffered()
            dialogAccepted()
            check {
                expectOffers(1)
                assertTrue("server revived on the next unlock", serverRunning)
            }
        }

    @Test
    fun `manager-stop-still-holds-the-server-down`() =
        scenario {
            ShizukuReceiverStarter.stop()
            serverExits()
            check { assertTrue("the user's own stop is sticky", UserStopFlag.isSet()) }
            userPresent()
            check {
                assertEquals("no start after the user's stop", null, awaitStartWork())
                expectOffers(0)
            }
        }

    @Test
    fun `locale-stop-is-ignored-when-automation-apps-are-not-allowed`() =
        scenario {
            world.prefs
                .edit()
                .putBoolean("allow_automation_plugin", false)
                .commit()
            localeFire(LocalePluginContract.ACTION_STOP)
            check {
                assertEquals(State.RUNNING, ShizukuStateMachine.get())
                assertFalse(UserStopFlag.isSet())
            }
        }
}
