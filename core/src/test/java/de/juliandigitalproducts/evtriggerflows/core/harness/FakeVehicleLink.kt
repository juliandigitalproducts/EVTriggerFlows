package de.juliandigitalproducts.evtriggerflows.core.harness

import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.FailureCode
import de.juliandigitalproducts.evtriggerflows.core.ble.Commands

/** How the (fake) Bluetooth link to the car behaves. */
enum class LinkState(val failure: FailureCode?) {
  REACHABLE(null),
  OFFLINE(FailureCode.NOT_REACHABLE),
  PERMISSION_DENIED(FailureCode.PERMISSION),
  BLUETOOTH_OFF(FailureCode.BLUETOOTH_OFF),
  KEY_NOT_PAIRED(FailureCode.KEY_NOT_PAIRED),
  REJECTED(FailureCode.VEHICLE_REJECTED),
}

data class SentCommand(val vin: String, val action: EvtfAction, val value: Int?, val minRssi: Int?, val payload: ByteArray) {
  override fun equals(other: Any?) = other is SentCommand && vin == other.vin && action == other.action && value == other.value &&
    minRssi == other.minRssi && payload.contentEquals(other.payload)

  override fun hashCode() = listOf(vin, action, value, minRssi, payload.contentHashCode()).hashCode()
}

/**
 * Stands in for TeslaController.sendCommand, in its order: the real protocol encoder ([Commands.forAction]) first,
 * then the connection ([state]), then the proximity check on the car's own signal ([rssi] against minRssi).
 * Every command that reached the car is recorded in [sent].
 */
class FakeVehicleLink(var state: LinkState = LinkState.REACHABLE, var rssi: Int? = -50) {
  val sent = mutableListOf<SentCommand>()
  var attempts = 0
    private set

  fun send(vin: String, action: EvtfAction, value: Int?, minRssi: Int?): CommandResult {
    attempts++
    val command = Commands.forAction(action, value)
      ?: return if (action.needsValue) CommandResult.Failure("missing or invalid value", FailureCode.INVALID_VALUE) else CommandResult.NotImplemented
    state.failure?.let { return CommandResult.Failure(state.name, it) }
    val signal = rssi
    if (minRssi != null && (signal == null || signal < minRssi)) return CommandResult.Failure("car not near enough", FailureCode.NOT_REACHABLE)
    sent += SentCommand(vin, action, value, minRssi, command.payload)
    return CommandResult.Success
  }
}

/** A clock the harness moves by hand (demo charging, confirmation order). */
class FakeClock(var now: Long = T0) {
  fun advanceMinutes(minutes: Int) { now += minutes * 60_000L }

  companion object {
    /** 2027-01-15 08:00 UTC; any fixed instant works. */
    const val T0 = 1_800_000_000_000L
  }
}
