package de.juliandigitalproducts.evtriggerflows.wear

import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.core.graphics.createBitmap
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Masks
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Window
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction

/** Icon of an action id (same icons as in the phone app); a car for unknown ids. */
fun iconForId(id: String): ImageVector = EvtfAction.fromId(id)?.let { iconFor(it) } ?: Icons.Filled.DirectionsCar

/**
 * Draws a Material icon into a white bitmap mask for complications (they get no Compose runtime; the watch face
 * tints the image itself).
 */
fun ImageVector.toIcon(sizePx: Int = 96): Icon {
  val bitmap = createBitmap(sizePx, sizePx)
  val canvas = Canvas(bitmap)
  canvas.scale(sizePx / viewportWidth, sizePx / viewportHeight)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
  fun draw(group: VectorGroup) {
    for (node in group) {
      when (node) {
        is VectorGroup -> draw(node)
        is VectorPath -> {
          val path = node.pathData.toPath().also { it.fillType = node.pathFillType }.asAndroidPath()
          paint.style = Paint.Style.FILL
          paint.alpha = (255 * node.fillAlpha).toInt()
          canvas.drawPath(path, paint)
        }
      }
    }
  }
  draw(root)
  return Icon.createWithBitmap(bitmap)
}

private fun iconFor(action: EvtfAction): ImageVector = when (action) {
  EvtfAction.OPEN_TESLA_APP -> Icons.AutoMirrored.Filled.OpenInNew
  EvtfAction.OPEN_CHARGING -> Icons.Filled.EvStation
  EvtfAction.OPEN_CLIMATE -> Icons.Filled.Thermostat
  EvtfAction.OPEN_CONTROLS -> Icons.Filled.Tune
  EvtfAction.OPEN_LOCATION -> Icons.Filled.Map
  EvtfAction.NAVIGATE_HOME -> Icons.Filled.Navigation
  EvtfAction.NAVIGATE_WORK -> Icons.Filled.Navigation
  EvtfAction.NAVIGATE_ADDRESS -> Icons.Filled.Map
  EvtfAction.SHARE_LOCATION -> Icons.Filled.Share
  EvtfAction.WAKE -> Icons.Filled.PowerSettingsNew
  EvtfAction.LOCK -> Icons.Filled.Lock
  EvtfAction.UNLOCK -> Icons.Filled.LockOpen
  EvtfAction.CLIMATE_ON -> Icons.Filled.Air
  EvtfAction.CLIMATE_OFF -> Icons.Filled.PowerSettingsNew
  EvtfAction.SET_TEMPERATURE -> Icons.Filled.Thermostat
  EvtfAction.STEERING_WHEEL_HEATER -> Icons.Filled.WbSunny
  EvtfAction.DEFROST -> Icons.Filled.AcUnit
  EvtfAction.CHARGE_START -> Icons.Filled.Bolt
  EvtfAction.CHARGE_STOP -> Icons.Filled.Bolt
  EvtfAction.CHARGE_LIMIT -> Icons.Filled.EvStation
  EvtfAction.CHARGING_AMPS -> Icons.Filled.EvStation
  EvtfAction.CHARGE_PORT_OPEN -> Icons.Filled.Power
  EvtfAction.CHARGE_PORT_CLOSE -> Icons.Filled.PowerOff
  EvtfAction.TRUNK -> Icons.Filled.Luggage
  EvtfAction.FRUNK -> Icons.Filled.Inventory2
  EvtfAction.VENT_WINDOWS -> Icons.Filled.Air
  EvtfAction.CLOSE_WINDOWS -> Icons.Filled.Window
  EvtfAction.HONK -> Icons.AutoMirrored.Filled.VolumeUp
  EvtfAction.FLASH_LIGHTS -> Icons.Filled.FlashOn
  EvtfAction.SENTRY_ON -> Icons.Filled.Security
  EvtfAction.SENTRY_OFF -> Icons.Filled.Security
  EvtfAction.CLIMATE_KEEP -> Icons.Filled.Air
  EvtfAction.DOG_MODE -> Icons.Filled.Pets
  EvtfAction.CAMP_MODE -> Icons.Filled.Nightlight
  EvtfAction.CLIMATE_KEEP_OFF -> Icons.Filled.PowerSettingsNew
  EvtfAction.DEFROST_OFF -> Icons.Filled.AcUnit
  EvtfAction.STEERING_WHEEL_HEATER_OFF -> Icons.Filled.WbSunny
  EvtfAction.BIOWEAPON_ON -> Icons.Filled.Masks
  EvtfAction.BIOWEAPON_OFF -> Icons.Filled.Masks
  EvtfAction.OVERHEAT_PROTECTION_ON -> Icons.Filled.DeviceThermostat
  EvtfAction.OVERHEAT_PROTECTION_OFF -> Icons.Filled.DeviceThermostat
  EvtfAction.DOOR_DRIVER_OPEN -> SteeringWheelIcon
  EvtfAction.DOOR_PASSENGER_OPEN -> Icons.Filled.Person
  EvtfAction.TRUNK_CLOSE -> Icons.Filled.Luggage
  EvtfAction.REMOTE_DRIVE -> Icons.Filled.Key
  EvtfAction.MEDIA_TOGGLE -> Icons.Filled.PlayArrow
  EvtfAction.MEDIA_NEXT -> Icons.Filled.SkipNext
  EvtfAction.MEDIA_PREVIOUS -> Icons.Filled.SkipPrevious
  EvtfAction.SEAT_HEATER_FRONT_LEFT, EvtfAction.SEAT_HEATER_FRONT_RIGHT, EvtfAction.SEAT_HEATER_REAR_LEFT,
  EvtfAction.SEAT_HEATER_REAR_CENTER, EvtfAction.SEAT_HEATER_REAR_RIGHT -> Icons.Filled.AirlineSeatReclineNormal
  EvtfAction.SEAT_COOLER_FRONT_LEFT, EvtfAction.SEAT_COOLER_FRONT_RIGHT -> Icons.Filled.AcUnit
  EvtfAction.SET_VOLUME -> Icons.Filled.Speaker
  EvtfAction.VOLUME_UP -> Icons.AutoMirrored.Filled.VolumeUp
  EvtfAction.VOLUME_DOWN -> Icons.AutoMirrored.Filled.VolumeDown
  EvtfAction.SET_TEMPERATURE_DRIVER, EvtfAction.SET_TEMPERATURE_PASSENGER -> Icons.Filled.Thermostat
  EvtfAction.OVERHEAT_PROTECTION_FAN_ONLY -> Icons.Filled.Air
  EvtfAction.SEAT_AUTO_FRONT_LEFT, EvtfAction.SEAT_AUTO_FRONT_RIGHT -> Icons.Filled.AirlineSeatReclineNormal
}
