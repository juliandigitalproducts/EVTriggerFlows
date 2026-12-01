package de.juliandigitalproducts.evtriggerflows.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import de.juliandigitalproducts.evtriggerflows.ui.tiles.MultiTileView
import de.juliandigitalproducts.evtriggerflows.ui.tiles.TileBoard
import de.juliandigitalproducts.evtriggerflows.ui.tiles.TileCatalog
import de.juliandigitalproducts.evtriggerflows.ui.tiles.TilePickerDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.Vin
import de.juliandigitalproducts.evtriggerflows.core.ble.PairedKeys
import de.juliandigitalproducts.evtriggerflows.ui.ActionHost
import de.juliandigitalproducts.evtriggerflows.ui.EvtfUiState
import de.juliandigitalproducts.evtriggerflows.ui.EvtfViewModel
import de.juliandigitalproducts.evtriggerflows.ui.components.VehicleArt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleScreen(
  vm: EvtfViewModel,
  state: EvtfUiState,
  onAddVehicle: () -> Unit = {},
  onAddAddress: () -> Unit = {},
  onPair: () -> Unit = {},
  onFindCar: () -> Unit = {},
  onOpen3d: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snapshot = de.juliandigitalproducts.evtriggerflows.ui.tiles.rememberLiveSnapshot(state.snapshot)
  val experimental = state.settings.experimentalBle
  val refreshing by vm.refreshing.collectAsStateWithLifecycle()
  val pairedVins by remember { PairedKeys.vins(context) }.collectAsStateWithLifecycle()
  val demo = state.settings.demoMode
  val paired = demo || state.selected?.let { Vin.normalize(it.vin) in pairedVins.orEmpty() } == true
  val reportRefresh: (Boolean) -> Unit = { ok ->
    if (!ok) Toast.makeText(context, R.string.status_read_failed, Toast.LENGTH_LONG).show()
  }
  // Read the status when the tab opens (without waking the car; ↻ or pulling down wakes it), except in battery
  // saver mode, which only reads on request. A successful read also records that this phone's key works, which
  // hides the pairing card.
  val autoRead = state.settings.statusMode != de.juliandigitalproducts.evtriggerflows.core.StatusMode.BATTERY_SAVER
  LaunchedEffect(state.selected?.vin, experimental, autoRead) {
    if (experimental && autoRead && state.selected != null && (demo || de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.hasBlePermission(context))) {
      vm.refreshStatus(wake = false)
    }
  }

  val multi = state.settings.multiTiles
  val savedTiles = remember(state.settings.vehicleActionIds, multi) {
    TileCatalog.resolve(state.settings.vehicleActionIds.ifEmpty { TileCatalog.vehicleDefaults }, multi)
      .ifEmpty { TileCatalog.resolve(TileCatalog.vehicleDefaults, multi) }
  }
  val favoriteKeys = state.settings.homeActionIds.ifEmpty { TileCatalog.favoriteDefaults }
  var editMode by remember { mutableStateOf(false) }
  var order by remember { mutableStateOf(savedTiles) }
  val shown = if (editMode) order else savedTiles
  val hidden = TileCatalog.all(multi).filter { t -> shown.none { it.key == t.key } }
  var addDialog by remember { mutableStateOf(false) }
  var titleVehicleMenu by remember { mutableStateOf(false) }
  val blocked = de.juliandigitalproducts.evtriggerflows.core.Availability.check(
    de.juliandigitalproducts.evtriggerflows.core.EvtfAction.LOCK, state.settings, hasVehicle = state.selected != null, bluetoothOn = true,
  )
  val carReady = blocked == null

  ActionHost(vm, state, onAddVehicle = onAddVehicle, onAddAddress = onAddAddress) { run ->
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            if (editMode) {
              Text(stringResource(R.string.edit_layout_title))
            } else if (state.vehicles.size > 1) {
              Box {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.clickable { titleVehicleMenu = true },
                ) {
                  Text(state.selected?.name ?: stringResource(R.string.tab_vehicle))
                  Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.switch_vehicle))
                }
                DropdownMenu(expanded = titleVehicleMenu, onDismissRequest = { titleVehicleMenu = false }) {
                  state.vehicles.forEach { v ->
                    val isSelected = v.id == state.selected?.id
                    DropdownMenuItem(
                      text = { Text(v.name, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                      trailingIcon = if (isSelected) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                      } else null,
                      onClick = {
                        vm.selectVehicle(v.id)
                        titleVehicleMenu = false
                      },
                    )
                  }
                }
              }
            } else {
              Text(state.selected?.name ?: stringResource(R.string.tab_vehicle))
            }
          },
          actions = {
            if (editMode) {
              TextButton(onClick = { vm.setVehicleTiles(order.map { it.key }); editMode = false }) {
                Text(stringResource(R.string.save_layout))
              }
            } else {
              VehicleSelectorAction(
                vehicles = state.vehicles,
                selectedId = state.selected?.id,
                onSelect = { vm.selectVehicle(it) },
              )
              if (experimental) {
                IconButton(onClick = onFindCar) {
                  Icon(Icons.Filled.Explore, contentDescription = stringResource(R.string.finder_title))
                }
                IconButton(onClick = { if (!refreshing) vm.refreshStatus(wake = true, onDone = reportRefresh) }, enabled = !refreshing) {
                  if (refreshing) CircularProgressIndicator(modifier = Modifier.padding(4.dp), strokeWidth = 2.dp)
                  else Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                }
              }
              GridQuickSwitchAction(
                columnSetting = state.settings.tileColumns,
                onSelectColumns = { cols -> vm.updateSettings { it.copy(tileColumns = cols) } },
              )
              IconButton(onClick = { order = savedTiles; editMode = true }) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit_layout_title))
              }
            }
          },
        )
      },
    ) { padding ->
      val header: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
          val carFx by vm.carFx.collectAsStateWithLifecycle()
          VehicleArt(
            snapshot,
            fx = carFx,
            vehicle = state.selected,
            threeD = state.settings.car3d,
            onOpen = if (experimental) onOpen3d else null,
          )
          Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            StatBox(stringResource(R.string.stat_battery), snapshot?.let { "${it.batteryPercent}%" } ?: "--")
            StatBox(stringResource(R.string.stat_range), snapshot?.let { de.juliandigitalproducts.evtriggerflows.core.Units.range(it.rangeKm) } ?: "--")
            StatBox(stringResource(R.string.stat_inside), snapshot?.let { "${it.insideTempC.toInt()}°" } ?: "--")
            StatBox(stringResource(R.string.stat_outside), snapshot?.let { "${it.outsideTempC.toInt()}°" } ?: "--")
          }
          snapshot?.takeIf { it.charging }?.let { s ->
            val parts = listOfNotNull(
              stringResource(R.string.st_kwh_added, de.juliandigitalproducts.evtriggerflows.ui.tiles.formatKwh(s.chargeEnergyAddedKwh)).takeIf { s.chargeEnergyAddedKwh > 0f },
              s.chargeLimit?.let { stringResource(R.string.st_limit, it) },
            )
            if (parts.isNotEmpty()) {
              Text(
                "⚡ " + parts.joinToString("  ·  "),
                style = MaterialTheme.typography.labelMedium,
                color = de.juliandigitalproducts.evtriggerflows.ui.theme.EvtfColors.current.success,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                textAlign = TextAlign.Center,
              )
            }
          }
          snapshot?.takeIf { it.updatedAt > 0 }?.let {
            Text(
              stringResource(R.string.last_updated, formatRelative(it.updatedAt)) +
                if (it.asleep) "  ·  " + stringResource(R.string.status_asleep) else "",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
              textAlign = TextAlign.Center,
            )
          }
          if (experimental) {
            Text(
              stringResource(R.string.vehicle_specific_hint),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              textAlign = TextAlign.Center,
            )
          }
          if (!experimental) {
            BleEnableCard(
              onEnable = { vm.updateSettings { it.copy(experimentalBle = true) } },
              modifier = Modifier.padding(top = 10.dp),
            )
          } else if (state.selected == null) {
            AddVehicleCard(onAdd = onAddVehicle, modifier = Modifier.padding(top = 10.dp))
          } else if (!paired) {
            PairCard(onPair = onPair, modifier = Modifier.padding(top = 10.dp))
          }
        }
      }
      val board: @Composable () -> Unit = {
        TileBoard(
          tiles = shown,
          columnSetting = state.settings.tileColumns,
          editMode = editMode,
          // App actions (navigation, Tesla app …) work without Bluetooth; car functions need it.
          enabled = { !TileCatalog.needsCar(it) || carReady },
          onRun = { run(it) },
          onEnterEdit = { order = savedTiles; editMode = true },
          onMove = { from, to -> order = order.toMutableList().apply { add(to, removeAt(from)) } },
          onDelete = { t -> if (order.size > 1) order = order.filter { it.key != t.key } },
          onAdd = { addDialog = true },
          canDelete = shown.size > 1,
          showAddTile = hidden.isNotEmpty(),
          haptics = state.settings.haptics,
          favorite = { TileCatalog.contains(favoriteKeys, it.key) },
          onToggleFavorite = { vm.toggleFavoriteTile(it.key) },
          blockedIcon = blocked?.let(::blockedIcon),
          onBlockedTap = run.explainBlocked,
          multi = { tile, enabled, interactive, compact ->
            MultiTileView(tile, snapshot, enabled, interactive, compact, state.settings.haptics, run)
          },
        )
      }
      // Tablets / landscape: the car on the left, the tiles next to it; phones: one column.
      // Pull down to read the status (wakes the car), like ↻.
      androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { if (experimental && !refreshing) vm.refreshStatus(wake = true, onDone = reportRefresh) },
        modifier = Modifier.fillMaxSize().padding(padding),
      ) {
      BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 720.dp || (maxWidth > maxHeight && maxWidth >= 560.dp)) {
          Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(.42f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp)) { header() }
            Column(Modifier.weight(.58f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp)) { board() }
          }
        } else {
          Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
            header()
            Spacer(Modifier.height(12.dp))
            board()
          }
        }
      }
      }
    }

    if (addDialog) {
      TilePickerDialog(
        title = stringResource(R.string.add_action),
        tiles = hidden,
        onPick = { order = order + it; addDialog = false },
        onDismiss = { addDialog = false },
      )
    }
  }
}

@Composable
private fun BleEnableCard(onEnable: () -> Unit, modifier: Modifier = Modifier) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text(
          stringResource(R.string.ble_enable_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          stringResource(R.string.ble_enable_desc),
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      Switch(checked = false, onCheckedChange = { onEnable() })
    }
  }
}

@Composable
private fun AddVehicleCard(onAdd: () -> Unit, modifier: Modifier = Modifier) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(16.dp)) {
      Text(
        stringResource(R.string.no_vehicle_title),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        stringResource(R.string.no_vehicle_message),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 4.dp),
      )
      Button(onClick = onAdd, modifier = Modifier.padding(top = 10.dp)) {
        Text(stringResource(R.string.add_now))
      }
    }
  }
}

/** Entry to the pairing assistant. */
@Composable
private fun PairCard(onPair: () -> Unit, modifier: Modifier = Modifier) {
  Card(modifier = modifier.fillMaxWidth()) {
    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.ble_pair), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.ble_pair_desc), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
      }
      Button(onClick = onPair, modifier = Modifier.padding(start = 10.dp)) {
        Icon(Icons.Filled.Key, contentDescription = null)
        Text(stringResource(R.string.pair_open_assistant_short), modifier = Modifier.padding(start = 6.dp))
      }
    }
  }
}

private fun formatRelative(timestamp: Long): String {
  val seconds = ((System.currentTimeMillis() - timestamp) / 1000).coerceAtLeast(0)
  return when {
    seconds < 60 -> "${seconds}s"
    seconds < 3600 -> "${seconds / 60}m"
    seconds < 86400 -> "${seconds / 3600}h"
    else -> "${seconds / 86400}d"
  }
}

@Composable
private fun StatBox(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Text(label, style = MaterialTheme.typography.labelSmall)
  }
}
