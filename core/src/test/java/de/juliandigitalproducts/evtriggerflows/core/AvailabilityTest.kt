package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Demo-mode gating: the demo sends nothing, so Bluetooth switch, permissions and adapter don't matter. */
class AvailabilityTest {
  private val off = EvtfSettings(onboarded = true)
  private val ble = off.copy(experimentalBle = true)
  private val demo = off.copy(demoMode = true)

  @Test
  fun basicActionsAreAlwaysAvailable() {
    assertNull(Availability.check(EvtfAction.NAVIGATE_HOME, off, hasVehicle = false, bluetoothOn = false))
    assertFalse(ActionPolicy.needsBluetooth(EvtfAction.OPEN_TESLA_APP, ble))
  }

  @Test
  fun reasonsComeInTheOrderTheUserFixesThem() {
    assertEquals(Unavailable.BLE_FEATURES_OFF, Availability.check(EvtfAction.LOCK, off, hasVehicle = false, bluetoothOn = false))
    assertEquals(Unavailable.NO_VEHICLE, Availability.check(EvtfAction.LOCK, ble, hasVehicle = false, bluetoothOn = false))
    assertEquals(Unavailable.BLUETOOTH_OFF, Availability.check(EvtfAction.LOCK, ble, hasVehicle = true, bluetoothOn = false))
    assertNull(Availability.check(EvtfAction.LOCK, ble, hasVehicle = true, bluetoothOn = true))
  }

  @Test
  fun demoSkipsEveryBluetoothCheck() {
    assertFalse(ActionPolicy.needsBluetooth(EvtfAction.LOCK, demo))
    assertTrue(ActionPolicy.needsBluetooth(EvtfAction.LOCK, ble))
    assertNull(Availability.check(EvtfAction.UNLOCK, demo, hasVehicle = false, bluetoothOn = false))
  }

  @Test
  fun demoIsNotDeniedForTheBluetoothSwitch() {
    assertEquals(PolicyDecision.Allow, ActionPolicy.decide(EvtfAction.LOCK, TriggerSource.TRUSTED, false, demo))
    assertEquals(PolicyDecision.Deny(DenyReason.BLE_DISABLED), ActionPolicy.decide(EvtfAction.LOCK, TriggerSource.TRUSTED, false, off))
  }

  @Test
  fun demoPlansNeverSendEvenWithoutTheSwitch() {
    val plan = CommandGate.plan(EvtfAction.LOCK, null, demo, null, TriggerSource.TRUSTED, phoneLocked = false)
    assertTrue(plan is CommandPlan.Demo)
  }

  @Test
  fun demoKeepsTheOtherRules() {
    // Passive, locked phone and foreign apps are still refused: the demo only drops the Bluetooth checks.
    assertEquals(PolicyDecision.Deny(DenyReason.INACTIVE), ActionPolicy.decide(EvtfAction.LOCK, TriggerSource.TRUSTED, false, demo.copy(active = false)))
    assertEquals(
      PolicyDecision.Deny(DenyReason.NOT_ALLOWED_EXTERNAL),
      ActionPolicy.decide(EvtfAction.LOCK, TriggerSource.EXTERNAL, false, demo),
    )
  }

  @Test
  fun failuresMapToTheSameShortReasons() {
    val denied = CommandGate.plan(EvtfAction.LOCK, null, off, null, TriggerSource.WATCH, phoneLocked = false)
    assertEquals(CommandPlan.Denied(DenyReason.BLE_DISABLED), denied)
    assertEquals(Unavailable.BLE_FEATURES_OFF, Availability.fromFailure(CommandResult.Failure(DenyReason.BLE_DISABLED.name, FailureCode.OTHER)))
    assertEquals(Unavailable.NO_VEHICLE, Availability.fromFailure(CommandResult.Failure(CommandGate.REASON_NO_VEHICLE, FailureCode.OTHER)))
    assertEquals(Unavailable.BLUETOOTH_OFF, Availability.fromFailure(CommandResult.Failure("x", FailureCode.BLUETOOTH_OFF)))
    assertEquals(Unavailable.OUT_OF_RANGE, Availability.fromFailure(CommandResult.Failure("x", FailureCode.NOT_REACHABLE)))
    assertNull(Availability.fromFailure(CommandResult.Failure("x", FailureCode.KEY_NOT_PAIRED)))
  }
}
