package de.juliandigitalproducts.evtriggerflows.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.testTag
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import de.juliandigitalproducts.evtriggerflows.ui.DeniedAction
import kotlinx.coroutines.launch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.StatusIntervals
import de.juliandigitalproducts.evtriggerflows.core.StatusMode
import de.juliandigitalproducts.evtriggerflows.geo.Geo
import de.juliandigitalproducts.evtriggerflows.ui.EvtfUiState
import de.juliandigitalproducts.evtriggerflows.ui.EvtfViewModel
import de.juliandigitalproducts.evtriggerflows.ui.PermissionState

/** Behaviour, status reading, Bluetooth & NFC and unlocking when approaching. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BehaviorScreen(vm: EvtfViewModel, state: EvtfUiState, onBack: () -> Unit, onKeyCard: () -> Unit) {
  // The stored settings, not the demo's (which shows Bluetooth as on).
  val s = state.stored ?: state.settings
  val context = LocalContext.current
  val locationLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { result ->
    if (result.values.any { it }) vm.updateSettings { it.copy(directionFx = true) }
  }
  val scope = rememberCoroutineScope()
  val snackbars = remember { SnackbarHostState() }
  // U10: a short explanation before Android's dialog, and after a denial the reason plus a way out.
  var proximitySheet by rememberSaveable { mutableStateOf(false) }
  var locationDenied by rememberSaveable { mutableStateOf(false) }
  val deniedText = stringResource(R.string.proximity_denied)
  val bluetoothDeniedText = stringResource(R.string.fail_permission)
  val retryText = stringResource(R.string.retry)
  val settingsText = stringResource(R.string.settings_short)
  val blePermissions = de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.BLE_PERMISSIONS
  lateinit var askProximity: () -> Unit
  val proximityLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { result ->
    if (result.values.all { it }) {
      locationDenied = false
      vm.updateSettings { it.copy(proximityUnlock = true) }
      return@rememberLauncherForActivityResult
    }
    // The switch stays off. Say why and offer "try again" or, after "don't ask again", the app's settings page.
    // The answer follows the permission the text is about: location first, then Nearby devices (U10-a).
    val denial = PermissionState.proximityDenial(PermissionState.missing(context, blePermissions)) ?: return@rememberLauncherForActivityResult
    locationDenied = denial.locationMissing
    val next = PermissionState.afterDenial(context, denial.permission)
    scope.launch {
      snackbars.currentSnackbarData?.dismiss()
      val answer = snackbars.showSnackbar(
        if (denial.locationMissing) deniedText else bluetoothDeniedText,
        actionLabel = if (next == DeniedAction.RETRY) retryText else settingsText,
        withDismissAction = true,
        duration = SnackbarDuration.Long,
      )
      if (answer == SnackbarResult.ActionPerformed) {
        if (next == DeniedAction.RETRY) askProximity() else runBestEffort("open permission settings") { context.startActivity(PermissionState.appSettingsIntent(context)) }
      }
    }
  }
  askProximity = { proximityLauncher.launch(blePermissions) }
  var backgroundLocation by remember { mutableStateOf(PermissionState.hasBackgroundLocation(context)) }
  // Re-check when the screen comes back from the app's settings page, where "Allow all the time" is granted (E2).
  LifecycleResumeEffect(Unit) {
    backgroundLocation = PermissionState.hasBackgroundLocation(context)
    if (PermissionState.hasLocation(context)) locationDenied = false
    onPauseOrDispose { }
  }
  val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    backgroundLocation = granted
    // Android 11+ only offers "Allow all the time" in the app's settings page.
    if (!granted) runBestEffort("open app settings") {
      context.startActivity(
        android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
          .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
      )
    }
  }
  Scaffold(
    snackbarHost = { SnackbarHost(snackbars) },
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_behavior_page)) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } },
      )
    },
  ) { padding ->
    Column(
      Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SectionTitle(stringResource(R.string.section_behavior))
      SwitchRow(stringResource(R.string.settings_confirm), stringResource(R.string.settings_confirm_desc), s.confirmCritical) {
        vm.updateSettings { it.copy(confirmCritical = it.confirmCritical.not()) }
      }
      SwitchRow(stringResource(R.string.settings_haptics), null, s.haptics) {
        vm.updateSettings { it.copy(haptics = it.haptics.not()) }
      }
      SwitchRow(stringResource(R.string.settings_biometric), stringResource(R.string.settings_biometric_desc), s.biometricLock) {
        vm.updateSettings { it.copy(biometricLock = it.biometricLock.not()) }
      }
      SwitchRow(stringResource(R.string.settings_direction_fx), stringResource(R.string.settings_direction_fx_desc), s.directionFx) {
        if (s.directionFx) {
          vm.updateSettings { it.copy(directionFx = false) }
        } else if (Geo.hasLocationPermission(context)) {
          vm.updateSettings { it.copy(directionFx = true) }
        } else {
          locationLauncher.launch(
            arrayOf(
              android.Manifest.permission.ACCESS_FINE_LOCATION,
              android.Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
          )
        }
      }

      HorizontalDivider()
      SectionTitle(stringResource(R.string.section_status))
      Column {
        StatusMode.entries.forEach { mode ->
          Row(
            Modifier.fillMaxWidth().selectable(s.statusMode == mode) { vm.updateSettings { it.copy(statusMode = mode) } }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(selected = s.statusMode == mode, onClick = null)
            Column(Modifier.padding(start = 10.dp)) {
              Text(
                stringResource(
                  when (mode) {
                    StatusMode.BATTERY_SAVER -> R.string.status_mode_saver
                    StatusMode.SMART -> R.string.status_mode_smart
                    StatusMode.INTERVAL -> R.string.status_mode_interval
                  },
                ),
                style = MaterialTheme.typography.bodyLarge,
              )
              Text(
                stringResource(
                  when (mode) {
                    StatusMode.BATTERY_SAVER -> R.string.status_mode_saver_desc
                    StatusMode.SMART -> R.string.status_mode_smart_desc
                    StatusMode.INTERVAL -> R.string.status_mode_interval_desc
                  },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
      if (s.statusMode != StatusMode.BATTERY_SAVER) {
        val smart = s.statusMode == StatusMode.SMART
        val current = if (smart) s.smartMinutes else s.intervalMinutes
        var index by remember(current, smart) { mutableFloatStateOf(StatusIntervals.indexOf(current).toFloat()) }
        val minutes = StatusIntervals.steps[index.toInt().coerceIn(0, StatusIntervals.steps.lastIndex)]
        Text(stringResource(R.string.status_every, formatInterval(minutes)), style = MaterialTheme.typography.titleSmall)
        Slider(
          value = index,
          valueRange = 0f..StatusIntervals.steps.lastIndex.toFloat(),
          steps = StatusIntervals.steps.size - 2,
          onValueChange = { index = it },
          onValueChangeFinished = {
            vm.updateSettings { st -> if (smart) st.copy(smartMinutes = minutes) else st.copy(intervalMinutes = minutes) }
          },
        )
      }
      Text(stringResource(R.string.status_never_wakes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

      HorizontalDivider()
      SectionTitle(stringResource(R.string.section_experimental))
      SwitchRow(stringResource(R.string.settings_experimental_ble), stringResource(R.string.settings_experimental_ble_desc), s.experimentalBle) {
        vm.updateSettings { it.copy(experimentalBle = it.experimentalBle.not()) }
      }
      SwitchRow(stringResource(R.string.nfc_keycard), stringResource(R.string.nfc_keycard_desc), s.nfcKeyCard) {
        vm.updateSettings { it.copy(nfcKeyCard = it.nfcKeyCard.not()) }
      }
      LinkRow(stringResource(R.string.keycard_title), Icons.Filled.CreditCard, onKeyCard)
      if (s.nfcKeyCard) KeyCardHint()

      HorizontalDivider()
      SectionTitle(stringResource(R.string.section_proximity))
      SwitchRow(stringResource(R.string.settings_proximity), stringResource(R.string.settings_proximity_desc), s.proximityUnlock && s.experimentalBle) {
        when {
          s.proximityUnlock -> vm.updateSettings { it.copy(proximityUnlock = false) }
          !s.experimentalBle -> android.widget.Toast.makeText(context, R.string.proximity_needs_ble, android.widget.Toast.LENGTH_LONG).show()
          // Bluetooth scanning and location (Android only reports the car's advertisement with location access).
          blePermissions.any {
            androidx.core.content.ContextCompat.checkSelfPermission(context, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
          } -> proximitySheet = true
          else -> vm.updateSettings { it.copy(proximityUnlock = true) }
        }
      }
      if (locationDenied && !s.proximityUnlock) {
        Text(
          stringResource(R.string.proximity_location_missing),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag(TAG_PROXIMITY_LOCATION_MISSING),
        )
      }
      if (s.proximityUnlock && s.experimentalBle) {
        var meters by remember(s.proximityMeters) { mutableFloatStateOf(s.proximityMeters.coerceIn(2, 20).toFloat()) }
        Text(stringResource(R.string.settings_proximity_meters, meters.toInt()), style = MaterialTheme.typography.titleSmall)
        Slider(
          value = meters,
          valueRange = 2f..20f,
          steps = 17,
          onValueChange = { meters = it },
          onValueChangeFinished = { vm.updateSettings { it.copy(proximityMeters = meters.toInt()) } },
        )
        SwitchRow(stringResource(R.string.settings_proximity_locked), stringResource(R.string.settings_proximity_locked_desc), s.proximityWhenLocked) {
          vm.updateSettings { it.copy(proximityWhenLocked = it.proximityWhenLocked.not()) }
        }
        Text(stringResource(R.string.settings_proximity_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Without "Allow all the time" Android hides the car while EV Trigger Flows runs in the background (e.g. after a restart).
        // Google Play build: no background location at all (Play policy), so say plainly that it only works while open.
        if (de.juliandigitalproducts.evtriggerflows.BuildConfig.PLAY_STORE) {
          Text(stringResource(R.string.proximity_play_foreground_only), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (!backgroundLocation) {
          Text(stringResource(R.string.proximity_background_location), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          androidx.compose.material3.OutlinedButton(onClick = {
            backgroundLauncher.launch(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
          }) { Text(stringResource(R.string.proximity_background_location_allow)) }
        }
      }

    }
  }
  if (proximitySheet) {
    val missing = PermissionState.missing(context, blePermissions)
    ProximityLocationSheet(
      asksLocation = missing.any(PermissionState::isLocation),
      asksNearby = missing.any(PermissionState::isNearbyDevices),
      onContinue = { proximitySheet = false; askProximity() },
      onDismiss = { proximitySheet = false },
    )
  }
}

/** "45 min", "1 h", "2 h 30 min". */
private fun formatInterval(minutes: Int): String = when {
  minutes < 60 -> "$minutes min"
  minutes % 60 == 0 -> "${minutes / 60} h"
  else -> "${minutes / 60} h ${minutes % 60} min"
}

/**
 * Explains the access before Android asks for it (unlock when walking up): location and, in the same request,
 * "Nearby devices" for Bluetooth, so the second system dialog doesn't come as a surprise (U10-a).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProximityLocationSheet(asksLocation: Boolean, asksNearby: Boolean, onContinue: () -> Unit, onDismiss: () -> Unit) {
  ModalBottomSheet(onDismissRequest = onDismiss, modifier = Modifier.testTag(TAG_PROXIMITY_SHEET)) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        stringResource(if (asksLocation || !asksNearby) R.string.proximity_sheet_title else R.string.proximity_sheet_title_nearby),
        style = MaterialTheme.typography.titleLarge,
      )
      if (asksLocation || !asksNearby) Text(stringResource(R.string.proximity_sheet_text), style = MaterialTheme.typography.bodyMedium)
      if (asksNearby) {
        Text(
          stringResource(if (asksLocation) R.string.proximity_sheet_nearby else R.string.proximity_sheet_nearby_only),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.testTag(TAG_PROXIMITY_NEARBY),
        )
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.not_now)) }
        Button(onClick = onContinue, modifier = Modifier.testTag(TAG_PROXIMITY_CONTINUE)) { Text(stringResource(R.string.action_continue)) }
      }
    }
  }
}

const val TAG_PROXIMITY_SHEET = "proximity_location_sheet"
const val TAG_PROXIMITY_CONTINUE = "proximity_location_continue"
const val TAG_PROXIMITY_NEARBY = "proximity_nearby_devices"
const val TAG_PROXIMITY_LOCATION_MISSING = "proximity_location_missing"
