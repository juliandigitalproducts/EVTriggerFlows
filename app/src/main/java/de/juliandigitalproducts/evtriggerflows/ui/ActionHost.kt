package de.juliandigitalproducts.evtriggerflows.ui

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.action.ActionExecutor
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.core.ActionPolicy
import de.juliandigitalproducts.evtriggerflows.core.Availability
import de.juliandigitalproducts.evtriggerflows.core.Unavailable
import de.juliandigitalproducts.evtriggerflows.core.ble.BleTransport
import de.juliandigitalproducts.evtriggerflows.action.CommandDispatcher
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.geo.Geo
import de.juliandigitalproducts.evtriggerflows.geo.rememberDeviceHeading
import de.juliandigitalproducts.evtriggerflows.ui.screens.ValueInputDialog

/**
 * Starts actions from the UI: `run(action)` (asks for a value if needed) or [withValue] (sliders, levels).
 * [explainBlocked] tells why greyed BLE tiles can't run right now (snackbar with a way to fix it).
 */
class ActionRun(
  private val run: (EvtfAction) -> Unit,
  val withValue: (EvtfAction, Int) -> Unit,
  val explainBlocked: () -> Unit = {},
) {
  operator fun invoke(action: EvtfAction) = run(action)
}

/**
 * Hosts the full action-run flow (permissions, confirm, biometric, connection + activation FX)
 * for both Basic and BLE actions, and hands an [ActionRun] to [content].
 */
@Composable
fun ActionHost(
  vm: EvtfViewModel,
  state: EvtfUiState,
  onAddVehicle: () -> Unit = {},
  /** Opens Settings → Addresses (the one place for navigation addresses, U-b). */
  onAddAddress: () -> Unit = {},
  content: @Composable (run: ActionRun) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val heading by rememberDeviceHeading(enabled = state.settings.directionFx)

  var pendingAction by remember { mutableStateOf<EvtfAction?>(null) }
  var pendingValue by remember { mutableStateOf<String?>(null) }
  var pendingSource by remember { mutableStateOf<TriggerSource?>(null) }
  var confirmAction by remember { mutableStateOf<EvtfAction?>(null) }
  var valueAction by remember { mutableStateOf<EvtfAction?>(null) }
  val snackbars = remember { SnackbarHostState() }
  val texts = UnavailableTexts(
    bleFeatures = stringResource(R.string.tile_blocked_ble_features),
    bluetooth = stringResource(R.string.tile_blocked_bluetooth),
    noVehicle = stringResource(R.string.tile_blocked_no_vehicle),
    outOfRange = stringResource(R.string.tile_blocked_not_reachable),
    turnOn = stringResource(R.string.turn_on),
    addVehicle = stringResource(R.string.vehicle_add),
    addressMissing = stringResource(R.string.address_missing),
    addAddress = stringResource(R.string.address_add),
  )

  /** One snackbar at a time: a new reason replaces the old one. */
  fun snack(text: String, action: String?, onAction: () -> Unit = {}) {
    scope.launch {
      snackbars.currentSnackbarData?.dismiss()
      // With an action ("Turn on", "Add address" …) the user needs time to reach the button.
      val duration = if (action != null) SnackbarDuration.Long else SnackbarDuration.Short
      if (snackbars.showSnackbar(text, action, withDismissAction = action != null, duration = duration) == SnackbarResult.ActionPerformed) onAction()
    }
  }

  fun explain(reason: Unavailable) = when (reason) {
    Unavailable.BLE_FEATURES_OFF -> snack(texts.bleFeatures, texts.turnOn) { vm.updateSettings { it.copy(experimentalBle = true) } }
    Unavailable.BLUETOOTH_OFF -> snack(texts.bluetooth, texts.turnOn) {
      runBestEffort("open Bluetooth settings") { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
    }
    Unavailable.NO_VEHICLE -> snack(texts.noVehicle, texts.addVehicle, onAction = onAddVehicle)
    Unavailable.OUT_OF_RANGE -> snack(texts.outOfRange, null)
  }

  /** Why a BLE action can't run now; the adapter is only asked here (on tap), not on every recomposition. */
  fun blocked(action: EvtfAction): Unavailable? = Availability.check(
    action,
    state.settings,
    hasVehicle = state.selected != null,
    bluetoothOn = !ActionPolicy.needsBluetooth(action, state.settings) || BleTransport.isBluetoothOn(context),
  )

  fun launchCommand(action: EvtfAction, value: String?, source: TriggerSource = TriggerSource.IN_APP) {
    scope.launch {
      val isBle = action.category == EvtfCategory.FUNCTION_A
      if (isBle) vm.setConnecting(true)
      val result = CommandDispatcher.run(context, action, state.selected, state.settings, value, source)
      if (isBle) vm.setConnecting(false)
      val success = result is CommandResult.Success
      if (result is CommandResult.Failure && source == TriggerSource.IN_APP) {
        Availability.fromFailure(result)?.let(::explain)
        if (result.reason == ActionExecutor.REASON_ADDRESS_MISSING) snack(texts.addressMissing, texts.addAddress, onAction = onAddAddress)
      }
      if (success && isBle) {
        vm.recordCarLocation()
        vm.onCarAction(action)
      }
      vm.playFx(success, Geo.screenBearingToCar(context, state.settings, heading))
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { result ->
    // Location is optional (finding the car without the Tesla app connected); Bluetooth is required.
    val granted = de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.hasBlePermission(context)
    val action = pendingAction
    val value = pendingValue
    val source = pendingSource ?: TriggerSource.IN_APP
    pendingAction = null
    pendingValue = null
    pendingSource = null
    if (granted && action != null) launchCommand(action, value, source)
  }

  fun runWithPermissions(action: EvtfAction, value: String?, source: TriggerSource = TriggerSource.IN_APP) {
    // The demo needs no Bluetooth.
    if (ActionPolicy.needsBluetooth(action, state.settings)) {
      val perms = de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.BLE_PERMISSIONS
      val missing = perms.any { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
      if (missing) {
        pendingAction = action
        pendingValue = value
        pendingSource = source
        permissionLauncher.launch(perms)
        return
      }
    }
    launchCommand(action, value, source)
  }

  fun secure(action: EvtfAction, value: String?) {
    val activity = context as? FragmentActivity
    val critical = action in CommandDispatcher.criticalActions
    if ((state.settings.biometricLock && critical || action == EvtfAction.REMOTE_DRIVE) && activity != null) {
      BiometricGate.authenticate(
        activity,
        activity.getString(ActionInfo.labelRes(action)),
        onSuccess = {
          runWithPermissions(action, value, if (action == EvtfAction.REMOTE_DRIVE) TriggerSource.CONFIRMED else TriggerSource.IN_APP)
        },
        onFailure = {},
      )
    } else {
      runWithPermissions(action, value)
    }
  }

  fun ready(action: EvtfAction): Boolean {
    val reason = blocked(action) ?: return true
    explain(reason)
    return false
  }

  fun triggerValue(action: EvtfAction, value: Int) {
    if (ready(action)) secure(action, value.toString())
  }

  fun trigger(action: EvtfAction) {
    if (!ready(action)) return
    when {
      action.needsValue -> valueAction = action
      action in CommandDispatcher.criticalActions && state.settings.confirmCritical -> confirmAction = action
      else -> secure(action, null)
    }
  }

  Box(Modifier.fillMaxSize()) {
    content(
      ActionRun(
        { trigger(it) },
        { a, v -> triggerValue(a, v) },
        explainBlocked = { blocked(EvtfAction.LOCK)?.let(::explain) },
      ),
    )
    SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().testTag(TAG_ACTION_SNACKBAR))
  }

  valueAction?.let { action ->
    ValueInputDialog(
      action = action,
      onConfirm = { v -> valueAction = null; secure(action, v) },
      onDismiss = { valueAction = null },
    )
  }

  confirmAction?.let { action ->
    AlertDialog(
      onDismissRequest = { confirmAction = null },
      title = { Text(stringResource(ActionInfo.labelRes(action))) },
      text = { Text(stringResource(R.string.confirm_critical_message)) },
      confirmButton = {
        TextButton(onClick = { confirmAction = null; secure(action, null) }) { Text(stringResource(R.string.ok)) }
      },
      dismissButton = {
        TextButton(onClick = { confirmAction = null }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }
}

/** Texts read once per composition, so the snackbar coroutine needs no Context lookups. */
private class UnavailableTexts(
  val bleFeatures: String,
  val bluetooth: String,
  val noVehicle: String,
  val outOfRange: String,
  val turnOn: String,
  val addVehicle: String,
  val addressMissing: String,
  val addAddress: String,
)

const val TAG_ACTION_SNACKBAR = "action_snackbar"
