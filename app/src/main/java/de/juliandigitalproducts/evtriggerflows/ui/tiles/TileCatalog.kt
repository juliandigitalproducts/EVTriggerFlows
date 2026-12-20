package de.juliandigitalproducts.evtriggerflows.ui.tiles

import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Masks
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Window
import androidx.compose.ui.graphics.vector.ImageVector
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.ui.components.SteeringWheelIcon

/**
 * Tiles that bundle several actions of one kind. Only the buttons, level dots and sliders inside are tappable.
 * [w] × [h] is the size in grid cells (at most 2 × 2).
 */
enum class MultiTile(
  val id: String,
  val w: Int,
  val h: Int,
  val labelRes: Int,
  val actions: List<EvtfAction>,
) {
  LOCK("m_lock", 2, 1, R.string.mt_lock, listOf(EvtfAction.LOCK, EvtfAction.UNLOCK)),
  CLIMATE(
    "m_climate", 2, 2, R.string.mt_climate,
    listOf(
      EvtfAction.CLIMATE_ON, EvtfAction.CLIMATE_OFF, EvtfAction.SET_TEMPERATURE,
      EvtfAction.SET_TEMPERATURE_DRIVER, EvtfAction.SET_TEMPERATURE_PASSENGER, EvtfAction.DEFROST, EvtfAction.DEFROST_OFF,
    ),
  ),
  /** Seat heating and ventilation in one tile (switch inside), with the front seats' automatic mode. */
  SEATS(
    "m_seats", 2, 2, R.string.mt_seats_climate,
    listOf(
      EvtfAction.SEAT_HEATER_FRONT_LEFT, EvtfAction.SEAT_HEATER_FRONT_RIGHT, EvtfAction.SEAT_HEATER_REAR_LEFT,
      EvtfAction.SEAT_HEATER_REAR_CENTER, EvtfAction.SEAT_HEATER_REAR_RIGHT,
      EvtfAction.SEAT_COOLER_FRONT_LEFT, EvtfAction.SEAT_COOLER_FRONT_RIGHT,
      EvtfAction.SEAT_AUTO_FRONT_LEFT, EvtfAction.SEAT_AUTO_FRONT_RIGHT,
    ),
  ),
  CHARGING(
    "m_charging", 2, 2, R.string.mt_charging,
    listOf(EvtfAction.CHARGE_START, EvtfAction.CHARGE_STOP, EvtfAction.CHARGE_LIMIT, EvtfAction.CHARGING_AMPS),
  ),
  LIDS("m_lids", 2, 1, R.string.mt_lids, listOf(EvtfAction.FRUNK, EvtfAction.TRUNK, EvtfAction.TRUNK_CLOSE)),
  DOORS("m_doors", 2, 1, R.string.mt_doors, listOf(EvtfAction.DOOR_DRIVER_OPEN, EvtfAction.DOOR_PASSENGER_OPEN)),
  WINDOWS("m_windows", 2, 1, R.string.mt_windows, listOf(EvtfAction.VENT_WINDOWS, EvtfAction.CLOSE_WINDOWS)),
  CHARGE_PORT("m_charge_port", 2, 1, R.string.mt_charge_port, listOf(EvtfAction.CHARGE_PORT_OPEN, EvtfAction.CHARGE_PORT_CLOSE)),
  VOLUME("m_volume", 2, 1, R.string.mt_volume, listOf(EvtfAction.SET_VOLUME, EvtfAction.VOLUME_UP, EvtfAction.VOLUME_DOWN)),
  MEDIA("m_media", 2, 1, R.string.mt_media, listOf(EvtfAction.MEDIA_PREVIOUS, EvtfAction.MEDIA_TOGGLE, EvtfAction.MEDIA_NEXT)),
  SENTRY("m_sentry", 1, 1, R.string.mt_sentry, listOf(EvtfAction.SENTRY_ON, EvtfAction.SENTRY_OFF)),
  STEERING("m_steering", 1, 1, R.string.mt_steering, listOf(EvtfAction.STEERING_WHEEL_HEATER, EvtfAction.STEERING_WHEEL_HEATER_OFF)),
  KEEPER(
    "m_keeper", 2, 1, R.string.mt_keeper,
    listOf(EvtfAction.CLIMATE_KEEP_OFF, EvtfAction.CLIMATE_KEEP, EvtfAction.DOG_MODE, EvtfAction.CAMP_MODE),
  ),
  OVERHEAT(
    "m_overheat", 2, 1, R.string.mt_overheat,
    listOf(EvtfAction.OVERHEAT_PROTECTION_OFF, EvtfAction.OVERHEAT_PROTECTION_ON, EvtfAction.OVERHEAT_PROTECTION_FAN_ONLY),
  ),
  BIOWEAPON("m_bioweapon", 1, 1, R.string.mt_bioweapon, listOf(EvtfAction.BIOWEAPON_ON, EvtfAction.BIOWEAPON_OFF)),
  ;

  val icon: ImageVector
    get() = when (this) {
      LOCK -> Icons.Filled.Lock
      CLIMATE -> Icons.Filled.Thermostat
      SEATS -> Icons.Filled.AirlineSeatReclineNormal
      CHARGING -> Icons.Filled.EvStation
      LIDS -> Icons.Filled.Inventory2
      DOORS -> Icons.Filled.DoorFront
      WINDOWS -> Icons.Filled.Window
      CHARGE_PORT -> Icons.Filled.Power
      VOLUME -> Icons.AutoMirrored.Filled.VolumeUp
      MEDIA -> Icons.Filled.MusicNote
      SENTRY -> Icons.Filled.Security
      STEERING -> SteeringWheelIcon
      KEEPER -> Icons.Filled.Pets
      OVERHEAT -> Icons.Filled.DeviceThermostat
      BIOWEAPON -> Icons.Filled.Masks
    }

  companion object {
    fun fromId(id: String): MultiTile? = entries.firstOrNull { it.id == id }
    fun covering(action: EvtfAction): MultiTile? = entries.firstOrNull { action in it.actions }
  }
}

/** One tile of the grid: a single action or a [MultiTile]. */
sealed interface TileSpec {
  val key: String
  val w: Int
  val h: Int

  data class Single(val action: EvtfAction) : TileSpec {
    override val key get() = action.id
    override val w get() = 1
    override val h get() = 1
  }

  data class Multi(val tile: MultiTile) : TileSpec {
    override val key get() = tile.id
    override val w get() = tile.w
    override val h get() = tile.h
  }
}

object TileCatalog {
  private val ble = EvtfAction.entries.filter { it.category == EvtfCategory.FUNCTION_A && it.enabled }
  private val basic = EvtfAction.entries.filter { it.category == EvtfCategory.FUNCTION_B && it.enabled }

  /** Actions-tab items that end up at the end of the vehicle tab. */
  val basicDefaults = basic.filter { !it.beta }

  /** Vehicle tab: car functions first, then the app actions (navigation, Tesla app …). */
  val vehicleDefaults: List<String> =
    MultiTile.entries.map { it.id } +
      ble.filter { MultiTile.covering(it) == null }.map { it.id } +
      basicDefaults.map { it.id }


  val favoriteDefaults: List<String> =
    listOf(MultiTile.LOCK.id, MultiTile.CLIMATE.id, MultiTile.LIDS.id) + basicDefaults.map { it.id }

  /** Every tile the grid can show in the given mode. */
  fun all(multi: Boolean): List<TileSpec> =
    if (multi) {
      MultiTile.entries.map { TileSpec.Multi(it) } +
        (ble + basic).filter { MultiTile.covering(it) == null }.map { TileSpec.Single(it) }
    } else {
      (ble + basic).map { TileSpec.Single(it) }
    }

  /**
   * Turns stored ids into tiles. With [multi], actions of a multi-tile collapse into that tile (at the place of
   * the first one); without, a multi-tile expands into its actions. So one stored order serves both modes.
   */
  fun resolve(ids: List<String>, multi: Boolean): List<TileSpec> {
    val out = LinkedHashMap<String, TileSpec>()
    ids.forEach { id ->
      val mt = MultiTile.fromId(id)
      val action = EvtfAction.fromId(id)?.takeIf { it.enabled }
      when {
        mt != null && multi -> out.putIfAbsent(mt.id, TileSpec.Multi(mt))
        mt != null -> mt.actions.filter { it.enabled }.forEach { out.putIfAbsent(it.id, TileSpec.Single(it)) }
        action == null -> Unit
        multi && MultiTile.covering(action) != null -> MultiTile.covering(action)!!.let { out.putIfAbsent(it.id, TileSpec.Multi(it)) }
        else -> out.putIfAbsent(action.id, TileSpec.Single(action))
      }
    }
    return out.values.toList()
  }

  /** Ids that stand for [key]: the tile itself and, for a multi-tile, its actions (saved without multi-tiles). */
  private fun idsFor(key: String): Set<String> =
    setOf(key) + (MultiTile.fromId(key)?.actions?.map { it.id } ?: emptyList()) +
      (EvtfAction.fromId(key)?.let { MultiTile.covering(it)?.id }?.let { listOf(it) } ?: emptyList())

  fun contains(keys: List<String>, key: String): Boolean = keys.any { it in idsFor(key) }

  /** [keys] with [key] added, or removed (with everything standing for it) when it is already there. */
  fun toggle(keys: List<String>, key: String): List<String> {
    val ids = idsFor(key)
    return if (keys.any { it in ids }) keys.filter { it !in ids } else keys + key
  }

  /** Whether [spec] needs Bluetooth to the car. */
  fun needsCar(spec: TileSpec): Boolean = when (spec) {
    is TileSpec.Single -> spec.action.category == EvtfCategory.FUNCTION_A
    is TileSpec.Multi -> true
  }
}
