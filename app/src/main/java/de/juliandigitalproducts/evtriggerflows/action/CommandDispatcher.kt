package de.juliandigitalproducts.evtriggerflows.action

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.glance.appwidget.updateAll
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.automation.ActionRequest
import de.juliandigitalproducts.evtriggerflows.automation.BackgroundLaunch
import de.juliandigitalproducts.evtriggerflows.automation.Notifier
import de.juliandigitalproducts.evtriggerflows.core.ActionPolicy
import de.juliandigitalproducts.evtriggerflows.core.Availability
import de.juliandigitalproducts.evtriggerflows.core.CommandGate
import de.juliandigitalproducts.evtriggerflows.core.CommandPlan
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.after
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.DenyReason
import de.juliandigitalproducts.evtriggerflows.core.FailureCode
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController

/**
 * Single entry point for running an action. Enforces [ActionPolicy] for every source, then runs the
 * action and reports the result (toast in the app, notification for automations).
 */
object CommandDispatcher {
  /** Actions that physically open the car; drawn in red and gated by confirmation. */
  val criticalActions: Set<EvtfAction> get() = ActionPolicy.critical

  suspend fun run(
    context: Context,
    action: EvtfAction,
    vehicle: Vehicle?,
    settings: EvtfSettings,
    value: String? = null,
    source: TriggerSource = TriggerSource.IN_APP,
    requestedVehicleId: String? = null,
  ): CommandResult {
    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    val phoneLocked = keyguard?.isDeviceLocked == true
    val inForeground = context is Activity

    return when (val plan = CommandGate.plan(action, vehicle, settings, value, source, phoneLocked, requestedVehicleId)) {
      is CommandPlan.Denied -> {
        feedbackDenied(context, action, plan.reason, source, inForeground)
        CommandResult.Failure(plan.reason.name, FailureCode.OTHER)
      }
      CommandPlan.NeedsConfirmation -> askConfirmation(context, ActionRequest(action.id, source, value, vehicle?.id), inForeground)
      CommandPlan.OpenApp -> {
        // Opening another app from the background needs "Display over other apps" (Android's BAL rules).
        val canOpen = inForeground || source == TriggerSource.IN_APP || BackgroundLaunch.allowed(context)
        // In the app the screen shows a missing address as a snackbar with a way to fix it.
        ActionExecutor.run(context, action, vehicle, settings, value, foreground = canOpen, reportMissingAddress = source != TriggerSource.IN_APP)
      }
      is CommandPlan.Demo -> runDemo(context, action, plan.value, source, inForeground)
      CommandPlan.NoVehicle -> noVehicle(context, action, CommandGate.REASON_NO_VEHICLE, R.string.no_vehicle, source, inForeground)
      CommandPlan.VehicleNotFound ->
        noVehicle(context, action, CommandGate.REASON_VEHICLE_NOT_FOUND, R.string.fail_vehicle_not_found, source, inForeground)
      CommandPlan.InvalidValue -> CommandResult.Failure("invalid value", FailureCode.INVALID_VALUE)
        .also { feedback(context, action, it, source, inForeground) }
      is CommandPlan.Send -> send(context, action, requireNotNull(vehicle), plan, value, source, inForeground)
    }
  }

  private fun noVehicle(context: Context, action: EvtfAction, reason: String, toastRes: Int, source: TriggerSource, inForeground: Boolean): CommandResult {
    val result = CommandResult.Failure(reason, FailureCode.OTHER)
    when {
      source == TriggerSource.IN_APP && reason == CommandGate.REASON_NO_VEHICLE -> Unit // the screen explains it (snackbar)
      inForeground -> toast(context, toastRes)
      else -> Notifier.result(context, action, result)
    }
    return result
  }

  /** Shows the confirmation right away when an EV Trigger Flows screen is visible, else posts a notification. */
  private fun askConfirmation(context: Context, request: ActionRequest, inForeground: Boolean): CommandResult {
    if (inForeground) {
      runCatching { context.startActivity(Notifier.confirmIntent(context, request)) }
        .onFailure { Notifier.askConfirmation(context, request); toast(context, R.string.confirm_pending) }
      return CommandResult.Failure("awaiting confirmation", FailureCode.OTHER)
    }
    if (!Notifier.askConfirmation(context, request)) {
      // Without notifications the question could never be answered: report it instead of waiting silently.
      return CommandResult.Failure("confirmation needs the notification permission", FailureCode.OTHER)
    }
    return CommandResult.Failure("awaiting confirmation", FailureCode.OTHER)
  }

  private suspend fun send(
    context: Context,
    action: EvtfAction,
    vehicle: Vehicle,
    plan: CommandPlan.Send,
    value: String?,
    source: TriggerSource,
    inForeground: Boolean,
  ): CommandResult {
    if (action == EvtfAction.REMOTE_DRIVE) {
      val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
      if (keyguard?.isDeviceSecure != true) {
        val result = CommandResult.Failure(context.getString(R.string.biometric_or_screen_lock_required), FailureCode.OTHER)
        feedback(context, action, result, source, inForeground)
        return result
      }
      if (source != TriggerSource.CONFIRMED) {
        val fragmentActivity = (context as? androidx.fragment.app.FragmentActivity)
          ?: ((context as? android.content.ContextWrapper)?.baseContext as? androidx.fragment.app.FragmentActivity)
        if (fragmentActivity == null) {
          if (!Notifier.askConfirmation(context, ActionRequest(action.id, source, value, vehicle.id))) {
            return CommandResult.Failure("confirmation needs the notification permission", FailureCode.OTHER)
          }
          return CommandResult.Failure("awaiting confirmation", FailureCode.OTHER)
        }
        val label = context.getString(ActionInfo.labelRes(action))
        if (!de.juliandigitalproducts.evtriggerflows.ui.BiometricGate.authenticateSuspend(fragmentActivity, label)) {
          val result = CommandResult.Failure("biometric authentication failed", FailureCode.OTHER)
          feedback(context, action, result, source, inForeground)
          return result
        }
      }
    }

    val result = withContext(Dispatchers.IO) { TeslaController.sendCommand(context, plan.vin, action, plan.value, plan.minRssi) }
    if (result is CommandResult.Success) {
      // Show the new state (seat level, lock, volume …) right away; the next status read confirms it.
      val store = de.juliandigitalproducts.evtriggerflows.data.EvtfStore.get(context)
      store.updateSnapshot(vehicle.id) { it?.after(action, plan.value) }
      runBestEffort("refresh status widget") { de.juliandigitalproducts.evtriggerflows.widget.StatusWidget().updateAll(context) }
    }
    feedback(context, action, result, source, inForeground)
    return result
  }

  /** Demo mode: nothing is sent; after a short "connection" the made-up car takes the new state. */
  private suspend fun runDemo(context: Context, action: EvtfAction, number: Int?, source: TriggerSource, inForeground: Boolean): CommandResult {
    kotlinx.coroutines.delay(600)
    val store = de.juliandigitalproducts.evtriggerflows.data.EvtfStore.get(context)
    // One transaction: a status read of the demo car at the same moment must not undo this change.
    val next = requireNotNull(
      store.updateSnapshot(de.juliandigitalproducts.evtriggerflows.core.DemoCar.VEHICLE_ID) { stored ->
        de.juliandigitalproducts.evtriggerflows.core.DemoCar.next(stored, action, number, System.currentTimeMillis())
      },
    )
    runBestEffort("refresh status widget") { de.juliandigitalproducts.evtriggerflows.widget.StatusWidget().updateAll(context) }
    // The watch shows the demo car too, also right after a tap on the watch.
    runBestEffort("send watch status") { de.juliandigitalproducts.evtriggerflows.wear.WearPush.pushStatus(context, next, de.juliandigitalproducts.evtriggerflows.core.DemoCar.vehicle.name) }
    val result = CommandResult.Success
    feedback(context, action, result, source, inForeground)
    return result
  }

  private fun feedback(context: Context, action: EvtfAction, result: CommandResult, source: TriggerSource, inForeground: Boolean) {
    // Reasons the app screen explains itself with a snackbar and an action (Bluetooth off, out of range …).
    if (source == TriggerSource.IN_APP && result is CommandResult.Failure && Availability.fromFailure(result) != null) return
    if (source == TriggerSource.IN_APP || source == TriggerSource.CONFIRMED && inForeground) {
      val text = when (result) {
        is CommandResult.Success -> context.getString(R.string.cmd_ok)
        is CommandResult.NotImplemented -> context.getString(R.string.in_development)
        is CommandResult.Failure -> context.getString(R.string.cmd_failed) + ": " + Notifier.failureText(context, result)
      }
      toast(context, text)
    } else {
      Notifier.result(context, action, result)
    }
  }

  private fun feedbackDenied(context: Context, action: EvtfAction, reason: DenyReason, source: TriggerSource, inForeground: Boolean) {
    if (source == TriggerSource.IN_APP && reason == DenyReason.BLE_DISABLED) return // the screen explains it (snackbar)
    if (source == TriggerSource.IN_APP || inForeground) {
      toast(
        context,
        when (reason) {
          DenyReason.INACTIVE -> R.string.deny_inactive
          DenyReason.BLE_DISABLED -> R.string.deny_ble_disabled
          DenyReason.PHONE_LOCKED -> R.string.deny_locked
          DenyReason.NOT_ALLOWED_EXTERNAL -> R.string.deny_external
        },
      )
    } else {
      Notifier.denied(context, action, reason)
    }
  }

  private fun toast(context: Context, res: Int) = toast(context, context.getString(res))

  /** Toasts must be shown from the main thread; services and workers call this from elsewhere. */
  private fun toast(context: Context, text: String) {
    val show = { Toast.makeText(context.applicationContext, text, Toast.LENGTH_LONG).show() }
    if (Looper.myLooper() == Looper.getMainLooper()) show() else Handler(Looper.getMainLooper()).post { show() }
  }
}
