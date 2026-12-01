package de.juliandigitalproducts.evtriggerflows.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.automation.ActionRequest
import de.juliandigitalproducts.evtriggerflows.automation.ActionRunner
import de.juliandigitalproducts.evtriggerflows.automation.Notifier
import de.juliandigitalproducts.evtriggerflows.core.CommandGate
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The automation path on the device (store, runner, dispatcher, notification texts), without a car. */
@RunWith(AndroidJUnit4::class)
class AutomationE2eTest {
  private val car = Vehicle(id = "e2e-car", name = "E2E Car", vin = "5YJ3E1EA7KF000001")
  private val ble = EvtfSettings(onboarded = true, experimentalBle = true)

  /** B9 + U7: a Tasker request for a deleted car runs nowhere and says "vehicle not found", not "unexpected error". */
  @Test
  fun requestForADeletedVehicleIsReportedAsNotFound() = runBlocking {
    seedApp(ble, listOf(car))
    val result = ActionRunner.execute(appContext, ActionRequest(EvtfAction.FLASH_LIGHTS.id, TriggerSource.TRUSTED, vehicleId = "deleted-car"))
    assertEquals(CommandResult.Failure(CommandGate.REASON_VEHICLE_NOT_FOUND), result)
    assertEquals(string(R.string.fail_vehicle_not_found), Notifier.failureText(appContext, result as CommandResult.Failure))
  }

  /** U7-a: a navigation shortcut for a deleted car says "vehicle not found", not "address missing". */
  @Test
  fun navigationForADeletedVehicleIsReportedAsNotFound() = runBlocking {
    seedApp(ble, listOf(car))
    val result = ActionRunner.execute(appContext, ActionRequest(EvtfAction.NAVIGATE_HOME.id, TriggerSource.TRUSTED, vehicleId = "deleted-car"))
    assertEquals(CommandResult.Failure(CommandGate.REASON_VEHICLE_NOT_FOUND), result)
  }

  @Test
  fun requestWithoutAnyVehicleSaysSo() = runBlocking {
    seedApp(ble)
    val result = ActionRunner.execute(appContext, ActionRequest(EvtfAction.FLASH_LIGHTS.id, TriggerSource.TRUSTED))
    assertEquals(CommandResult.Failure(CommandGate.REASON_NO_VEHICLE), result)
    assertEquals(string(R.string.fail_no_vehicle), Notifier.failureText(appContext, result as CommandResult.Failure))
  }

  @Test
  fun bluetoothFeaturesOffBlockAutomation() = runBlocking {
    seedApp(EvtfSettings(onboarded = true), listOf(car))
    val result = ActionRunner.execute(appContext, ActionRequest(EvtfAction.FLASH_LIGHTS.id, TriggerSource.TRUSTED))
    assertTrue(result is CommandResult.Failure && result.reason == "BLE_DISABLED")
  }
}
