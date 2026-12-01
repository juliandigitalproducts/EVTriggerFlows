package de.juliandigitalproducts.evtriggerflows.core

/** Why a BLE action can't run right now; the UI greys its tile and explains it on tap. */
enum class Unavailable {
  /** EV Trigger Flows's Bluetooth functions are switched off in the settings. */
  BLE_FEATURES_OFF,

  /** No vehicle is set up yet. */
  NO_VEHICLE,

  /** The phone's Bluetooth is off. */
  BLUETOOTH_OFF,

  /** The car did not answer: out of range. Only known after trying. */
  OUT_OF_RANGE,
}

object Availability {
  /**
   * First reason that blocks [action], or null if it can run. Basic actions and the demo mode never
   * need the car. [bluetoothOn] is the adapter state; pass true where it is not known yet.
   */
  fun check(action: EvtfAction, settings: EvtfSettings, hasVehicle: Boolean, bluetoothOn: Boolean): Unavailable? = when {
    !ActionPolicy.needsBluetooth(action, settings) -> null
    !settings.experimentalBle -> Unavailable.BLE_FEATURES_OFF
    !hasVehicle -> Unavailable.NO_VEHICLE
    !bluetoothOn -> Unavailable.BLUETOOTH_OFF
    else -> null
  }

  /** The [Unavailable] behind a failed run, so the app and the watch explain it the same short way. */
  fun fromFailure(failure: CommandResult.Failure): Unavailable? = when {
    failure.reason == DenyReason.BLE_DISABLED.name -> Unavailable.BLE_FEATURES_OFF
    failure.reason == CommandGate.REASON_NO_VEHICLE -> Unavailable.NO_VEHICLE
    failure.code == FailureCode.BLUETOOTH_OFF -> Unavailable.BLUETOOTH_OFF
    failure.code == FailureCode.NOT_REACHABLE -> Unavailable.OUT_OF_RANGE
    else -> null
  }
}
