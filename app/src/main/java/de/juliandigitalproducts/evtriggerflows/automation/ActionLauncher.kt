package de.juliandigitalproducts.evtriggerflows.automation

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.AppScope
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController
import java.util.concurrent.TimeUnit

/** Picks the right way to run a request, depending on whether EV Trigger Flows is in the foreground. */
object ActionLauncher {
  const val MAX_DELAY_MS = 6 * 60 * 60 * 1000L

  /** At most this many delayed requests wait at a time (code review E3: the delay was capped, the count was not). */
  const val MAX_PENDING_SCHEDULED = 20

  /** Tag of delayed requests only. */
  private const val SCHEDULED_TAG = "evtf-scheduled"

  /**
   * Runs [request] now. BLE actions go to the foreground service (allowed while an EV Trigger Flows activity is visible
   * or for exempt callers); when Android refuses that, an expedited worker runs the command instead.
   * Without the Bluetooth permission only the demo mode runs (it sends nothing, so it needs no permission).
   */
  fun runNow(context: Context, request: ActionRequest) {
    val action = request.action ?: return
    if (action.category == EvtfCategory.FUNCTION_A) {
      if (!TeslaController.hasBlePermission(context)) {
        val app = context.applicationContext
        AppScope.background.launch {
          // The connected-device service needs the permission; the demo runs right here instead.
          if (EvtfStore.get(app).settings.first().demoMode) ActionRunner.execute(app, request)
          else Notifier.needsSetup(app, app.getString(R.string.setup_ble_permission))
        }
        return
      }
      try {
        ContextCompat.startForegroundService(context, request.putInto(Intent(context, CommandService::class.java)))
        return
      } catch (e: IllegalStateException) {
        // ForegroundServiceStartNotAllowedException (background start, Android 12+): fall back to a worker.
      } catch (e: SecurityException) {
        Notifier.needsSetup(context, context.getString(R.string.setup_ble_permission))
        return
      }
    }
    enqueue(context, request, delayMs = 0)
  }

  /** Runs [request] after [delayMs] (approximately: Android may batch background work). */
  fun schedule(context: Context, request: ActionRequest, delayMs: Long) {
    val app = context.applicationContext
    val delay = delayMs.coerceIn(0, MAX_DELAY_MS)
    AppScope.background.launch {
      val wm = WorkManager.getInstance(app)
      // The same request (action, value, vehicle, trust) again replaces the waiting one instead of piling up.
      val name = SCHEDULED_TAG + ":" + listOf(request.actionId, request.value.orEmpty(), request.vehicleId.orEmpty(), request.source.name)
        .joinToString("\u0000").hashCode().toUInt().toString(16)
      val waiting = runCatching { wm.getWorkInfosByTag(SCHEDULED_TAG).get() }.getOrDefault(emptyList())
        .filter { !it.state.isFinished }
      val replaces = waiting.any { name in it.tags }
      if (!replaces && waiting.size >= MAX_PENDING_SCHEDULED) {
        Notifier.needsSetup(app, app.getString(R.string.scheduled_too_many, MAX_PENDING_SCHEDULED))
        return@launch
      }
      wm.enqueueUniqueWork(name, androidx.work.ExistingWorkPolicy.REPLACE, buildRequest(request, delay, extraTags = listOf(SCHEDULED_TAG, name)))
    }
  }

  /** Runs [request] as expedited background work (fallback when the foreground service cannot start). */
  fun runInBackground(context: Context, request: ActionRequest) = enqueue(context, request, delayMs = 0)

  /** Work tag of every request, so pending ones can be cancelled when the tokens are rotated. */
  const val WORK_TAG = "evtf-action"

  private fun enqueue(context: Context, request: ActionRequest, delayMs: Long) {
    // Every request is its own work item (a unique name per call made enqueueUniqueWork pointless, code review A33).
    WorkManager.getInstance(context).enqueue(buildRequest(request, delayMs))
  }

  private fun buildRequest(request: ActionRequest, delayMs: Long, extraTags: List<String> = emptyList()): androidx.work.OneTimeWorkRequest {
    val data = androidx.work.Data.Builder().putAll(request.toData()).apply {
      // Immediate requests remember when they were asked for; one that only gets to run much later (no expedited
      // quota left) is dropped. Scheduled ones are approximate by design and keep running late.
      if (delayMs == 0L) putLong(ActionWorker.KEY_DUE_AT, System.currentTimeMillis())
    }.build()
    val builder = OneTimeWorkRequestBuilder<ActionWorker>().setInputData(data).addTag(WORK_TAG)
    extraTags.forEach { builder.addTag(it) }
    if (delayMs > 0) {
      builder.setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
    } else {
      builder.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
    }
    return builder.build()
  }
}
