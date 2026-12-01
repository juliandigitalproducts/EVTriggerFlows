package de.juliandigitalproducts.evtriggerflows.action

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.automation.Notifier
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.DeepLinks
import de.juliandigitalproducts.evtriggerflows.core.FailureCode
import de.juliandigitalproducts.evtriggerflows.core.Vehicle

/** Runs Basic ("Function B") actions: opens the Tesla app, navigation or the share sheet. */
object ActionExecutor {
  /** [CommandResult.Failure.reason] when navigation has no home / work address. */
  const val REASON_ADDRESS_MISSING = "address missing"

  /**
   * @param foreground true when called from a visible activity. Android blocks background apps from
   *   opening other apps, so in the background the action is offered as a tappable notification instead.
   * @param reportMissingAddress false when the caller explains a missing address itself (the app's snackbar).
   */
  fun run(
    context: Context,
    action: EvtfAction,
    vehicle: Vehicle?,
    settings: EvtfSettings,
    value: String? = null,
    foreground: Boolean = true,
    reportMissingAddress: Boolean = true,
  ): CommandResult {
    if (action.category == EvtfCategory.FUNCTION_A) return CommandResult.NotImplemented
    val intent = buildIntent(context, action, vehicle, settings, value)
    if (intent == null) {
      val result = CommandResult.Failure(REASON_ADDRESS_MISSING, FailureCode.INVALID_VALUE)
      when {
        !reportMissingAddress -> Unit
        foreground -> toast(context, R.string.address_missing)
        else -> Notifier.result(context, action, result)
      }
      return result
    }
    if (!foreground) {
      Notifier.openPrompt(context, action, intent)
      return CommandResult.Failure("tap the notification to open", FailureCode.OPEN_ON_PHONE)
    }
    return try {
      context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      CommandResult.Success
    } catch (e: Exception) {
      toast(context, R.string.error_no_app)
      CommandResult.Failure(e.message ?: "error")
    }
  }

  /** Toasts only work on the main thread; background callers (watch, workers) reach this from elsewhere. */
  private fun toast(context: Context, res: Int) {
    val app = context.applicationContext
    val show = { Toast.makeText(app, res, Toast.LENGTH_SHORT).show() }
    if (Looper.myLooper() == Looper.getMainLooper()) show() else Handler(Looper.getMainLooper()).post { show() }
  }

  private fun buildIntent(
    context: Context,
    action: EvtfAction,
    vehicle: Vehicle?,
    settings: EvtfSettings,
    value: String?,
  ): Intent? {
    val navApp = settings.navigationApp
    val home = settings.homeAddress.ifBlank { vehicle?.navHome.orEmpty() }
    val work = settings.workAddress.ifBlank { vehicle?.navWork.orEmpty() }
    return when (action) {
      EvtfAction.OPEN_TESLA_APP -> DeepLinks.launchTeslaApp(context)
      EvtfAction.OPEN_CHARGING -> DeepLinks.teslaSection(context, "charging", "charge", "car/charging")
      EvtfAction.OPEN_CLIMATE -> DeepLinks.teslaSection(context, "climate", "hvac", "car/climate")
      EvtfAction.OPEN_CONTROLS -> DeepLinks.teslaSection(context, "controls", "control", "car/controls")
      EvtfAction.OPEN_LOCATION -> DeepLinks.teslaSection(context, "location", "map", "car/location")
      EvtfAction.NAVIGATE_HOME -> home.takeIf { it.isNotBlank() }?.let { DeepLinks.navigate(context, navApp, it) }
      EvtfAction.NAVIGATE_WORK -> work.takeIf { it.isNotBlank() }?.let { DeepLinks.navigate(context, navApp, it) }
      EvtfAction.NAVIGATE_ADDRESS -> value?.takeIf { it.isNotBlank() }?.let { DeepLinks.navigate(context, navApp, it) }
      EvtfAction.SHARE_LOCATION -> value?.takeIf { it.isNotBlank() }?.let { DeepLinks.shareDestination(it) }
      else -> null
    }
  }
}
