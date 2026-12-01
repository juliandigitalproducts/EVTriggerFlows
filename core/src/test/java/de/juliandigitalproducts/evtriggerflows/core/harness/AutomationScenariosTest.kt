package de.juliandigitalproducts.evtriggerflows.core.harness

import de.juliandigitalproducts.evtriggerflows.core.CommandPlan
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.DemoCar
import de.juliandigitalproducts.evtriggerflows.core.DenyReason
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.FailureCode
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Step-by-step stories on [HarnessPhone]: what a user, Tasker, a tag, the watch or the car itself would do. */
class AutomationScenariosTest {
  private val car = Vehicle(id = "car", name = "Model 3", vin = "5YJ3E7EB0KF000001")
  private val other = Vehicle(id = "other", name = "Model Y", vin = "7SAYGDEE1RA000002")

  private fun phone(vararg vehicles: Vehicle, settings: EvtfSettings = EvtfSettings(experimentalBle = true, onboarded = true)) =
    HarnessPhone(vehicles.toList(), settings = settings).apply { vehicles.forEach { snapshots[it.id] = DemoCar.start(clock.now) } }

  @Test
  fun taskerUnlockForADeletedCarDoesNotOpenTheOtherCar() {
    val phone = phone(car, other, settings = EvtfSettings(experimentalBle = true, criticalDirectIds = listOf(EvtfAction.UNLOCK.id)))
    phone.deleteVehicle(other.id)
    val outcome = phone.intent(EvtfAction.UNLOCK.id, vehicleId = other.id, extraToken = phone.shortcutToken(EvtfAction.UNLOCK))
    assertEquals(TriggerSource.TRUSTED, outcome.source)
    assertEquals(CommandPlan.VehicleNotFound, outcome.plan)
    assertTrue(phone.link.sent.isEmpty())
    assertEquals(true, phone.snapshots.getValue(car.id).locked)
  }

  @Test
  fun confirmationArrivingAfterTheCarWasDeletedRunsNowhere() {
    val phone = phone(car, other)
    phone.selectedId = other.id
    phone.intent(EvtfAction.TRUNK.id, extraToken = phone.shortcutToken(EvtfAction.TRUNK))
    val request = phone.pending.single()
    assertEquals(other.id, request.vehicleId)
    phone.deleteVehicle(other.id)
    assertEquals(CommandPlan.VehicleNotFound, phone.confirm(request).plan)
    assertTrue(phone.link.sent.isEmpty())
  }

  @Test
  fun nfcTagUnlockAsksFirstAndRunsAfterTheConfirmation() {
    val phone = phone(car)
    val tag = phone.intent(EvtfAction.UNLOCK.id, uriToken = phone.tagToken(EvtfAction.UNLOCK))
    assertEquals(TriggerSource.NFC, tag.source)
    assertEquals(CommandPlan.NeedsConfirmation, tag.plan)
    assertTrue(phone.link.sent.isEmpty())
    assertEquals(CommandResult.Success, phone.confirm(phone.pending.single()).result)
    assertEquals(listOf(EvtfAction.UNLOCK), phone.link.sent.map { it.action })
    assertEquals(false, phone.snapshots.getValue(car.id).locked)
  }

  @Test
  fun confirmationWithoutNotificationPermissionIsReportedNotSilentlyDropped() {
    val phone = phone(car).apply { notificationsAllowed = false }
    val outcome = phone.intent(EvtfAction.UNLOCK.id, uriToken = phone.tagToken(EvtfAction.UNLOCK))
    assertEquals("confirmation needs the notification permission", (outcome.result as CommandResult.Failure).reason)
    assertTrue(phone.pending.isEmpty())
  }

  @Test
  fun aCopiedShortcutTokenOpensOnlyItsOwnAction() {
    val phone = phone(car)
    val honkToken = phone.shortcutToken(EvtfAction.HONK)
    assertEquals(CommandResult.Success, phone.intent(EvtfAction.HONK.id, extraToken = honkToken).result)
    val misuse = phone.intent(EvtfAction.UNLOCK.id, extraToken = honkToken)
    assertEquals(TriggerSource.EXTERNAL, misuse.source)
    assertEquals(CommandPlan.Denied(DenyReason.NOT_ALLOWED_EXTERNAL), misuse.plan)
    assertEquals(listOf(EvtfAction.HONK), phone.link.sent.map { it.action })
  }

  @Test
  fun offlineCarFailsThenWorksOnceItIsBackInRange() {
    val phone = phone(car)
    phone.link.state = LinkState.OFFLINE
    val first = phone.tap(EvtfAction.CLIMATE_ON)
    assertEquals(FailureCode.NOT_REACHABLE, (first.result as CommandResult.Failure).code)
    assertFalse(phone.snapshots.getValue(car.id).climateOn)
    phone.link.state = LinkState.REACHABLE
    assertEquals(CommandResult.Success, phone.tap(EvtfAction.CLIMATE_ON).result)
    assertTrue(phone.snapshots.getValue(car.id).climateOn)
  }

  @Test
  fun revokedBluetoothPermissionIsReportedAsPermission() {
    val phone = phone(car)
    phone.link.state = LinkState.PERMISSION_DENIED
    val outcome = phone.watch(EvtfAction.LOCK)
    assertEquals(FailureCode.PERMISSION, (outcome.result as CommandResult.Failure).code)
    assertTrue(phone.link.sent.isEmpty())
  }

  @Test
  fun proximityUnlocksOnlyWhenTheCarIsReallyNear() {
    val phone = phone(car, settings = EvtfSettings(experimentalBle = true, proximityUnlock = true, proximityMeters = 3))
    phone.link.rssi = -95
    assertEquals(FailureCode.NOT_REACHABLE, (phone.walkUp().result as CommandResult.Failure).code)
    phone.link.rssi = -55
    assertEquals(CommandResult.Success, phone.walkUp().result)
    assertTrue(phone.link.sent.single().minRssi != null)
    // Locked phone without "also when locked": ask instead of opening the car.
    phone.phoneLocked = true
    assertEquals(CommandPlan.NeedsConfirmation, phone.walkUp().plan)
  }

  @Test
  fun lockedPhoneStopsOtherAppsAndStrictAutomation() {
    val phone = phone(car, settings = EvtfSettings(experimentalBle = true, automationWhenLocked = false, externalActionIds = listOf(EvtfAction.HONK.id)))
    phone.phoneLocked = true
    assertEquals(CommandPlan.Denied(DenyReason.PHONE_LOCKED), phone.intent(EvtfAction.HONK.id).plan)
    assertEquals(CommandPlan.Denied(DenyReason.PHONE_LOCKED), phone.intent(EvtfAction.LOCK.id, extraToken = phone.shortcutToken(EvtfAction.LOCK)).plan)
    phone.phoneLocked = false
    assertEquals(CommandResult.Success, phone.intent(EvtfAction.HONK.id).result)
  }

  @Test
  fun passiveModeIgnoresAutomationButNotTheApp() {
    val phone = phone(car, settings = EvtfSettings(experimentalBle = true, active = false))
    assertEquals(CommandPlan.Denied(DenyReason.INACTIVE), phone.watch(EvtfAction.LOCK).plan)
    assertEquals(CommandPlan.Denied(DenyReason.INACTIVE), phone.intent(EvtfAction.OPEN_TESLA_APP.id).plan)
    assertEquals(CommandResult.Success, phone.tap(EvtfAction.LOCK).result)
  }

  @Test
  fun demoModeChargesWithTheClockAndSendsNothing() {
    val phone = phone(settings = EvtfSettings(experimentalBle = true, demoMode = true))
    assertEquals(CommandResult.Success, phone.tap(EvtfAction.CHARGE_LIMIT, "90").result)
    val atStart = phone.snapshots.getValue(DemoCar.VEHICLE_ID)
    phone.clock.advanceMinutes(45)
    phone.tap(EvtfAction.LOCK)
    val later = phone.snapshots.getValue(DemoCar.VEHICLE_ID)
    assertEquals(90, later.chargeLimit)
    assertTrue("battery ${atStart.batteryPercent} → ${later.batteryPercent}", later.batteryPercent > atStart.batteryPercent)
    assertEquals(0, phone.link.attempts)
  }

  @Test
  fun demoRunsWithoutPermissionSwitchOrAdapter() {
    // No Bluetooth permission, Bluetooth switch off, adapter off: a shortcut and the watch still drive the demo car.
    val phone = HarnessPhone(emptyList(), settings = EvtfSettings(onboarded = true, demoMode = true), link = FakeVehicleLink(LinkState.PERMISSION_DENIED))
    assertEquals(CommandResult.Success, phone.intent(EvtfAction.LOCK.id, extraToken = phone.shortcutToken(EvtfAction.LOCK)).result)
    phone.link.state = LinkState.BLUETOOTH_OFF
    assertEquals(CommandResult.Success, phone.watch(EvtfAction.CLIMATE_ON).result)
    assertEquals(true, phone.snapshots.getValue(DemoCar.VEHICLE_ID).climateOn)
    assertEquals(0, phone.link.attempts)
    // Real mode stays strict: the permission is asked for before anything else.
    phone.settings = EvtfSettings(onboarded = true, experimentalBle = true)
    phone.link.state = LinkState.PERMISSION_DENIED
    phone.vehicles = listOf(car)
    phone.selectedId = car.id
    val real = phone.intent(EvtfAction.LOCK.id, extraToken = phone.shortcutToken(EvtfAction.LOCK))
    assertEquals(FailureCode.PERMISSION, (real.result as CommandResult.Failure).code)
    assertEquals(0, phone.link.attempts)
  }

  @Test
  fun taskerValuesAreRangeChecked() {
    val phone = phone(car)
    val token = phone.shortcutToken(EvtfAction.CHARGE_LIMIT)
    assertEquals(CommandPlan.InvalidValue, phone.intent(EvtfAction.CHARGE_LIMIT.id, value = "120", extraToken = token).plan)
    assertEquals(CommandPlan.InvalidValue, phone.intent(EvtfAction.CHARGE_LIMIT.id, value = "%LIMIT", extraToken = token).plan)
    assertEquals(CommandResult.Success, phone.intent(EvtfAction.CHARGE_LIMIT.id, value = "85", extraToken = token).result)
    assertEquals(85, phone.snapshots.getValue(car.id).chargeLimit)
  }

  @Test
  fun unknownActionIdsAreIgnored() {
    val phone = phone(car)
    val outcome = phone.intent("format_the_car", extraToken = "x")
    assertNull(outcome.plan)
    assertEquals(0, phone.link.attempts)
  }

  @Test
  fun remoteDriveFromAShortcutAlwaysNeedsAConfirmation() {
    val phone = phone(car, settings = EvtfSettings(experimentalBle = true, criticalDirectIds = listOf(EvtfAction.REMOTE_DRIVE.id), criticalDirectWhenLocked = true))
    val outcome = phone.intent(EvtfAction.REMOTE_DRIVE.id, extraToken = phone.shortcutToken(EvtfAction.REMOTE_DRIVE))
    assertEquals(CommandPlan.NeedsConfirmation, outcome.plan)
    assertTrue(phone.link.sent.isEmpty())
  }
}
