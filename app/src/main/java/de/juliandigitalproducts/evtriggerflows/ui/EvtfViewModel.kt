package de.juliandigitalproducts.evtriggerflows.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.SettingsBackup
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.core.VehicleSnapshot
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.shortcut.ShortcutSync
import de.juliandigitalproducts.evtriggerflows.status.StatusPoller
import de.juliandigitalproducts.evtriggerflows.wear.WearPush
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import de.juliandigitalproducts.evtriggerflows.widget.ActionsWidget
import de.juliandigitalproducts.evtriggerflows.widget.StatusWidget
import java.util.UUID
import de.juliandigitalproducts.evtriggerflows.core.VehicleSelection

data class EvtfUiState(
  val settings: EvtfSettings = EvtfSettings(),
  val vehicles: List<Vehicle> = emptyList(),
  val selected: Vehicle? = null,
  val snapshot: VehicleSnapshot? = null,
  /** Demo mode: the settings as stored ([settings] then shows Bluetooth as on). */
  val stored: EvtfSettings? = null,
  /** False until the stored settings have been read (the start tab depends on them). */
  val loaded: Boolean = false,
)

data class ActivationFx(val id: Long, val success: Boolean, val bearing: Float?)

@OptIn(ExperimentalCoroutinesApi::class)
class EvtfViewModel(app: Application) : AndroidViewModel(app) {
  private val store = EvtfStore.get(app)

  private val selectedVehicle = combine(
    store.vehicles,
    store.selectedVehicleId,
  ) { vehicles, selectedId ->
    VehicleSelection.selected(vehicles, selectedId)
  }

  val state = combine(
    store.settings,
    store.vehicles,
    selectedVehicle,
    selectedVehicle.flatMapLatest { v -> if (v == null) flowOf(null) else store.snapshot(v.id) },
  ) { settings, vehicles, selected, snapshot ->
    EvtfUiState(settings, vehicles, selected, snapshot, loaded = true)
  }.flatMapLatest { ui ->
    // Demo mode: a made-up car that is "connected" (no Bluetooth needed) with its own status.
    if (!ui.settings.demoMode) {
      flowOf(ui)
    } else {
      store.snapshot(de.juliandigitalproducts.evtriggerflows.core.DemoCar.VEHICLE_ID).map { demo ->
        ui.copy(
          settings = ui.settings.copy(experimentalBle = true),
          stored = ui.settings,
          selected = de.juliandigitalproducts.evtriggerflows.core.DemoCar.vehicle,
          snapshot = demo ?: de.juliandigitalproducts.evtriggerflows.core.DemoCar.start(System.currentTimeMillis()),
        )
      }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EvtfUiState())

  private val _refreshing = MutableStateFlow(false)
  val refreshing = _refreshing.asStateFlow()

  private val _connecting = MutableStateFlow(false)
  val connecting = _connecting.asStateFlow()
  private val _fx = MutableStateFlow<ActivationFx?>(null)
  val fx = _fx.asStateFlow()

  fun setConnecting(value: Boolean) { _connecting.value = value }
  fun playFx(success: Boolean = true, bearing: Float? = null) {
    _fx.value = ActivationFx(System.nanoTime(), success, bearing)
  }
  private val _carFx = MutableStateFlow(de.juliandigitalproducts.evtriggerflows.ui.components.car.CarFxState())
  /** Doors, lids, lights … the car drawing animates after an action reached the car. */
  val carFx = _carFx.asStateFlow()

  fun onCarAction(action: EvtfAction) {
    _carFx.value = _carFx.value.with(action, System.currentTimeMillis())
  }

  /** Puts the drawing back as it was (after the animation demo). */
  fun restoreCarFx(fx: de.juliandigitalproducts.evtriggerflows.ui.components.car.CarFxState) {
    _carFx.value = fx
  }

  fun markOnboarded() = viewModelScope.launch { store.updateSettings { it.copy(onboarded = true) } }

  fun recordCarLocation() = viewModelScope.launch {
    val loc = de.juliandigitalproducts.evtriggerflows.geo.Geo.lastLocation(getApplication()) ?: return@launch
    store.updateSettings {
      it.copy(carLat = loc.latitude, carLng = loc.longitude, carLocAt = System.currentTimeMillis())
    }
  }

  init {
    viewModelScope.launch {
      val s = store.settings.first()
      // KEEP: opening the app must not push an already planned background read further away.
      StatusPoller.sync(getApplication(), s, androidx.work.ExistingWorkPolicy.KEEP)
      de.juliandigitalproducts.evtriggerflows.proximity.ProximityService.sync(getApplication(), s, currentVehicle())
    }
    pushWearConfig()
  }

  private fun effectiveWearActions(s: EvtfSettings): List<EvtfAction> {
    val resolved = s.wearActionIds.mapNotNull { EvtfAction.fromId(it) }.filter { it.enabled && !it.needsValue }
    return resolved.ifEmpty {
      EvtfAction.entries.filter { it.category == EvtfCategory.FUNCTION_B && it.enabled && !it.beta && !it.needsValue }
    }
  }

  private suspend fun currentVehicle(): Vehicle? {
    val vehicles = store.vehicles.first()
    val selectedId = store.selectedVehicleId.first()
    return VehicleSelection.selected(vehicles, selectedId)
  }

  /** Push the watch action list plus the selected vehicle's VIN/name, so the watch needs no VIN entry. */
  private fun pushWearConfig(actions: List<EvtfAction>? = null) = viewModelScope.launch {
    val settings = store.settings.first()
    val resolved = actions ?: effectiveWearActions(settings)
    val v = currentVehicle()
    val complications = settings.wearComplicationIds.map { id -> EvtfAction.fromId(id)?.takeIf { it.enabled && !it.needsValue } ?: EvtfAction.LOCK }
    WearPush.pushConfig(getApplication(), resolved, v?.vin ?: "", v?.name ?: "", settings.wearGrid, complications)
  }

  fun updateSettings(transform: (EvtfSettings) -> EvtfSettings) = viewModelScope.launch {
    val before = store.settings.first()
    store.updateSettings(transform)
    val after = store.settings.first()
    if (before.wearGrid != after.wearGrid || before.wearComplicationIds != after.wearComplicationIds) pushWearConfig()
    de.juliandigitalproducts.evtriggerflows.proximity.ProximityService.sync(getApplication(), after, currentVehicle())
    ShortcutSync.refresh(getApplication())
    // Only re-plan when the read interval changed: REPLACE restarts the countdown on every settings write.
    if (StatusPoller.minutesFor(before) != StatusPoller.minutesFor(after)) StatusPoller.sync(getApplication(), after)
    runBestEffort("refresh widgets") {
      ActionsWidget().updateAll(getApplication())
      StatusWidget().updateAll(getApplication())
      de.juliandigitalproducts.evtriggerflows.widget.CarFinderWidget().updateAll(getApplication())
    }
  }

  /** Reads the car status over BLE; [onDone] gets false if it couldn't be read (details in the BLE log). */
  fun refreshStatus(wake: Boolean = true, onDone: (Boolean) -> Unit = {}) = viewModelScope.launch {
    if (_refreshing.value) return@launch
    _refreshing.value = true
    val snap = runCatching {
      kotlinx.coroutines.withContext(Dispatchers.IO) { StatusPoller.pollNow(getApplication(), wake = wake) }
    }.getOrNull()
    if (snap != null) runBestEffort("refresh status widget") { StatusWidget().updateAll(getApplication()) }
    _refreshing.value = false
    onDone(snap != null)
  }

  /** Renews the automation token and re-issues shortcuts / widgets so EV Trigger Flows's own triggers keep working. */
  fun rotateTriggerToken(onDone: () -> Unit = {}) = viewModelScope.launch {
    store.rotateTriggerToken()
    // Requests queued with the old token's trust must not run any more.
    androidx.work.WorkManager.getInstance(getApplication()).cancelAllWorkByTag(de.juliandigitalproducts.evtriggerflows.automation.ActionLauncher.WORK_TAG)
    ShortcutSync.refresh(getApplication())
    runBestEffort("refresh actions widget") { ActionsWidget().updateAll(getApplication()) }
    onDone()
  }

  /** Grants for other apps (code review E1). */
  val grants = store.grants

  fun revokeGrant(id: String) = viewModelScope.launch {
    store.revokeGrant(id)
    // Requests queued under that grant's trust must not run any more.
    androidx.work.WorkManager.getInstance(getApplication()).cancelAllWorkByTag(de.juliandigitalproducts.evtriggerflows.automation.ActionLauncher.WORK_TAG)
  }

  /** Invalidates every NFC tag written so far. */
  fun rotateNfcToken() = viewModelScope.launch {
    store.rotateNfcToken()
    androidx.work.WorkManager.getInstance(getApplication()).cancelAllWorkByTag(de.juliandigitalproducts.evtriggerflows.automation.ActionLauncher.WORK_TAG)
  }

  private val _pairState = MutableStateFlow<PairUiState>(PairUiState.Idle)
  /** Progress of the pairing assistant. */
  val pairState = _pairState.asStateFlow()

  fun pairKey(vin: String) = viewModelScope.launch {
    if (_pairState.value is PairUiState.Running || _probing.value) return@launch
    _pairState.value = PairUiState.Running(de.juliandigitalproducts.evtriggerflows.core.ble.PairStep.SEARCHING)
    var reached: de.juliandigitalproducts.evtriggerflows.core.ble.PairStep? = null
    val result = kotlinx.coroutines.withContext(Dispatchers.IO) {
      de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.pairKey(getApplication(), vin) { step ->
        reached = step
        _pairState.value = PairUiState.Running(step)
      }
    }
    _pairState.value = PairUiState.Finished(result, reached)
  }

  private val _probe = MutableStateFlow<de.juliandigitalproducts.evtriggerflows.core.ble.ProbeResult?>(null)
  private val _probing = MutableStateFlow(false)
  /** Result of the last connection test (null: none yet). */
  val probe = _probe.asStateFlow()
  val probing = _probing.asStateFlow()

  fun probeVehicle(vin: String) = viewModelScope.launch {
    if (_probing.value || _pairState.value is PairUiState.Running) return@launch
    _probing.value = true
    _probe.value = kotlinx.coroutines.withContext(Dispatchers.IO) {
      de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.probe(getApplication(), vin)
    }
    _probing.value = false
  }

  fun resetPairing() {
    if (_pairState.value !is PairUiState.Running) _pairState.value = PairUiState.Idle
  }

  fun saveVehicle(vehicle: Vehicle) = viewModelScope.launch {
    val current = store.vehicles.first()
    val merged = current.filter { it.id != vehicle.id } + vehicle
    store.saveVehicles(merged)
    if (current.none { it.id == vehicle.id }) store.selectVehicle(vehicle.id)
    pushWearConfig()
    de.juliandigitalproducts.evtriggerflows.proximity.ProximityService.sync(getApplication(), store.settings.first(), currentVehicle())
  }

  fun addVehicle(name: String, vin: String, home: String, work: String, bodyStyle: String = "") =
    saveVehicle(Vehicle(UUID.randomUUID().toString(), name, vin, home, work, bodyStyle))

  /**
   * Removes a vehicle and everything EV Trigger Flows kept about it: last status, the remembered BLE address, the "paired"
   * mark and the pinned car key. Per-VIN data is only removed when no other entry uses the same VIN.
   */
  fun deleteVehicle(id: String) = viewModelScope.launch {
    val all = store.vehicles.first()
    val target = all.firstOrNull { it.id == id }
    val remaining = all.filter { it.id != id }
    store.saveVehicles(remaining)
    store.selectVehicle(remaining.firstOrNull()?.id)
    store.deleteSnapshot(id)
    val vin = target?.vin?.let { de.juliandigitalproducts.evtriggerflows.core.Vin.normalize(it) }
    if (!vin.isNullOrBlank() && remaining.none { de.juliandigitalproducts.evtriggerflows.core.Vin.normalize(it.vin) == vin }) {
      val app = getApplication<android.app.Application>()
      de.juliandigitalproducts.evtriggerflows.core.ble.BleTransport.forget(app, de.juliandigitalproducts.evtriggerflows.core.Vin.bleLocalName(vin))
      de.juliandigitalproducts.evtriggerflows.core.ble.PairedKeys.set(app, vin, paired = false)
      de.juliandigitalproducts.evtriggerflows.core.ble.TofuPinning.unpin(vin)
    }
    pushWearConfig()
    de.juliandigitalproducts.evtriggerflows.proximity.ProximityService.sync(getApplication(), store.settings.first(), currentVehicle())
  }

  fun selectVehicle(id: String) = viewModelScope.launch {
    store.selectVehicle(id)
    pushWearConfig()
    // The service follows the selection while it runs, but must be started when the new car is the first valid one.
    de.juliandigitalproducts.evtriggerflows.proximity.ProximityService.sync(getApplication(), store.settings.first(), currentVehicle())
  }

  /** Sends menu and selected car to the watch again (e.g. from the watch-pairing assistant). */
  fun resyncWear() {
    pushWearConfig()
  }

  fun setWearActions(actions: List<EvtfAction>) {
    updateSettings { it.copy(wearActionIds = actions.map { a -> a.id }) }
    pushWearConfig(actions.filter { !it.needsValue }.ifEmpty {
      EvtfAction.entries.filter { it.category == EvtfCategory.FUNCTION_B && it.enabled && !it.beta && !it.needsValue }
    })
  }

  /** Stores the favourites' tile order (action and multi-tile ids). */
  fun setFavoriteTiles(keys: List<String>) = updateSettings { it.copy(homeActionIds = keys) }

  /** Stores the vehicle tab's tile order (action and multi-tile ids). */
  fun setVehicleTiles(keys: List<String>) = updateSettings { it.copy(vehicleActionIds = keys) }

  fun toggleFavoriteTile(key: String) = updateSettings { s ->
    val current = s.homeActionIds.ifEmpty { de.juliandigitalproducts.evtriggerflows.ui.tiles.TileCatalog.favoriteDefaults }
    s.copy(homeActionIds = de.juliandigitalproducts.evtriggerflows.ui.tiles.TileCatalog.toggle(current, key))
  }

  /** Turns the demo mode on (always from the same start: 50 %, charging) or off. */
  fun setDemoMode(on: Boolean) = viewModelScope.launch {
    if (on) store.saveSnapshot(de.juliandigitalproducts.evtriggerflows.core.DemoCar.VEHICLE_ID, de.juliandigitalproducts.evtriggerflows.core.DemoCar.start(System.currentTimeMillis()))
    store.updateSettings { it.copy(demoMode = on) }
    StatusPoller.sync(getApplication(), store.settings.first())
    runBestEffort("refresh status widget") { StatusWidget().updateAll(getApplication()) }
  }

  /** Only the tab is stored: no shortcut, widget, watch or background-read refresh on every tab switch. */
  fun rememberTab(route: String) = viewModelScope.launch {
    // Read and write in one transaction: two quick tab switches must not finish in the wrong order.
    store.updateSettings { if (it.lastTab == route) it else it.copy(lastTab = route) }
  }

  suspend fun exportBackup(appVersion: String): String {
    val settings = store.settings.first()
    val vehicles = store.vehicles.first()
    val selectedId = store.selectedVehicleId.first()
    return SettingsBackup.export(settings, vehicles, selectedId, System.currentTimeMillis(), appVersion)
  }

  suspend fun previewBackup(bytes: ByteArray, sdkInt: Int): SettingsBackup.Outcome {
    val settings = store.settings.first()
    val vehicles = store.vehicles.first()
    val selectedId = store.selectedVehicleId.first()
    return SettingsBackup.plan(bytes, settings, vehicles, selectedId, sdkInt)
  }

  /** Validates again inside the single store edit, then refreshes shortcuts, widgets and the watch. */
  fun commitBackup(bytes: ByteArray, sdkInt: Int, onDone: (BackupCommit) -> Unit) = viewModelScope.launch {
    val wrote = try {
      store.importLayout { settings, vehicles, selectedId ->
        when (val outcome = runCatching {
          SettingsBackup.plan(bytes, settings, vehicles, selectedId, sdkInt)
        }.getOrNull()) {
          is SettingsBackup.Outcome.Ready -> outcome.write
          else -> null
        }
      }
    } catch (_: Throwable) {
      false
    }
    if (!wrote) {
      onDone(BackupCommit.REJECTED)
      return@launch
    }
    var sideFailed = false
    try {
      ShortcutSync.refresh(getApplication())
    } catch (_: Throwable) {
      sideFailed = true
    }
    try {
      ActionsWidget().updateAll(getApplication())
      StatusWidget().updateAll(getApplication())
      de.juliandigitalproducts.evtriggerflows.widget.CarFinderWidget().updateAll(getApplication())
    } catch (_: Throwable) {
      sideFailed = true
    }
    // Launches its own coroutine: a failure there cannot be caught here.
    pushWearConfig()
    // Vehicles and selection may have changed: start or re-target proximity unlock and the background reads.
    runCatching { StatusPoller.syncAll(getApplication()) }.onFailure { sideFailed = true }
    onDone(if (sideFailed) BackupCommit.IMPORTED_PARTIAL else BackupCommit.IMPORTED)
  }
}

enum class BackupCommit { REJECTED, IMPORTED, IMPORTED_PARTIAL }

sealed interface PairUiState {
  data object Idle : PairUiState
  data class Running(val step: de.juliandigitalproducts.evtriggerflows.core.ble.PairStep) : PairUiState
  /** [reached] is the last step that started (null: stopped before searching, e.g. Bluetooth off). */
  data class Finished(val result: de.juliandigitalproducts.evtriggerflows.core.ble.PairResult, val reached: de.juliandigitalproducts.evtriggerflows.core.ble.PairStep?) : PairUiState
}
