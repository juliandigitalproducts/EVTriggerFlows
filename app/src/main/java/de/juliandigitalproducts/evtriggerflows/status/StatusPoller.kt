package de.juliandigitalproducts.evtriggerflows.status

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import kotlinx.coroutines.flow.first
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.DemoCar
import de.juliandigitalproducts.evtriggerflows.core.StatusMode
import de.juliandigitalproducts.evtriggerflows.core.projected
import de.juliandigitalproducts.evtriggerflows.core.VehicleSnapshot
import de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import java.util.concurrent.TimeUnit
import androidx.glance.appwidget.updateAll
import de.juliandigitalproducts.evtriggerflows.core.VehicleSelection

object StatusPoller {
  private const val OLD_WORK_NAME = "evtf-status-poll"
  private const val WORK_NAME = "evtf-status-next"

  // One permission check for phone, watch and background reads (code review A16).
  fun hasBlePermission(context: Context): Boolean = de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.hasBlePermission(context)

  /**
   * Reads the car status over BLE. Background polls ([wake] = false) never wake the car: if it sleeps only the
   * lock state is refreshed and battery/range are kept from the previous reading.
   */
  suspend fun pollNow(context: Context, wake: Boolean = false): VehicleSnapshot? {
    val store = EvtfStore.get(context)
    val settings = store.settings.first()
    if (settings.demoMode) return pollDemo(context)
    if (!settings.experimentalBle || !settings.active) return null
    if (!hasBlePermission(context)) return null
    val vehicles = store.vehicles.first()
    val selectedId = store.selectedVehicleId.first()
    val vehicle = VehicleSelection.selected(vehicles, selectedId) ?: return null
    val fresh = runCatching { TeslaController.readStatus(context, vehicle.vin, wake) }.getOrNull() ?: return null
    val snapshot = requireNotNull(
      store.updateSnapshot(vehicle.id) { stored ->
        if (fresh.asleep) {
          stored?.projected(fresh.updatedAt)?.copy(locked = fresh.locked, asleep = true, updatedAt = fresh.updatedAt) ?: fresh
        } else {
          fresh
        }
      },
    )
    // The car answered over Bluetooth, so the phone is within a few metres of it: remember where it is parked.
    rememberCarLocation(context)
    if (settings.statusBroadcast) broadcastStatus(context, vehicle.id, snapshot)
    de.juliandigitalproducts.evtriggerflows.wear.WearPush.pushStatus(context, snapshot, vehicle.name)
    return snapshot
  }

  /** Demo mode: the made-up car "answers" with its charging state carried forward to now. */
  private suspend fun pollDemo(context: Context): VehicleSnapshot {
    val store = EvtfStore.get(context)
    val now = System.currentTimeMillis()
    val snapshot = requireNotNull(
      store.updateSnapshot(DemoCar.VEHICLE_ID) { (it ?: DemoCar.start(now)).projected(now).copy(updatedAt = now, asleep = false) },
    )
    de.juliandigitalproducts.evtriggerflows.wear.WearPush.pushStatus(context, snapshot, DemoCar.vehicle.name)
    return snapshot
  }

  /** Stores the phone's current position as the car's position (call only right after reaching the car). */
  suspend fun rememberCarLocation(context: Context) {
    val loc = de.juliandigitalproducts.evtriggerflows.geo.Geo.lastLocation(context) ?: return
    // Old fixes (e.g. from home) would put the car in the wrong place.
    if (System.currentTimeMillis() - loc.time > 2 * 60_000L) return
    EvtfStore.get(context).updateSettings {
      it.copy(carLat = loc.latitude, carLng = loc.longitude, carLocAt = System.currentTimeMillis())
    }
    runBestEffort("refresh finder widget") { de.juliandigitalproducts.evtriggerflows.widget.CarFinderWidget().updateAll(context) }
  }

  private fun broadcastStatus(context: Context, vehicleId: String, snapshot: VehicleSnapshot) {
    val intent = android.content.Intent(de.juliandigitalproducts.evtriggerflows.core.IntentContract.ACTION_STATUS).apply {
      putExtra(de.juliandigitalproducts.evtriggerflows.core.IntentContract.EXTRA_VEHICLE_ID, vehicleId)
      putExtra(de.juliandigitalproducts.evtriggerflows.core.IntentContract.EXTRA_BATTERY, snapshot.batteryPercent)
      putExtra(de.juliandigitalproducts.evtriggerflows.core.IntentContract.EXTRA_RANGE_KM, snapshot.rangeKm)
      putExtra(de.juliandigitalproducts.evtriggerflows.core.IntentContract.EXTRA_CHARGING, snapshot.charging)
      snapshot.locked?.let { putExtra(de.juliandigitalproducts.evtriggerflows.core.IntentContract.EXTRA_LOCKED, it) }
      putExtra(de.juliandigitalproducts.evtriggerflows.core.IntentContract.EXTRA_CLIMATE_ON, snapshot.climateOn)
      putExtra(de.juliandigitalproducts.evtriggerflows.core.IntentContract.EXTRA_INSIDE_C, snapshot.insideTempC)
      putExtra(de.juliandigitalproducts.evtriggerflows.core.IntentContract.EXTRA_OUTSIDE_C, snapshot.outsideTempC)
    }
    // Only to the automation apps, not to every installed app (battery, lock state … code review A8).
    STATUS_RECEIVERS.forEach { pkg -> runBestEffort("broadcast status") { context.sendBroadcast(android.content.Intent(intent).setPackage(pkg)) } }
  }

  /** Tasker, MacroDroid, Automate (declared under <queries> in the manifest). */
  val STATUS_RECEIVERS = listOf("net.dinglisch.android.taskerm", "com.arlosoft.macrodroid", "com.llamalab.automate")

  /**
   * Plans the next background read for [EvtfSettings.statusMode] (none for battery saver or the demo). Each read
   * plans the following one, so intervals below WorkManager's 15-minute minimum work too.
   */
  fun sync(context: Context, settings: EvtfSettings, policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
    val wm = WorkManager.getInstance(context)
    wm.cancelUniqueWork(OLD_WORK_NAME)
    val minutes = minutesFor(settings)
    if (minutes == null) {
      wm.cancelUniqueWork(WORK_NAME)
      return
    }
    schedule(context, minutes, policy)
  }

  /**
   * Brings proximity unlock and the background reads in line with the stored settings. For entry points that
   * change settings outside the app screens (shortcut / Tasker switching EV Trigger Flows on or off).
   */
  suspend fun syncAll(context: Context) {
    val store = EvtfStore.get(context)
    val settings = store.settings.first()
    sync(context, settings, ExistingWorkPolicy.KEEP)
    val vehicles = store.vehicles.first()
    val id = store.selectedVehicleId.first()
    de.juliandigitalproducts.evtriggerflows.proximity.ProximityService.sync(context, settings, VehicleSelection.selected(vehicles, id))
  }

  /** Minutes until the next read, or null when nothing reads in the background. */
  fun minutesFor(settings: EvtfSettings): Int? {
    if (settings.demoMode || !settings.experimentalBle || !settings.active) return null
    return when (settings.statusMode) {
      StatusMode.BATTERY_SAVER -> null
      StatusMode.SMART -> settings.smartMinutes.coerceIn(5, 180)
      StatusMode.INTERVAL -> settings.intervalMinutes.coerceIn(5, 180)
    }
  }

  fun schedule(context: Context, minutes: Int, policy: ExistingWorkPolicy) {
    val request = OneTimeWorkRequestBuilder<StatusPollWorker>().setInitialDelay(minutes.toLong(), TimeUnit.MINUTES).build()
    WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
  }

  /**
   * Whether a planned read should run now: interval always; smart only while the phone is in use and the car was
   * plugged in at the last reading.
   */
  suspend fun shouldReadNow(context: Context, settings: EvtfSettings): Boolean = when (settings.statusMode) {
    StatusMode.INTERVAL -> true
    StatusMode.SMART -> {
      val power = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
      val store = EvtfStore.get(context)
      val vehicles = store.vehicles.first()
      val id = store.selectedVehicleId.first()
      val vehicle = VehicleSelection.selected(vehicles, id)
      val last = vehicle?.let { store.snapshot(it.id).first() }
      power.isInteractive && (last?.pluggedIn == true || last?.charging == true)
    }
    StatusMode.BATTERY_SAVER -> false
  }
}
