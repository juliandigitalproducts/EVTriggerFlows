package de.juliandigitalproducts.evtriggerflows.automation

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters

/**
 * Runs a request in the background without a foreground service: used for delayed actions and when Android
 * doesn't allow EV Trigger Flows to start its foreground service (e.g. a Tasker broadcast while EV Trigger Flows is in the background).
 */
class ActionWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val request = ActionRequest.from(inputData) ?: return Result.failure()
    // A car command that runs minutes after it was asked for (e.g. unlock while nobody is at the car any more)
    // is worse than not running it: drop it and tell the user.
    val dueAt = inputData.getLong(KEY_DUE_AT, 0L)
    if (dueAt > 0 && System.currentTimeMillis() - dueAt > MAX_LATENESS_MS) {
      request.action?.let {
        Notifier.result(applicationContext, it, de.juliandigitalproducts.evtriggerflows.core.CommandResult.Failure("too late, not sent", de.juliandigitalproducts.evtriggerflows.core.FailureCode.OTHER))
      }
      return Result.failure()
    }
    // No retry: running a car command twice (unlock, trunk …) is worse than once not at all. A failure is logged and
    // reported as failed work instead of "success" (code review A19); ActionRunner already notified the user.
    return runCatching { ActionRunner.execute(applicationContext, request) }
      .onFailure { android.util.Log.w("EV Trigger Flows", "background command failed", it) }
      .fold({ Result.success() }, { Result.failure() })
  }

  companion object {
    const val KEY_DUE_AT = "evtf.req.due_at"
    const val MAX_LATENESS_MS = 2 * 60 * 1000L
  }

  override suspend fun getForegroundInfo(): ForegroundInfo {
    val notification = Notifier.runningNotification(applicationContext)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ForegroundInfo(Notifier.NOTIF_RUNNING, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
    } else {
      ForegroundInfo(Notifier.NOTIF_RUNNING, notification)
    }
  }
}
