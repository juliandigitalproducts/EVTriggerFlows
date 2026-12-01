package de.juliandigitalproducts.evtriggerflows.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.juliandigitalproducts.evtriggerflows.core.VehicleForm
import de.juliandigitalproducts.evtriggerflows.core.VinError
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.BodyStyle
import de.juliandigitalproducts.evtriggerflows.core.CarPaint
import de.juliandigitalproducts.evtriggerflows.core.NeonColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.core.Vin
import de.juliandigitalproducts.evtriggerflows.ui.EvtfUiState
import de.juliandigitalproducts.evtriggerflows.ui.EvtfViewModel
import de.juliandigitalproducts.evtriggerflows.ui.components.car.CarCamera
import de.juliandigitalproducts.evtriggerflows.ui.components.car.CarFxState
import de.juliandigitalproducts.evtriggerflows.ui.components.car.CarModel
import de.juliandigitalproducts.evtriggerflows.ui.components.car.CarStatus
import de.juliandigitalproducts.evtriggerflows.ui.components.car.drawNeonCar
import de.juliandigitalproducts.evtriggerflows.ui.components.car.drawFlatCar
import de.juliandigitalproducts.evtriggerflows.ui.components.car.rememberCarLook

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesScreen(vm: EvtfViewModel, state: EvtfUiState, onBack: () -> Unit) {
  // Ids, not Vehicle objects: they survive rotation (rememberSaveable) and always point at the stored vehicle.
  var editingId by rememberSaveable { mutableStateOf<String?>(null) }
  var showForm by rememberSaveable { mutableStateOf(false) }
  var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
  val editing = state.vehicles.firstOrNull { it.id == editingId }
  val vehicleToDelete = state.vehicles.firstOrNull { it.id == deleteId }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_vehicles)) },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(onClick = { editingId = null; showForm = true }, modifier = Modifier.testTag(TAG_VEHICLE_ADD)) {
        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.vehicle_add))
      }
    },
  ) { padding ->
    Column(
      Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (state.vehicles.isEmpty()) {
        Text(stringResource(R.string.vehicle_empty), style = MaterialTheme.typography.bodyLarge)
      }
      state.vehicles.forEach { v ->
        Card(Modifier.fillMaxWidth()) {
          Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(v.name, style = MaterialTheme.typography.titleMedium)
              Text("${bodyLabel(v.body)} · ${v.vin}", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { editingId = v.id; showForm = true }) {
              Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.vehicle_edit))
            }
            IconButton(onClick = { deleteId = v.id }) {
              Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
            }
          }
        }
      }
    }
  }

  vehicleToDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteId = null },
      title = { Text(stringResource(R.string.vehicle_delete_title)) },
      text = { Text(stringResource(R.string.vehicle_delete_confirm, target.name)) },
      confirmButton = {
        TextButton(onClick = {
          vm.deleteVehicle(target.id)
          deleteId = null
        }) {
          Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteId = null }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  // An edited vehicle that is gone (deleted elsewhere, not loaded yet) must not turn into "add a new one".
  if (showForm && (editingId == null || editing != null)) {
    VehicleFormDialog(
      existing = editing,
      vehicles = state.vehicles,
      threeD = state.settings.car3d,
      onSave = { draft ->
        val e = editing
        if (e == null) vm.saveVehicle(draft.copy(id = java.util.UUID.randomUUID().toString()))
        else vm.saveVehicle(
          e.copy(
            name = draft.name, vin = draft.vin, navHome = draft.navHome, navWork = draft.navWork,
            bodyStyle = draft.bodyStyle, paint = draft.paint, neonColor = draft.neonColor,
          ),
        )
        showForm = false
      },
      onDismiss = { showForm = false },
    )
  }
}

/** Round colour buttons; the chosen one gets a ring. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Swatches(colors: List<Pair<String, Color>>, selected: String, onPick: (String) -> Unit) {
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    colors.forEach { (id, color) ->
      val chosen = id == selected
      androidx.compose.foundation.layout.Box(
        Modifier.size(34.dp)
          .border(if (chosen) 3.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
          .padding(if (chosen) 5.dp else 2.dp)
          .background(color, CircleShape)
          .clickable { onPick(id) },
      )
    }
  }
}

/** Product names are not translated. */
fun bodyLabel(style: BodyStyle): String = when (style) {
  BodyStyle.MODEL_3 -> "Model 3"
  BodyStyle.MODEL_Y -> "Model Y"
  BodyStyle.MODEL_S -> "Model S"
  BodyStyle.MODEL_X -> "Model X"
  BodyStyle.CYBERTRUCK -> "Cybertruck"
  BodyStyle.ROADSTER -> "Roadster"
}

/**
 * Add / edit a vehicle. Checked when "Save" is pressed: empty or invalid fields get a red outline and a hint, the
 * first one gets the focus; a VIN that another vehicle already has blocks saving. Phones get a full-screen
 * dialog (✕ left, "Save" in the top bar, content scrolls above the keyboard); tablets keep the normal dialog.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun VehicleFormDialog(
  existing: Vehicle?,
  vehicles: List<Vehicle>,
  threeD: Boolean,
  onSave: (Vehicle) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
  var vin by rememberSaveable { mutableStateOf(existing?.vin ?: "") }
  var home by rememberSaveable { mutableStateOf(existing?.navHome ?: "") }
  var work by rememberSaveable { mutableStateOf(existing?.navWork ?: "") }
  var body by rememberSaveable { mutableStateOf(existing?.bodyStyle ?: "") }
  var paint by rememberSaveable { mutableStateOf(existing?.paint ?: "") }
  var neon by rememberSaveable { mutableStateOf(existing?.neonColor ?: "") }
  // Errors show only after the first "Save"; from then on they follow the input.
  var checked by rememberSaveable { mutableStateOf(false) }
  val errors = VehicleForm.validate(name, vin, vehicles, existing?.id)
  val nameFocus = remember { FocusRequester() }
  val vinFocus = remember { FocusRequester() }
  val draft = Vehicle("", name, vin, bodyStyle = body, paint = paint, neonColor = neon)
  val shown = draft.body
  val look = rememberCarLook(draft, lineWidth = 2f)
  val title = stringResource(if (existing == null) R.string.vehicle_add else R.string.vehicle_edit)
  // U-c: ✕, Back and "Cancel" ask before changes are thrown away.
  var askDiscard by rememberSaveable { mutableStateOf(false) }
  val changed = VehicleForm.hasChanges(existing, draft.copy(navHome = home, navWork = work))
  val close: () -> Unit = { if (changed) askDiscard = true else onDismiss() }
  if (askDiscard) {
    AlertDialog(
      onDismissRequest = { askDiscard = false },
      title = { Text(stringResource(R.string.discard_changes_title)) },
      confirmButton = {
        TextButton(onClick = { askDiscard = false; onDismiss() }, modifier = Modifier.testTag(TAG_VEHICLE_DISCARD)) {
          Text(stringResource(R.string.discard))
        }
      },
      dismissButton = { TextButton(onClick = { askDiscard = false }) { Text(stringResource(R.string.keep_editing)) } },
    )
  }

  val save: () -> Unit = {
    checked = true
    when {
      errors.nameMissing -> { nameFocus.requestFocus() }
      errors.vin != null -> { vinFocus.requestFocus() }
      else -> onSave(draft.copy(name = name.trim(), vin = Vin.normalize(vin), navHome = home.trim(), navWork = work.trim()))
    }
  }

  val fields: @Composable () -> Unit = {
    OutlinedTextField(
      name,
      { name = it },
      label = { Text(stringResource(R.string.vehicle_name)) },
      singleLine = true,
      isError = checked && errors.nameMissing,
      supportingText = if (checked && errors.nameMissing) {
        { Text(stringResource(R.string.vehicle_name_required)) }
      } else null,
      modifier = Modifier.fillMaxWidth().focusRequester(nameFocus).testTag(TAG_VEHICLE_NAME),
    )
    val vinError = errors.vin.takeIf { checked }
    OutlinedTextField(
      value = vin,
      onValueChange = { vin = Vin.normalize(it) },
      label = { Text(stringResource(R.string.vehicle_vin)) },
      singleLine = true,
      isError = vinError != null,
      supportingText = {
        when (vinError) {
          VinError.Empty -> Text(stringResource(R.string.vehicle_vin_required))
          VinError.Invalid -> Text(stringResource(R.string.vehicle_vin_invalid))
          is VinError.Duplicate -> Text(stringResource(R.string.vehicle_vin_duplicate, vinError.name))
          null -> if (Vin.isValid(vin)) Text(stringResource(R.string.vehicle_ble_name, Vin.bleLocalName(vin)))
        }
      },
      keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
      modifier = Modifier.fillMaxWidth().focusRequester(vinFocus).testTag(TAG_VEHICLE_VIN),
    )
    OutlinedTextField(home, { home = it }, label = { Text(stringResource(R.string.vehicle_home)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(
      work, { work = it },
      label = { Text(stringResource(R.string.vehicle_work)) },
      // U-b: the addresses under Settings come first; these are only the fallback.
      supportingText = { Text(stringResource(R.string.vehicle_address_hint)) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Text(stringResource(R.string.vehicle_body), style = MaterialTheme.typography.titleSmall)
    Canvas(Modifier.fillMaxWidth().height(80.dp).clipToBounds()) {
      val shape = CarModel.shape(shown)
      // About three quarters of the width, whatever the dialog height.
      val zoom = 1.45f * size.width / minOf(size.width * 1.25f, size.height * 1.9f) * shape.fit
      val camera = CarCamera.side(size.width, size.height, zoom)
      if (threeD) drawNeonCar(shape, camera, CarCamera.SIDE_YAW, CarFxState(), CarStatus(), 0L, look.style.copy(glow = false))
      else drawFlatCar(shape, camera, CarFxState(), CarStatus(), 0L, look.flat)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      val auto = BodyStyle.fromVin(vin)
      FilterChip(
        selected = body.isEmpty(),
        onClick = { body = "" },
        label = { Text(stringResource(R.string.vehicle_body_auto, auto?.let(::bodyLabel) ?: "–")) },
      )
      BodyStyle.entries.forEach { style ->
        FilterChip(selected = body == style.name, onClick = { body = style.name }, label = { Text(bodyLabel(style)) })
      }
    }
    // Colour: Tesla paint for the Material design, line colour for the neon design.
    if (look.material) {
      Text(stringResource(R.string.vehicle_paint), style = MaterialTheme.typography.titleSmall)
      Swatches(CarPaint.entries.map { it.name to Color(it.argb) }, draft.carPaint.name) { paint = it }
    } else {
      Text(stringResource(R.string.vehicle_neon_color), style = MaterialTheme.typography.titleSmall)
      Swatches(NeonColor.entries.map { it.name to Color(it.argb) }, draft.carNeon.name) { neon = it }
    }
  }

  val window = de.juliandigitalproducts.evtriggerflows.ui.windowSize()
  if (window.width >= 600.dp && window.height >= 480.dp) {
    // Tablets: enough room for the buttons above the keyboard.
    AlertDialog(
      onDismissRequest = close,
      title = { Text(title) },
      text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { fields() }
      },
      confirmButton = { TextButton(onClick = save, modifier = Modifier.testTag(TAG_VEHICLE_SAVE)) { Text(stringResource(R.string.save)) } },
      dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } },
    )
    return
  }
  Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
    Scaffold(
      modifier = Modifier.fillMaxSize().testTag(TAG_VEHICLE_FORM_FULLSCREEN),
      topBar = {
        TopAppBar(
          title = { Text(title) },
          navigationIcon = {
            IconButton(onClick = close, modifier = Modifier.testTag(TAG_VEHICLE_CLOSE)) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close)) }
          },
          actions = {
            TextButton(onClick = save, modifier = Modifier.testTag(TAG_VEHICLE_SAVE)) { Text(stringResource(R.string.save)) }
          },
        )
      },
    ) { padding ->
      Column(
        Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()
          .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) { fields() }
    }
  }
}

const val TAG_VEHICLE_ADD = "vehicles_add"
const val TAG_VEHICLE_NAME = "vehicle_form_name"
const val TAG_VEHICLE_VIN = "vehicle_form_vin"
const val TAG_VEHICLE_SAVE = "vehicle_form_save"
const val TAG_VEHICLE_FORM_FULLSCREEN = "vehicle_form_fullscreen"
const val TAG_VEHICLE_CLOSE = "vehicle_form_close"
const val TAG_VEHICLE_DISCARD = "vehicle_form_discard"
