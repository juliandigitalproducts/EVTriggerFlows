package de.juliandigitalproducts.evtriggerflows.ui.screens

import androidx.compose.foundation.layout.height
import de.juliandigitalproducts.evtriggerflows.ui.components.SteeringWheelIcon
import de.juliandigitalproducts.evtriggerflows.ui.tiles.MultiTile
import de.juliandigitalproducts.evtriggerflows.ui.tiles.MultiTileView
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.core.ActionPolicy
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.BodyStyle
import de.juliandigitalproducts.evtriggerflows.ui.ActionHost
import de.juliandigitalproducts.evtriggerflows.ui.EvtfUiState
import de.juliandigitalproducts.evtriggerflows.ui.EvtfViewModel
import de.juliandigitalproducts.evtriggerflows.ui.components.car.CarCamera
import de.juliandigitalproducts.evtriggerflows.ui.components.car.CarHotspot
import de.juliandigitalproducts.evtriggerflows.ui.components.car.CarModel
import de.juliandigitalproducts.evtriggerflows.ui.components.car.CarStatus
import de.juliandigitalproducts.evtriggerflows.ui.components.car.drawBatteryRing
import de.juliandigitalproducts.evtriggerflows.ui.components.car.drawNeonCar
import de.juliandigitalproducts.evtriggerflows.ui.components.car.drawFlatCar
import de.juliandigitalproducts.evtriggerflows.ui.components.car.rememberCarLook
import de.juliandigitalproducts.evtriggerflows.ui.theme.EvtfColors
import de.juliandigitalproducts.evtriggerflows.ui.components.car.rememberFrameClock
import de.juliandigitalproducts.evtriggerflows.ui.components.iconFor
import kotlin.math.roundToInt

private val SHOWROOM = Color(0xFF04060B)
private val SHOWROOM_LIGHT = Color(0xFFEEF2F7)

/** Animation demo: what plays one after another (drawing only, nothing is sent to the car). */
private val DEMO_STEPS: List<List<EvtfAction>> = listOf(
  listOf(EvtfAction.WAKE),
  listOf(EvtfAction.UNLOCK),
  listOf(EvtfAction.DOOR_DRIVER_OPEN, EvtfAction.DOOR_PASSENGER_OPEN),
  listOf(EvtfAction.FRUNK, EvtfAction.TRUNK),
  listOf(EvtfAction.VENT_WINDOWS),
  listOf(EvtfAction.CHARGE_PORT_OPEN, EvtfAction.CHARGE_START),
  listOf(EvtfAction.CLIMATE_ON, EvtfAction.DEFROST, EvtfAction.STEERING_WHEEL_HEATER),
  listOf(EvtfAction.MEDIA_TOGGLE),
  listOf(EvtfAction.FLASH_LIGHTS, EvtfAction.HONK),
  listOf(EvtfAction.BIOWEAPON_ON),
  listOf(EvtfAction.SENTRY_ON),
  listOf(
    EvtfAction.CLOSE_WINDOWS, EvtfAction.TRUNK_CLOSE, EvtfAction.CHARGE_STOP, EvtfAction.CHARGE_PORT_CLOSE, EvtfAction.CLIMATE_OFF,
    EvtfAction.DEFROST_OFF, EvtfAction.STEERING_WHEEL_HEATER_OFF, EvtfAction.BIOWEAPON_OFF, EvtfAction.SENTRY_OFF, EvtfAction.REMOTE_DRIVE,
  ),
  listOf(EvtfAction.LOCK),
)
private const val DEMO_STEP_MS = 2500L

private const val MIN_ZOOM = .7f
private const val MAX_ZOOM = 3f

/** What each tappable spot on the car offers; in the side view ([sideView]) the far door is reached from the near one. */
private fun actionsFor(spot: CarHotspot?, sideView: Boolean): List<EvtfAction> = when (spot) {
  CarHotspot.DRIVER_DOOR -> listOfNotNull(
    EvtfAction.DOOR_DRIVER_OPEN, EvtfAction.DOOR_PASSENGER_OPEN.takeIf { sideView }, EvtfAction.UNLOCK, EvtfAction.LOCK, EvtfAction.REMOTE_DRIVE,
  )
  CarHotspot.PASSENGER_DOOR -> listOf(EvtfAction.DOOR_PASSENGER_OPEN, EvtfAction.UNLOCK, EvtfAction.LOCK)
  CarHotspot.FRUNK -> listOf(EvtfAction.FRUNK)
  CarHotspot.TRUNK -> listOf(EvtfAction.TRUNK, EvtfAction.TRUNK_CLOSE)
  CarHotspot.CHARGE_PORT -> listOf(
    EvtfAction.CHARGE_PORT_OPEN, EvtfAction.CHARGE_PORT_CLOSE, EvtfAction.CHARGE_START, EvtfAction.CHARGE_STOP,
    EvtfAction.CHARGE_LIMIT, EvtfAction.CHARGING_AMPS,
  )
  CarHotspot.WINDOWS -> listOf(EvtfAction.VENT_WINDOWS, EvtfAction.CLOSE_WINDOWS)
  CarHotspot.LIGHTS -> listOf(EvtfAction.FLASH_LIGHTS, EvtfAction.HONK)
  CarHotspot.CLIMATE -> listOf(
    EvtfAction.CLIMATE_ON, EvtfAction.CLIMATE_OFF, EvtfAction.SET_TEMPERATURE, EvtfAction.DEFROST, EvtfAction.DEFROST_OFF,
    EvtfAction.STEERING_WHEEL_HEATER, EvtfAction.STEERING_WHEEL_HEATER_OFF, EvtfAction.CLIMATE_KEEP, EvtfAction.DOG_MODE,
    EvtfAction.CAMP_MODE, EvtfAction.CLIMATE_KEEP_OFF, EvtfAction.BIOWEAPON_ON, EvtfAction.BIOWEAPON_OFF,
    EvtfAction.OVERHEAT_PROTECTION_ON, EvtfAction.OVERHEAT_PROTECTION_OFF,
  )
  // Seats and steering wheel are controlled by their tiles in the sheet.
  CarHotspot.SEATS -> emptyList()
  CarHotspot.STEERING_WHEEL -> emptyList()
  null -> listOf(
    EvtfAction.LOCK, EvtfAction.UNLOCK, EvtfAction.WAKE, EvtfAction.SENTRY_ON, EvtfAction.SENTRY_OFF,
    EvtfAction.MEDIA_TOGGLE, EvtfAction.MEDIA_PREVIOUS, EvtfAction.MEDIA_NEXT, EvtfAction.REMOTE_DRIVE,
  )
}.filter { it.enabled }

private fun spotIcon(spot: CarHotspot): ImageVector = when (spot) {
  CarHotspot.DRIVER_DOOR, CarHotspot.PASSENGER_DOOR -> Icons.Filled.DoorFront
  CarHotspot.FRUNK -> Icons.Filled.Inventory2
  CarHotspot.TRUNK -> Icons.Filled.Luggage
  CarHotspot.CHARGE_PORT -> Icons.Filled.EvStation
  CarHotspot.WINDOWS -> Icons.Filled.Window
  CarHotspot.LIGHTS -> Icons.Filled.FlashOn
  CarHotspot.CLIMATE -> Icons.Filled.Thermostat
  CarHotspot.SEATS -> Icons.Filled.AirlineSeatReclineNormal
  CarHotspot.STEERING_WHEEL -> SteeringWheelIcon
}

/** Tiles shown at the top of a spot's sheet (seat levels, steering wheel heater, climate, charging). */
private fun tilesFor(spot: CarHotspot?): List<MultiTile> = when (spot) {
  CarHotspot.SEATS -> listOf(MultiTile.SEATS)
  CarHotspot.STEERING_WHEEL -> listOf(MultiTile.STEERING)
  CarHotspot.CLIMATE -> listOf(MultiTile.CLIMATE)
  CarHotspot.CHARGE_PORT -> listOf(MultiTile.CHARGING)
  else -> emptyList()
}

private fun titleFor(spot: CarHotspot?): Int = when (spot) {
  CarHotspot.DRIVER_DOOR -> R.string.hs_driver_door
  CarHotspot.PASSENGER_DOOR -> R.string.hs_passenger_door
  CarHotspot.FRUNK -> R.string.hs_frunk
  CarHotspot.TRUNK -> R.string.hs_trunk
  CarHotspot.CHARGE_PORT -> R.string.hs_charge_port
  CarHotspot.WINDOWS -> R.string.hs_windows
  CarHotspot.LIGHTS -> R.string.hs_lights
  CarHotspot.CLIMATE -> R.string.hs_climate
  CarHotspot.SEATS -> R.string.seat_sheet_title
  CarHotspot.STEERING_WHEEL -> R.string.steering_sheet_title
  null -> R.string.hs_general
}

/**
 * Full-screen car: turn it with a finger (3D) or look at the side view (2D), pinch to zoom, tap the glowing spots on the car (doors, lids, charge port,
 * windows, lights, climate) or "General" to run actions right there. Effects play on the car after each action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Car3DScreen(vm: EvtfViewModel, state: EvtfUiState, onBack: () -> Unit) {
  val fx by vm.carFx.collectAsStateWithLifecycle()
  val snapshot = de.juliandigitalproducts.evtriggerflows.ui.tiles.rememberLiveSnapshot(state.snapshot)
  val charging = snapshot?.charging == true
  var demo by remember { mutableStateOf(false) }
  val hasAnimation = charging || demo || fx.hasActiveAnimations()
  val now by rememberFrameClock(active = hasAnimation)
  var yaw by remember { mutableFloatStateOf(-35f) }
  var pitch by remember { mutableFloatStateOf(18f) }
  var zoom by remember { mutableFloatStateOf(1f) }
  var pan by remember { mutableStateOf(Offset.Zero) }
  val threeD = state.settings.car3d
  LaunchedEffect(demo) {
    if (!demo) return@LaunchedEffect
    val before = vm.carFx.value
    try {
      for (step in DEMO_STEPS) {
        step.forEach { vm.onCarAction(it) }
        delay(DEMO_STEP_MS)
      }
    } finally {
      vm.restoreCarFx(before)
    }
    demo = false
  }
  val shape = CarModel.shape(state.selected?.body ?: BodyStyle.MODEL_3)
  var sheet by remember { mutableStateOf<Pair<Boolean, CarHotspot?>?>(null) }
  val known = snapshot != null && snapshot.updatedAt > 0
  val status = CarStatus(snapshot?.charging == true, snapshot?.climateOn == true, snapshot?.sentry == true, if (known) snapshot?.batteryPercent else null, seatHeat = listOfNotNull(snapshot?.seatHeatFrontLeft, snapshot?.seatHeatFrontRight, snapshot?.seatHeatRearLeft, snapshot?.seatHeatRearCenter, snapshot?.seatHeatRearRight).any { it > 0 })
  val palette = EvtfColors.current
  val material = palette.material
  // Neon: dark or light showroom; Material: the app's surface. Both follow the light / dark theme.
  val dark = palette.isDark
  val look = rememberCarLook(state.selected, dark = dark, lineWidth = 3f)
  val scheme = MaterialTheme.colorScheme
  val bg = when {
    material -> scheme.surface
    dark -> SHOWROOM
    else -> SHOWROOM_LIGHT
  }
  val fg = if (material || !dark) scheme.onSurface else Color.White
  val accent = look.style.line
  val pulse by de.juliandigitalproducts.evtriggerflows.ui.components.car.rememberAmbientPulse(.85f, 1.15f, 1200, label = "spotPulse")

  ActionHost(vm, state) { run ->
    BoxWithConstraints(Modifier.fillMaxSize().background(bg)) {
      val density = LocalDensity.current
      val w = constraints.maxWidth.toFloat()
      val h = constraints.maxHeight.toFloat()
      val camera = if (threeD) CarCamera(yaw, pitch, w, h, zoom = 1.35f * shape.fit * zoom, pan = pan)
      else CarCamera.side(w, h, zoom = 1.3f * shape.fit * zoom, pan = pan)

      Canvas(
        Modifier.fillMaxSize()
          .pointerInput(threeD) {
            // One finger turns the car (3D) or moves it (2D); two fingers zoom and move.
            detectTransformGestures { centroid, drag, scale, _ ->
              val newZoom = (zoom * scale).coerceIn(MIN_ZOOM, MAX_ZOOM)
              val fromCenter = centroid - Offset(w / 2f, h / 2f)
              if (scale != 1f) pan = fromCenter - (fromCenter - pan) * (newZoom / zoom)
              zoom = newZoom
              if (threeD && scale == 1f) {
                yaw += drag.x * .35f
                pitch = (pitch + drag.y * .15f).coerceIn(4f, 55f)
              } else {
                pan += drag
              }
            }
          },
      ) {
        if (threeD) drawNeonCar(shape, camera, yaw, fx, status, now, look.style)
        else drawFlatCar(shape, camera, fx, status, now, look.flat)
        if (known) {
          drawBatteryRing(Offset(size.width / 2f, size.height * .86f), size.minDimension * .07f, snapshot?.batteryPercent, status.charging, now, !material && dark, accent, width = 8f, material = material, chargeLimit = snapshot?.chargeLimit)
        }
      }

      // Tappable spots, only on the side facing the viewer.
      CarHotspot.entries.forEach { spot ->
        val facing = camera.facing(spot.normal)
        if (facing > -.15f) {
          val p = camera.project(shape.anchor(spot)).offset
          val sizePx = with(density) { 44.dp.toPx() }
          Box(
            Modifier
              .offset { IntOffset((p.x - sizePx / 2).roundToInt(), (p.y - sizePx / 2).roundToInt()) }
              .size(44.dp)
              .alpha(if (threeD) ((facing + .15f) / .5f).coerceIn(.25f, 1f) else 1f)
              .scale(pulse)
              .clickable { sheet = true to spot },
            contentAlignment = Alignment.Center,
          ) {
            if (material) {
              Box(Modifier.size(34.dp).background(scheme.primaryContainer, CircleShape).border(2.dp, scheme.surface, CircleShape))
            } else {
              Box(Modifier.size(34.dp).background(accent.copy(alpha = .22f), CircleShape).border(1.5.dp, accent, CircleShape))
            }
            Icon(
              spotIcon(spot),
              contentDescription = stringResource(titleFor(spot)),
              tint = when {
                material -> scheme.onPrimaryContainer
                dark -> Color.White
                else -> accent
              },
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      // Top bar.
      Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = fg) }
        Column(Modifier.weight(1f)) {
          Text(state.selected?.name ?: stringResource(R.string.tab_vehicle), color = fg, style = MaterialTheme.typography.titleLarge)
          if (known && snapshot != null) {
            val charge = if (snapshot.charging) {
              listOfNotNull(
                "⚡ ${snapshot.chargingPowerKw} kW".takeIf { snapshot.chargingPowerKw > 0 } ?: "⚡",
                stringResource(R.string.st_full_in_short, de.juliandigitalproducts.evtriggerflows.ui.tiles.formatMinutes(snapshot.minutesToFull)).takeIf { snapshot.minutesToFull > 0 },
              ).joinToString(" · ", prefix = " · ")
            } else {
              ""
            }
            Text("${snapshot.batteryPercent}% · ${de.juliandigitalproducts.evtriggerflows.core.Units.range(snapshot.rangeKm)}$charge", color = accent, style = MaterialTheme.typography.labelLarge)
          }
        }
        IconButton(onClick = { yaw = -35f; pitch = 18f; zoom = 1f; pan = Offset.Zero }) {
          Icon(Icons.Filled.CenterFocusStrong, contentDescription = stringResource(R.string.car3d_reset), tint = fg)
        }
      }

      // Bottom: general actions and hints.
      Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          Modifier.background(accent.copy(alpha = .14f), CircleShape).border(1.dp, accent.copy(alpha = .6f), CircleShape)
            .clickable { sheet = true to null }.padding(horizontal = 18.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
          Text(stringResource(R.string.hs_general), color = fg, fontWeight = FontWeight.Medium)
        }
        Row(
          Modifier.padding(top = 8.dp).background(fg.copy(alpha = .06f), CircleShape).border(1.dp, fg.copy(alpha = .25f), CircleShape)
            .clickable { demo = !demo }.padding(horizontal = 14.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(if (demo) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
          Text(stringResource(if (demo) R.string.car_demo_stop else R.string.car_demo), color = fg, style = MaterialTheme.typography.labelLarge)
        }
        Text(
          stringResource(if (threeD) R.string.car3d_hint else R.string.car2d_hint),
          color = fg.copy(alpha = .6f),
          style = MaterialTheme.typography.labelMedium,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(top = 10.dp),
        )
        Text(
          stringResource(R.string.vehicle_specific_hint),
          color = fg.copy(alpha = .4f),
          style = MaterialTheme.typography.labelSmall,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
    }

    sheet?.let { (_, spot) ->
      ModalBottomSheet(onDismissRequest = { sheet = null }) {
        Text(
          stringResource(titleFor(spot)),
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
          items(tilesFor(spot)) { tile ->
            Box(
              Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                .height(if (tile.h > 1) 230.dp else if (tile.w > 1) 112.dp else 120.dp),
            ) {
              MultiTileView(
                tile, snapshot,
                enabled = state.settings.experimentalBle && state.selected != null,
                interactive = true,
                compact = false,
                haptics = state.settings.haptics,
                run = run,
              )
            }
          }
          items(actionsFor(spot, !threeD)) { action ->
            val critical = ActionPolicy.isCritical(action)
            ListItem(
              headlineContent = { Text(stringResource(ActionInfo.labelRes(action))) },
              leadingContent = {
                Icon(
                  iconFor(action),
                  contentDescription = null,
                  tint = if (critical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
              },
              colors = ListItemDefaults.colors(containerColor = Color.Transparent),
              modifier = Modifier.clickable {
                sheet = null
                run(action)
              },
            )
          }
        }
      }
    }
  }
}
