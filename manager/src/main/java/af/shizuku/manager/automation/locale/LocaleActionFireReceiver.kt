package af.shizuku.manager.automation.locale

import af.shizuku.manager.automation.locale.LocalePluginContract.ACTION_START
import af.shizuku.manager.automation.locale.LocalePluginContract.ACTION_STOP
import af.shizuku.manager.automation.locale.LocalePluginContract.BUNDLE_KEY_ACTION
import af.shizuku.manager.automation.locale.LocalePluginContract.EXTRA_BUNDLE
import af.shizuku.manager.receiver.ShizukuReceiverStarter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import timber.log.Timber

/**
 * com.twofortyfouram.locale.intent.action.FIRE_SETTING handler: invoked by Tasker/Locale-
 * compatible apps when a plugin instance configured via LocaleActionEditActivity actually fires.
 */
class LocaleActionFireReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val bundle = intent.getBundleExtra(EXTRA_BUNDLE) ?: return
        // Any app can send this broadcast; only honour it when the user allowed automation apps.
        if (!af.shizuku.manager.ShizukuSettings
                .isAutomationPluginAllowed()
        ) {
            Timber.tag("LocaleActionFireReceiver").w("Ignored: automation apps are not allowed in settings")
            return
        }

        when (bundle.getString(BUNDLE_KEY_ACTION)) {
            ACTION_START -> ShizukuReceiverStarter.start(context)
            // Not the user's sticky stop: any app can send this, so it must not hold the server
            // down until the next boot (see ShizukuReceiverStarter.stop).
            ACTION_STOP -> ShizukuReceiverStarter.stop(userStop = false)
            else -> Timber.tag("LocaleActionFireReceiver").w("Fired with unknown/missing action")
        }
    }
}
