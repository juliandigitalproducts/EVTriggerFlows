package de.juliandigitalproducts.evtriggerflows.wear

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import de.juliandigitalproducts.evtriggerflows.core.WearContract

/** Runs the watch's connection test or key pairing for the phone outside the message listener (code review A14). */
class WatchRunWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val phone = inputData.getString(KEY_PHONE) ?: return Result.failure()
    when (inputData.getString(KEY_COMMAND)) {
      WearContract.WATCH_CMD_PROBE -> WatchCommandListener.probe(applicationContext, phone)
      WearContract.WATCH_CMD_PAIR -> WatchCommandListener.pair(applicationContext, phone)
      else -> return Result.failure()
    }
    return Result.success()
  }

  override suspend fun getForegroundInfo(): ForegroundInfo {
    val channelId = "evtf_watch_channel"
    val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
      if (nm.getNotificationChannel(channelId) == null) {
        val channel = NotificationChannel(channelId, applicationContext.getString(R.string.wear_notif_channel_name), NotificationManager.IMPORTANCE_LOW)
        nm.createNotificationChannel(channel)
      }
    }
    val notification = NotificationCompat.Builder(applicationContext, channelId)
      .setSmallIcon(R.drawable.ic_stat_evtf)
      .setContentTitle(applicationContext.getString(R.string.wear_notif_running_title))
      .setContentText(applicationContext.getString(R.string.wear_notif_running_text))
      .setOngoing(true)
      .build()
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
    } else {
      ForegroundInfo(NOTIFICATION_ID, notification)
    }
  }

  companion object {
    private const val NOTIFICATION_ID = 1042
    private const val KEY_PHONE = "phone"
    private const val KEY_COMMAND = "command"

    fun start(context: Context, phone: String, command: String) {
      val request = OneTimeWorkRequestBuilder<WatchRunWorker>()
        .setInputData(workDataOf(KEY_PHONE to phone, KEY_COMMAND to command))
        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .build()
      // One run at a time: a second tap while pairing does not start a parallel Bluetooth session.
      WorkManager.getInstance(context).enqueueUniqueWork("watch-run", ExistingWorkPolicy.KEEP, request)
    }
  }
}
