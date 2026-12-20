package de.juliandigitalproducts.evtriggerflows.automation

import android.os.Build
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.CommandGate
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.DenyReason
import de.juliandigitalproducts.evtriggerflows.core.FailureCode
import de.juliandigitalproducts.evtriggerflows.ui.MainActivity

/** Feedback for commands that ran without the EV Trigger Flows UI (Routines, Tasker, widgets, watch, NFC). */
object Notifier {
  const val CHANNEL_RUNNING = "evtf_commands"
  private const val CHANNEL_RESULTS = "evtf_results"
  private const val CHANNEL_CONFIRM = "evtf_confirm"
  private const val RESULT_TIMEOUT_MS = 15_000L

  fun ensureChannels(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    manager.createNotificationChannel(
      NotificationChannel(CHANNEL_RUNNING, context.getString(R.string.notif_channel_running), NotificationManager.IMPORTANCE_LOW),
    )
    manager.createNotificationChannel(
      NotificationChannel(CHANNEL_RESULTS, context.getString(R.string.notif_channel_results), NotificationManager.IMPORTANCE_DEFAULT),
    )
    manager.createNotificationChannel(
      NotificationChannel(CHANNEL_CONFIRM, context.getString(R.string.notif_channel_confirm), NotificationManager.IMPORTANCE_HIGH),
    )
  }

  fun canNotify(context: Context): Boolean =
    (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
      NotificationManagerCompat.from(context).areNotificationsEnabled()

  /** Result of a background command. Successes vanish after a few seconds. */
  fun result(context: Context, action: EvtfAction, result: CommandResult) {
    val label = context.getString(ActionInfo.labelRes(action))
    val (title, text) = when (result) {
      is CommandResult.Success -> context.getString(R.string.result_ok, label) to null
      is CommandResult.NotImplemented -> context.getString(R.string.result_failed, label) to context.getString(R.string.in_development)
      is CommandResult.Failure -> context.getString(R.string.result_failed, label) to failureText(context, result)
    }
    val builder = base(context, CHANNEL_RESULTS, title, text).setContentIntent(openApp(context))
    if (result is CommandResult.Success) builder.setTimeoutAfter(RESULT_TIMEOUT_MS)
    post(context, NOTIF_RESULT_BASE + action.ordinal, builder)
  }

  fun denied(context: Context, action: EvtfAction, reason: DenyReason) {
    val label = context.getString(ActionInfo.labelRes(action))
    val text = context.getString(
      when (reason) {
        DenyReason.INACTIVE -> R.string.deny_inactive
        DenyReason.BLE_DISABLED -> R.string.deny_ble_disabled
        DenyReason.PHONE_LOCKED -> R.string.deny_locked
        DenyReason.NOT_ALLOWED_EXTERNAL -> R.string.deny_external
      },
    )
    post(context, NOTIF_RESULT_BASE + action.ordinal, base(context, CHANNEL_RESULTS, context.getString(R.string.result_blocked, label), text).setContentIntent(openApp(context)))
  }

  /**
   * Asks the user to confirm a critical command; tapping opens [ConfirmActionActivity]. Returns false when the
   * question cannot be shown (notifications not allowed), so the caller can report that instead of waiting forever.
   */
  fun askConfirmation(context: Context, request: ActionRequest): Boolean {
    if (!canNotify(context)) return false
    val action = request.action ?: return false
    val label = context.getString(ActionInfo.labelRes(action))
    val intent = request.putInto(Intent(context, ConfirmActionActivity::class.java))
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    val pending = PendingIntent.getActivity(
      context, NOTIF_CONFIRM_BASE + action.ordinal, intent,
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val builder = base(context, CHANNEL_CONFIRM, context.getString(R.string.confirm_title, label), context.getString(R.string.confirm_text))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setContentIntent(pending)
      .addAction(0, context.getString(R.string.confirm_action), pending)
      .setTimeoutAfter(CONFIRM_TIMEOUT_MS)
    post(context, NOTIF_CONFIRM_BASE + action.ordinal, builder)
    return true
  }

  /** Intent for the confirmation screen, opened directly while an EV Trigger Flows screen is visible. */
  fun confirmIntent(context: Context, request: ActionRequest): Intent =
    request.putInto(Intent(context, ConfirmActionActivity::class.java)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun cancelConfirmation(context: Context, action: EvtfAction) {
    NotificationManagerCompat.from(context).cancel(NOTIF_CONFIRM_BASE + action.ordinal)
  }

  /** Android doesn't let a background app open other apps; offer a tap instead. */
  fun openPrompt(context: Context, action: EvtfAction, target: Intent) {
    val label = context.getString(ActionInfo.labelRes(action))
    val pending = PendingIntent.getActivity(
      context, NOTIF_OPEN_BASE + action.ordinal, target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val builder = base(context, CHANNEL_CONFIRM, label, context.getString(R.string.open_prompt_text))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setContentIntent(pending)
    post(context, NOTIF_OPEN_BASE + action.ordinal, builder)
  }

  /** Tap-to-open notification for a screen another device asked to show (e.g. the watch-pairing assistant). */
  fun openScreen(context: Context, title: String, target: Intent) {
    val pending = PendingIntent.getActivity(
      context, NOTIF_OPEN_SCREEN, target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val builder = base(context, CHANNEL_CONFIRM, title, context.getString(R.string.open_prompt_text))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pending)
    post(context, NOTIF_OPEN_SCREEN, builder)
  }

  @Volatile private var lastInvalidTokenAt = 0L

  /** At most one notice per minute: any app can send broadcasts with a wrong token. */
  fun invalidToken(context: Context) {
    val now = System.currentTimeMillis()
    if (now - lastInvalidTokenAt < 60_000L) return
    lastInvalidTokenAt = now
    android.util.Log.w("AutomationReceiver", "EV Trigger Flows automation: invalid or missing token")
    val title = context.getString(R.string.automation_token_invalid_title)
    val text = context.getString(R.string.automation_token_invalid_desc)
    val builder = base(context, CHANNEL_RESULTS, title, text).setContentIntent(openApp(context))
    post(context, NOTIF_INVALID_TOKEN, builder)
  }

  /** Something EV Trigger Flows needs before automations can run (e.g. Bluetooth permission). */
  fun needsSetup(context: Context, text: String) {
    post(context, NOTIF_SETUP, base(context, CHANNEL_RESULTS, context.getString(R.string.app_name), text).setContentIntent(openApp(context)))
  }

  fun runningNotification(context: Context) =
    NotificationCompat.Builder(context, CHANNEL_RUNNING)
      .setSmallIcon(R.drawable.ic_stat_evtf)
      .setContentTitle(context.getString(R.string.app_name))
      .setContentText(context.getString(R.string.cmd_running))
      .setOngoing(true)
      .build()

  fun failureText(context: Context, failure: CommandResult.Failure): String = when (failure.reason) {
    // A missing car is not an "unexpected error": say what is wrong and where to fix it.
    CommandGate.REASON_VEHICLE_NOT_FOUND -> context.getString(R.string.fail_vehicle_not_found)
    CommandGate.REASON_NO_VEHICLE -> context.getString(R.string.fail_no_vehicle)
    else -> genericFailureText(context, failure)
  }

  private fun genericFailureText(context: Context, failure: CommandResult.Failure): String =
    context.getString(
      when (failure.code) {
        FailureCode.NOT_REACHABLE -> R.string.fail_not_reachable
        FailureCode.BLUETOOTH_OFF -> R.string.fail_bluetooth_off
        FailureCode.PERMISSION -> R.string.fail_permission
        FailureCode.KEY_NOT_PAIRED -> R.string.fail_key_not_paired
        FailureCode.VEHICLE_REJECTED -> R.string.fail_rejected
        FailureCode.NO_RESPONSE -> R.string.fail_no_response
        FailureCode.UNSUPPORTED_DEVICE -> R.string.fail_unsupported
        FailureCode.INVALID_VALUE -> R.string.fail_invalid_value
        FailureCode.OPEN_ON_PHONE -> R.string.fail_open_on_phone
        FailureCode.OTHER -> R.string.fail_other
      },
    ) + if (failure.code == FailureCode.VEHICLE_REJECTED || failure.code == FailureCode.OTHER) " (${failure.reason})" else ""

  private fun base(context: Context, channel: String, title: String, text: String?): NotificationCompat.Builder {
    ensureChannels(context)
    return NotificationCompat.Builder(context, channel)
      .setSmallIcon(R.drawable.ic_stat_evtf)
      .setContentTitle(title)
      .apply { if (text != null) setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text)) }
      .setAutoCancel(true)
  }

  private fun openApp(context: Context): PendingIntent =
    PendingIntent.getActivity(
      context, NOTIF_SETUP, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

  @android.annotation.SuppressLint("MissingPermission") // checked in canNotify()
  private fun post(context: Context, id: Int, builder: NotificationCompat.Builder) {
    if (!canNotify(context)) return
    try {
      NotificationManagerCompat.from(context).notify(id, builder.build())
    } catch (e: SecurityException) {
      // Permission revoked between the check and the call.
    }
  }

  const val NOTIF_RUNNING = 42
  private const val NOTIF_SETUP = 43
  private const val NOTIF_OPEN_SCREEN = 44
  private const val NOTIF_INVALID_TOKEN = 1_999
  private const val NOTIF_RESULT_BASE = 1_000
  private const val NOTIF_CONFIRM_BASE = 2_000
  private const val NOTIF_OPEN_BASE = 3_000
  private const val CONFIRM_TIMEOUT_MS = 5 * 60 * 1000L
}
