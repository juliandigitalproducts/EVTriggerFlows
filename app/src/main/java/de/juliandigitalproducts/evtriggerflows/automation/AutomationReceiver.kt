package de.juliandigitalproducts.evtriggerflows.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.AppScope
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.IntentContract
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore

/** Broadcast entry point for Tasker & co. Without EV Trigger Flows's token a caller is EXTERNAL (see ActionPolicy). */
class AutomationReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action != IntentContract.ACTION_SET_ACTIVE && action != IntentContract.ACTION_RUN) return
    val pending = goAsync()
    // AppScope logs a failure (e.g. unreadable settings) instead of crashing; finally still ends the broadcast.
    AppScope.background.launch {
      try {
        val store = EvtfStore.get(context)
        val token = intent.getStringExtra(IntentContract.EXTRA_TOKEN)
        when (action) {
          IntentContract.ACTION_SET_ACTIVE -> {
            // Switching on and off are separate actions with separate tokens.
            val targetId = if (intent.getBooleanExtra(IntentContract.EXTRA_ACTIVE, true)) IntentContract.ACTION_ID_SET_ACTIVE else IntentContract.ACTION_ID_SET_PASSIVE
            val source = store.resolveSource(targetId, token, null)
            if (source == TriggerSource.TRUSTED) {
              val active = intent.getBooleanExtra(IntentContract.EXTRA_ACTIVE, true)
              store.updateSettings { it.copy(active = active) }
              de.juliandigitalproducts.evtriggerflows.status.StatusPoller.syncAll(context)
            } else {
              Notifier.invalidToken(context)
            }
          }
          IntentContract.ACTION_RUN -> {
            val evtfAction = EvtfAction.fromId(intent.getStringExtra(IntentContract.EXTRA_ACTION_ID)) ?: return@launch
            val source = store.resolveSource(evtfAction.id, token, null)
            if (source != TriggerSource.TRUSTED) {
              Notifier.invalidToken(context)
              return@launch
            }
            val request = ActionRequest(
              evtfAction.id,
              source,
              intent.getStringExtra(IntentContract.EXTRA_VALUE),
              intent.getStringExtra(IntentContract.EXTRA_VEHICLE_ID),
            )
            val delayMs = intent.getLongExtra(IntentContract.EXTRA_DELAY_MS, 0L)
            if (delayMs > 0) ActionLauncher.schedule(context, request, delayMs) else ActionLauncher.runNow(context, request)
          }
        }
      } finally {
        pending.finish()
      }
    }
  }
}
