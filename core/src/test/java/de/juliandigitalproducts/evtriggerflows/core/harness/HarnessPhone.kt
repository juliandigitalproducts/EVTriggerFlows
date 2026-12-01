package de.juliandigitalproducts.evtriggerflows.core.harness

import de.juliandigitalproducts.evtriggerflows.core.ActionPolicy
import de.juliandigitalproducts.evtriggerflows.core.ActionTokens
import de.juliandigitalproducts.evtriggerflows.core.CommandGate
import de.juliandigitalproducts.evtriggerflows.core.CommandPlan
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.DemoCar
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.FailureCode
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.core.VehicleSelection
import de.juliandigitalproducts.evtriggerflows.core.VehicleSnapshot
import de.juliandigitalproducts.evtriggerflows.core.after

/** A request waiting for the user's confirmation (the app's confirmation notification / screen). */
data class PendingConfirmation(val action: EvtfAction, val source: TriggerSource, val value: String?, val vehicleId: String?)

/** What one request did. [plan] is null when the request was ignored (unknown action id). */
data class Outcome(val plan: CommandPlan?, val result: CommandResult?, val source: TriggerSource?, val vehicle: Vehicle?)

/**
 * The phone app's automation path on the JVM, with the Android parts faked: requests from the app, shortcuts and
 * Tasker (token in the extras), NFC tags (token in the URI), other apps, the watch and proximity unlock go through the
 * production code — [ActionTokens.resolveSource], [VehicleSelection.pick], [CommandGate.plan], the BLE command encoder,
 * [after] and [DemoCar.next] — exactly as RunActionActivity, ActionRunner and CommandDispatcher chain them.
 * Faked: the car link ([link]), the clock ([clock]), the notification permission and the stored state.
 */
class HarnessPhone(
  var vehicles: List<Vehicle>,
  var selectedId: String? = vehicles.firstOrNull()?.id,
  var settings: EvtfSettings = EvtfSettings(experimentalBle = true, onboarded = true),
  var phoneLocked: Boolean = false,
  var notificationsAllowed: Boolean = true,
  val link: FakeVehicleLink = FakeVehicleLink(),
  val clock: FakeClock = FakeClock(),
) {
  // Fake-Wert, zur Laufzeit gebaut, damit kein Secret-Muster im Quelltext steht
  val triggerSecret = (0..15).joinToString("") { it.toString(16) }.repeat(3)
  // Fake-Wert, zur Laufzeit gebaut, damit kein Secret-Muster im Quelltext steht
  val nfcSecret = (15 downTo 0).joinToString("") { it.toString(16) }.repeat(3)
  val snapshots = mutableMapOf<String, VehicleSnapshot>()
  val pending = mutableListOf<PendingConfirmation>()
  val openedApps = mutableListOf<EvtfAction>()

  /** The token a shortcut, widget or Tasker task carries for [action]. */
  fun shortcutToken(action: EvtfAction) = ActionTokens.forAction(triggerSecret, action.id)

  /** The token an NFC tag written by the app carries for [action]. */
  fun tagToken(action: EvtfAction) = ActionTokens.forAction(nfcSecret, action.id)

  /** A tap inside the app. */
  fun tap(action: EvtfAction, value: String? = null) = run(action, TriggerSource.IN_APP, value, requestedVehicleId = null)

  /** A tap on the paired watch. */
  fun watch(action: EvtfAction) = run(action, TriggerSource.WATCH, null, requestedVehicleId = null)

  /** The proximity service noticed the phone walking up to the car. */
  fun walkUp() = run(EvtfAction.UNLOCK, TriggerSource.PROXIMITY, null, requestedVehicleId = null)

  /**
   * An intent to RunActionActivity / AutomationReceiver: `action_id`, `value`, `vehicle_id` and `token` extras, or an
   * `evtf://run?action=…&token=…` URI from a tag ([uriToken]).
   */
  fun intent(actionId: String?, value: String? = null, vehicleId: String? = null, extraToken: String? = null, uriToken: String? = null): Outcome {
    val source = ActionTokens.resolveSource(actionId, extraToken, uriToken, triggerSecret = { triggerSecret }, nfcSecret = { nfcSecret })
    val action = EvtfAction.fromId(actionId) ?: return Outcome(null, null, source, null)
    return run(action, source, value, vehicleId)
  }

  /** The user taps "Run" on the confirmation screen of [request]. */
  fun confirm(request: PendingConfirmation): Outcome {
    check(pending.remove(request)) { "no such confirmation: $request" }
    return run(request.action, TriggerSource.CONFIRMED, request.value, request.vehicleId)
  }

  fun deleteVehicle(id: String) {
    vehicles = vehicles.filter { it.id != id }
    if (selectedId == id) selectedId = vehicles.firstOrNull()?.id
    snapshots.remove(id)
  }

  private fun run(action: EvtfAction, source: TriggerSource, value: String?, requestedVehicleId: String?): Outcome {
    val vehicle = VehicleSelection.pick(vehicles, requestedVehicleId, selectedId)
    // RunActionActivity, ActionLauncher and ActionHost check the Bluetooth permission first; the demo needs none.
    if (ActionPolicy.needsBluetooth(action, settings) && link.state == LinkState.PERMISSION_DENIED) {
      return Outcome(null, CommandResult.Failure("bluetooth permission missing", FailureCode.PERMISSION), source, vehicle)
    }
    val plan = CommandGate.plan(action, vehicle, settings, value, source, phoneLocked, requestedVehicleId)
    val result = when (plan) {
      is CommandPlan.Denied -> CommandResult.Failure(plan.reason.name)
      CommandPlan.NeedsConfirmation -> askConfirmation(PendingConfirmation(action, source, value, vehicle?.id))
      CommandPlan.OpenApp -> CommandResult.Success.also { openedApps += action }
      is CommandPlan.Demo -> {
        snapshots[DemoCar.VEHICLE_ID] = DemoCar.next(snapshots[DemoCar.VEHICLE_ID], action, plan.value, clock.now)
        CommandResult.Success
      }
      CommandPlan.NoVehicle -> CommandResult.Failure(CommandGate.REASON_NO_VEHICLE)
      CommandPlan.VehicleNotFound -> CommandResult.Failure(CommandGate.REASON_VEHICLE_NOT_FOUND)
      CommandPlan.InvalidValue -> CommandResult.Failure("invalid value", FailureCode.INVALID_VALUE)
      is CommandPlan.Send -> send(action, source, value, requireNotNull(vehicle), plan)
    }
    return Outcome(plan, result, source, vehicle)
  }

  private fun askConfirmation(request: PendingConfirmation): CommandResult {
    // Without notifications the question could never be answered (CommandDispatcher reports it instead).
    if (!notificationsAllowed) return CommandResult.Failure("confirmation needs the notification permission")
    pending += request
    return CommandResult.Failure("awaiting confirmation")
  }

  private fun send(action: EvtfAction, source: TriggerSource, value: String?, vehicle: Vehicle, plan: CommandPlan.Send): CommandResult {
    // Remote drive outside the app: no biometric prompt possible, so CommandDispatcher asks for a confirmation.
    if (action == EvtfAction.REMOTE_DRIVE && source != TriggerSource.IN_APP && source != TriggerSource.CONFIRMED) {
      return askConfirmation(PendingConfirmation(action, source, value, vehicle.id))
    }
    val result = link.send(plan.vin, action, plan.value, plan.minRssi)
    if (result is CommandResult.Success) snapshots[vehicle.id]?.let { snapshots[vehicle.id] = it.after(action, plan.value) }
    return result
  }
}
