package de.juliandigitalproducts.evtriggerflows.ui.screens

import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.NoCrash
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import de.juliandigitalproducts.evtriggerflows.core.Availability
import de.juliandigitalproducts.evtriggerflows.core.Unavailable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.shortcut.ShortcutSync
import de.juliandigitalproducts.evtriggerflows.ui.ActionHost
import de.juliandigitalproducts.evtriggerflows.ui.EvtfUiState
import de.juliandigitalproducts.evtriggerflows.ui.EvtfViewModel
import de.juliandigitalproducts.evtriggerflows.ui.tiles.MultiTileView
import de.juliandigitalproducts.evtriggerflows.ui.tiles.TileBoard
import de.juliandigitalproducts.evtriggerflows.ui.tiles.TileCatalog
import de.juliandigitalproducts.evtriggerflows.ui.tiles.TilePickerDialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: EvtfViewModel, state: EvtfUiState, onAddVehicle: () -> Unit = {}, onAddAddress: () -> Unit = {}) {
  val context = LocalContext.current
  var pinDialog by remember { mutableStateOf(false) }
  var addDialog by remember { mutableStateOf(false) }
  var editMode by remember { mutableStateOf(false) }

  val allActions = remember { EvtfAction.entries.filter { it.enabled } }
  val multi = state.settings.multiTiles
  val savedActions = remember(state.settings.homeActionIds, multi) {
    TileCatalog.resolve(state.settings.homeActionIds.ifEmpty { TileCatalog.favoriteDefaults }, multi)
      .ifEmpty { TileCatalog.resolve(TileCatalog.favoriteDefaults, multi) }
  }
  var order by remember { mutableStateOf(savedActions) }
  val shown = if (editMode) order else savedActions
  val hidden = TileCatalog.all(multi).filter { t -> shown.none { it.key == t.key } }
  // Bluetooth adapter state is checked on tap (ActionHost), not here: tiles grey out for settings and vehicle only.
  val blocked = Availability.check(EvtfAction.LOCK, state.settings, hasVehicle = state.selected != null, bluetoothOn = true)
  val carReady = blocked == null
  val liveSnapshot = de.juliandigitalproducts.evtriggerflows.ui.tiles.rememberLiveSnapshot(state.snapshot)

  ActionHost(vm, state, onAddVehicle = onAddVehicle, onAddAddress = onAddAddress) { run ->
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            if (editMode) {
              Text(stringResource(R.string.edit_layout_title))
            } else {
              // No app name here: the title is the vehicle; with several vehicles it switches between them.
              VehicleTitle(
                vehicles = if (state.settings.demoMode) emptyList() else state.vehicles,
                selected = state.selected,
                onSelect = { vm.selectVehicle(it) },
              )
            }
          },
          actions = {
            if (editMode) {
              TextButton(onClick = { vm.setFavoriteTiles(order.map { it.key }); editMode = false }) {
                Text(stringResource(R.string.save_layout))
              }
            } else {
              IconButton(onClick = { pinDialog = true }) {
                Icon(Icons.AutoMirrored.Filled.AddToHomeScreen, contentDescription = stringResource(R.string.add_shortcut))
              }
              GridQuickSwitchAction(
                columnSetting = state.settings.tileColumns,
                onSelectColumns = { cols -> vm.updateSettings { it.copy(tileColumns = cols) } },
              )
              IconButton(onClick = { order = savedActions; editMode = true }) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit_layout_title))
              }
            }
          },
        )
      },
    ) { padding ->
      Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(12.dp)) {
        TileBoard(
          tiles = shown,
          columnSetting = state.settings.tileColumns,
          editMode = editMode,
          enabled = { !TileCatalog.needsCar(it) || carReady },
          onRun = { run(it) },
          onEnterEdit = { order = savedActions; editMode = true },
          onMove = { from, to -> order = order.toMutableList().apply { add(to, removeAt(from)) } },
          onDelete = { t -> if (order.size > 1) order = order.filter { it.key != t.key } },
          onAdd = { addDialog = true },
          canDelete = shown.size > 1,
          showAddTile = hidden.isNotEmpty(),
          haptics = state.settings.haptics,
          blockedIcon = blocked?.let(::blockedIcon),
          onBlockedTap = run.explainBlocked,
          multi = { tile, enabled, interactive, compact ->
            MultiTileView(tile, liveSnapshot, enabled, interactive, compact, state.settings.haptics, run)
          },
        )
      }
    }

    if (pinDialog) {
      ActionPickerDialog(
        title = stringResource(R.string.add_shortcut),
        actions = allActions,
        onPick = { ShortcutSync.pinToHome(context, it); pinDialog = false },
        onDismiss = { pinDialog = false },
      )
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

/** Status icon of greyed BLE tiles. */
internal fun blockedIcon(reason: Unavailable): ImageVector = when (reason) {
  Unavailable.BLE_FEATURES_OFF, Unavailable.BLUETOOTH_OFF, Unavailable.OUT_OF_RANGE -> Icons.Filled.BluetoothDisabled
  Unavailable.NO_VEHICLE -> Icons.Filled.NoCrash
}

/**
 * Title of the favourites tab: the selected vehicle's name, "Favorites" without a vehicle. With more than one
 * vehicle the title is a switcher (name + small arrow) that opens the vehicle list.
 */
@Composable
internal fun VehicleTitle(vehicles: List<Vehicle>, selected: Vehicle?, onSelect: (String) -> Unit) {
  val name = selected?.name ?: stringResource(R.string.tab_favorites)
  val titleText: @Composable () -> Unit = {
    Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
  if (vehicles.size <= 1 || selected == null) {
    // Merged, so the tagged node carries the title text (screen readers read it as one heading).
    Box(Modifier.semantics(mergeDescendants = true) { heading() }.testTag(TAG_HOME_TITLE)) { titleText() }
    return
  }
  var expanded by remember { mutableStateOf(false) }
  val description = stringResource(R.string.favorites_title_switch, name)
  Box {
    Row(
      Modifier
        .clip(RoundedCornerShape(8.dp))
        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.switch_vehicle)) { expanded = true }
        .heightIn(min = 48.dp)
        .padding(horizontal = 4.dp)
        .semantics(mergeDescendants = true) { contentDescription = description }
        .testTag(TAG_HOME_TITLE),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(Modifier.weight(1f, fill = false)) { titleText() }
      Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      vehicles.forEach { v ->
        val isSelected = v.id == selected.id
        DropdownMenuItem(
          text = { Text(v.name, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
          trailingIcon = if (isSelected) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
          } else null,
          onClick = {
            onSelect(v.id)
            expanded = false
          },
        )
      }
    }
  }
}

const val TAG_HOME_TITLE = "home_title"

/** Top-bar action to switch the active vehicle when more than one vehicle is configured. */
@Composable
internal fun VehicleSelectorAction(
  vehicles: List<Vehicle>,
  selectedId: String?,
  onSelect: (String) -> Unit,
) {
  if (vehicles.size <= 1) return
  var expanded by remember { mutableStateOf(false) }
  Box {
    IconButton(onClick = { expanded = true }) {
      Icon(Icons.Filled.DirectionsCar, contentDescription = stringResource(R.string.switch_vehicle))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      vehicles.forEach { v ->
        val isSelected = v.id == selectedId
        DropdownMenuItem(
          text = { Text(v.name, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
          trailingIcon = if (isSelected) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
          } else null,
          onClick = {
            onSelect(v.id)
            expanded = false
          },
        )
      }
    }
  }
}

/** Quick toggle button next to the edit button to switch mobile grid between 3 and 4 columns with confirmation popup. */
@Composable
internal fun GridQuickSwitchAction(
  columnSetting: Int,
  onSelectColumns: (Int) -> Unit,
) {
  val currentCols = if (columnSetting == 4) 4 else 3
  val targetCols = if (currentCols == 4) 3 else 4
  var showConfirm by remember { mutableStateOf(false) }

  IconButton(onClick = { showConfirm = true }) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        Icons.Filled.GridView,
        contentDescription = stringResource(R.string.grid_quick_switch_cd),
      )
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp))
          .padding(horizontal = 2.dp),
      ) {
        Text(
          text = "${currentCols}×",
          fontSize = 8.sp,
          lineHeight = 9.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }
  }

  if (showConfirm) {
    AlertDialog(
      onDismissRequest = { showConfirm = false },
      title = { Text(stringResource(R.string.grid_switch_confirm_title)) },
      text = { Text(stringResource(R.string.grid_switch_confirm_message, currentCols, targetCols)) },
      confirmButton = {
        TextButton(onClick = {
          onSelectColumns(targetCols)
          showConfirm = false
        }) {
          Text(stringResource(R.string.grid_switch_confirm_ok))
        }
      },
      dismissButton = {
        TextButton(onClick = { showConfirm = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }
}
