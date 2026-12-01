package de.juliandigitalproducts.evtriggerflows.core

import de.juliandigitalproducts.evtriggerflows.core.proximity.ProximityDetector

/** What happens with a command request before anything talks to the car (see [CommandGate.plan]). */
sealed interface CommandPlan {
  /** [ActionPolicy] refused the request. */
  data class Denied(val reason: DenyReason) : CommandPlan

  /** The user has to confirm first (confirmation screen or notification). */
  data object NeedsConfirmation : CommandPlan

  /** A Basic ("Function B") action: it only opens another app or link. */
  data object OpenApp : CommandPlan

  /** Demo mode: nothing is sent, the made-up car takes the new state. */
  data class Demo(val value: Int?) : CommandPlan

  /** No vehicle (or one without a VIN) to send the command to. */
  data object NoVehicle : CommandPlan

  /** The request named a vehicle that does not exist (any more), e.g. an automation for a deleted car. */
  data object VehicleNotFound : CommandPlan

  /** The action needs a number and the request has none in the allowed range. */
  data object InvalidValue : CommandPlan

  /**
   * Send the command to [vin]. [minRssi] is set for proximity unlock only: the car's signal on the authenticated
   * connection must be at least that strong (a faked advertisement cannot pass it).
   */
  data class Send(val vin: String, val value: Int?, val minRssi: Int?) : CommandPlan
}

/**
 * The Android-free part of running a command, in the order the app applies it: policy, Basic actions, demo mode,
 * vehicle, value, proximity check. The app's CommandDispatcher turns the plan into toasts, notifications, app
 * launches or a Bluetooth command; the JVM tests and the automation harness drive it directly.
 */
object CommandGate {
  /** A few dB of slack: the connection is usually read a moment after the advertisement that triggered it. */
  const val PROXIMITY_RSSI_SLACK = 8

  /** [CommandResult.Failure.reason] of [CommandPlan.NoVehicle] and [CommandPlan.VehicleNotFound]. */
  const val REASON_NO_VEHICLE = "no vehicle"
  const val REASON_VEHICLE_NOT_FOUND = "vehicle not found"

  /**
   * [vehicle] is the one the request resolved to (see [VehicleSelection.pick]); [requestedVehicleId] the id the request
   * named, if any, so a missing named car is reported as such.
   */
  fun plan(
    action: EvtfAction,
    vehicle: Vehicle?,
    settings: EvtfSettings,
    value: String?,
    source: TriggerSource,
    phoneLocked: Boolean,
    requestedVehicleId: String? = null,
  ): CommandPlan {
    when (val decision = ActionPolicy.decide(action, source, phoneLocked, settings)) {
      is PolicyDecision.Deny -> return CommandPlan.Denied(decision.reason)
      PolicyDecision.Confirm -> return CommandPlan.NeedsConfirmation
      PolicyDecision.Allow -> Unit
    }
    if (action.category == EvtfCategory.FUNCTION_B) {
      // A shortcut or automation for a deleted car says so, instead of "address missing" or opening an app for no car (U7-a).
      if (vehicle == null && !requestedVehicleId.isNullOrBlank()) return CommandPlan.VehicleNotFound
      return CommandPlan.OpenApp
    }

    // Demo mode needs no vehicle; a real command checks the vehicle before the value.
    if (!settings.demoMode) {
      if (vehicle == null && !requestedVehicleId.isNullOrBlank()) return CommandPlan.VehicleNotFound
      if (vehicle?.vin.isNullOrBlank()) return CommandPlan.NoVehicle
    }
    val number = if (action.needsValue) ActionPolicy.parseValue(action, value) ?: return CommandPlan.InvalidValue else null
    if (settings.demoMode) return CommandPlan.Demo(number)

    val minRssi = if (source == TriggerSource.PROXIMITY) {
      ProximityDetector.rssiForMeters(settings.proximityMeters) - PROXIMITY_RSSI_SLACK
    } else {
      null
    }
    return CommandPlan.Send(requireNotNull(vehicle).vin, number, minRssi)
  }
}
