package de.juliandigitalproducts.evtriggerflows.core

import de.juliandigitalproducts.evtriggerflows.core.proximity.ProximityDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class CommandGateTest {
  private val car = Vehicle(id = "a", name = "A", vin = "5YJ3E7EB0KF000001")
  private val other = Vehicle(id = "b", name = "B", vin = "5YJ3E7EB0KF000002")
  private val ble = EvtfSettings(experimentalBle = true)

  private fun plan(
    action: EvtfAction,
    vehicle: Vehicle? = car,
    settings: EvtfSettings = ble,
    value: String? = null,
    source: TriggerSource = TriggerSource.IN_APP,
    locked: Boolean = false,
    requestedId: String? = null,
  ) = CommandGate.plan(action, vehicle, settings, value, source, locked, requestedId)

  /** B9 + U7: Tasker names a deleted car → nothing is sent (not to the selected car either), reported as "not found". */
  @Test
  fun namedDeletedVehicleIsNotFoundNotTheSelectedCar() {
    val vehicle = VehicleSelection.pick(listOf(car, other), requestedId = "deleted", selectedId = "a")
    val settings = ble.copy(criticalDirectIds = listOf(EvtfAction.UNLOCK.id))
    assertEquals(CommandPlan.VehicleNotFound, plan(EvtfAction.UNLOCK, vehicle, settings, source = TriggerSource.TRUSTED, requestedId = "deleted"))
    // Without a named vehicle and none set up it stays "no vehicle"; in demo mode the demo car runs anyway.
    assertEquals(CommandPlan.NoVehicle, plan(EvtfAction.UNLOCK, null, settings, source = TriggerSource.TRUSTED))
    assertEquals(CommandPlan.Demo(null), plan(EvtfAction.LOCK, null, ble.copy(demoMode = true), requestedId = "deleted"))
  }

  @Test
  fun sendsToTheVehiclesVinWithTheParsedValue() {
    assertEquals(CommandPlan.Send(car.vin, 80, null), plan(EvtfAction.CHARGE_LIMIT, value = "80"))
    assertEquals(CommandPlan.Send(car.vin, 21, null), plan(EvtfAction.SET_TEMPERATURE, value = " 20,6 "))
    assertEquals(CommandPlan.Send(car.vin, null, null), plan(EvtfAction.LOCK))
  }

  @Test
  fun policyComesFirst() {
    assertEquals(CommandPlan.Denied(DenyReason.BLE_DISABLED), plan(EvtfAction.LOCK, settings = EvtfSettings()))
    assertEquals(CommandPlan.Denied(DenyReason.INACTIVE), plan(EvtfAction.LOCK, settings = ble.copy(active = false), source = TriggerSource.TRUSTED))
    assertEquals(CommandPlan.NeedsConfirmation, plan(EvtfAction.UNLOCK, source = TriggerSource.NFC))
    // Denied even without a vehicle: the policy answer is shown, not "no vehicle".
    assertEquals(CommandPlan.Denied(DenyReason.NOT_ALLOWED_EXTERNAL), plan(EvtfAction.UNLOCK, vehicle = null, source = TriggerSource.EXTERNAL))
  }

  @Test
  fun basicActionsOnlyOpenAnApp() {
    assertEquals(CommandPlan.OpenApp, plan(EvtfAction.OPEN_TESLA_APP, vehicle = null, settings = EvtfSettings()))
    assertEquals(CommandPlan.OpenApp, plan(EvtfAction.NAVIGATE_ADDRESS, value = "Berlin"))
  }

  /** U7-a: a navigation shortcut for a deleted car reports "vehicle not found", not "address missing". */
  @Test
  fun basicActionForADeletedVehicleIsNotFound() {
    val vehicle = VehicleSelection.pick(listOf(car, other), requestedId = "deleted", selectedId = "a")
    assertEquals(CommandPlan.VehicleNotFound, plan(EvtfAction.NAVIGATE_HOME, vehicle, requestedId = "deleted"))
    assertEquals(CommandPlan.VehicleNotFound, plan(EvtfAction.OPEN_TESLA_APP, vehicle, settings = EvtfSettings(), requestedId = "deleted"))
    assertEquals(CommandPlan.VehicleNotFound, plan(EvtfAction.NAVIGATE_HOME, vehicle, settings = ble.copy(demoMode = true), requestedId = "deleted"))
    // A named car that exists, or no name at all, opens the app as before.
    assertEquals(CommandPlan.OpenApp, plan(EvtfAction.NAVIGATE_HOME, car, requestedId = "a"))
    assertEquals(CommandPlan.OpenApp, plan(EvtfAction.NAVIGATE_HOME, vehicle = null))
  }

  @Test
  fun vehicleIsCheckedBeforeTheValue() {
    assertEquals(CommandPlan.NoVehicle, plan(EvtfAction.CHARGE_LIMIT, vehicle = null, value = "abc"))
    assertEquals(CommandPlan.NoVehicle, plan(EvtfAction.LOCK, vehicle = car.copy(vin = " ")))
    assertEquals(CommandPlan.InvalidValue, plan(EvtfAction.CHARGE_LIMIT, value = "abc"))
    assertEquals(CommandPlan.InvalidValue, plan(EvtfAction.CHARGE_LIMIT, value = "101"))
    assertEquals(CommandPlan.InvalidValue, plan(EvtfAction.CHARGE_LIMIT, value = null))
  }

  @Test
  fun demoModeNeedsNoVehicleButAValidValue() {
    val demo = ble.copy(demoMode = true)
    assertEquals(CommandPlan.Demo(null), plan(EvtfAction.LOCK, vehicle = null, settings = demo))
    assertEquals(CommandPlan.Demo(90), plan(EvtfAction.CHARGE_LIMIT, vehicle = null, settings = demo, value = "90"))
    assertEquals(CommandPlan.InvalidValue, plan(EvtfAction.CHARGE_LIMIT, vehicle = null, settings = demo, value = "9"))
  }

  @Test
  fun onlyProximityUnlockCarriesTheSignalCheck() {
    val proximity = ble.copy(proximityUnlock = true, proximityMeters = 5)
    val expected = ProximityDetector.rssiForMeters(5) - CommandGate.PROXIMITY_RSSI_SLACK
    assertEquals(CommandPlan.Send(car.vin, null, expected), plan(EvtfAction.UNLOCK, settings = proximity, source = TriggerSource.PROXIMITY))
    assertEquals(CommandPlan.Send(car.vin, null, null), plan(EvtfAction.UNLOCK, settings = proximity, source = TriggerSource.CONFIRMED))
  }

  /** The gate never overrides the policy: for every action, source and lock state Deny/Confirm come through 1:1. */
  @Test
  fun deniedAndConfirmMirrorActionPolicy() {
    val variants = listOf(ble, ble.copy(active = false), ble.copy(automationWhenLocked = false), EvtfSettings(),
      ble.copy(criticalDirectIds = ActionPolicy.critical.map { it.id }, criticalDirectWhenLocked = true, proximityUnlock = true))
    for (settings in variants) for (action in EvtfAction.entries) for (source in TriggerSource.entries) for (locked in listOf(false, true)) {
      val expected = when (val decision = ActionPolicy.decide(action, source, locked, settings)) {
        is PolicyDecision.Deny -> CommandPlan.Denied(decision.reason)
        PolicyDecision.Confirm -> CommandPlan.NeedsConfirmation
        PolicyDecision.Allow -> null
      }
      val actual = plan(action, settings = settings, value = "20", source = source, locked = locked)
      if (expected != null) assertEquals("$action $source locked=$locked", expected, actual)
    }
  }
}
