package de.juliandigitalproducts.evtriggerflows.core

enum class EvtfCategory { FUNCTION_B, FUNCTION_A }

enum class EvtfAction(
  val id: String,
  val category: EvtfCategory,
  val enabled: Boolean,
  val needsValue: Boolean = false,
  val beta: Boolean = false,
) {
  OPEN_TESLA_APP("open_tesla_app", EvtfCategory.FUNCTION_B, true),
  OPEN_CHARGING("open_charging", EvtfCategory.FUNCTION_B, true, beta = true),
  OPEN_CLIMATE("open_climate", EvtfCategory.FUNCTION_B, true, beta = true),
  OPEN_CONTROLS("open_controls", EvtfCategory.FUNCTION_B, true, beta = true),
  OPEN_LOCATION("open_location", EvtfCategory.FUNCTION_B, true, beta = true),
  NAVIGATE_HOME("navigate_home", EvtfCategory.FUNCTION_B, true),
  NAVIGATE_WORK("navigate_work", EvtfCategory.FUNCTION_B, true),
  NAVIGATE_ADDRESS("navigate_address", EvtfCategory.FUNCTION_B, true, needsValue = true),
  SHARE_LOCATION("share_location", EvtfCategory.FUNCTION_B, true, needsValue = true),

  LOCK("lock", EvtfCategory.FUNCTION_A, true, beta = true),
  UNLOCK("unlock", EvtfCategory.FUNCTION_A, true, beta = true),
  WAKE("wake", EvtfCategory.FUNCTION_A, true, beta = true),
  CLIMATE_ON("climate_on", EvtfCategory.FUNCTION_A, true, beta = true),
  CLIMATE_OFF("climate_off", EvtfCategory.FUNCTION_A, true, beta = true),
  SET_TEMPERATURE("set_temperature", EvtfCategory.FUNCTION_A, true, needsValue = true, beta = true),
  STEERING_WHEEL_HEATER("steering_wheel_heater", EvtfCategory.FUNCTION_A, true, beta = true),
  DEFROST("defrost", EvtfCategory.FUNCTION_A, true, beta = true),
  CHARGE_START("charge_start", EvtfCategory.FUNCTION_A, true, beta = true),
  CHARGE_STOP("charge_stop", EvtfCategory.FUNCTION_A, true, beta = true),
  CHARGE_LIMIT("charge_limit", EvtfCategory.FUNCTION_A, true, needsValue = true, beta = true),
  CHARGING_AMPS("charging_amps", EvtfCategory.FUNCTION_A, true, needsValue = true, beta = true),
  CHARGE_PORT_OPEN("charge_port_open", EvtfCategory.FUNCTION_A, true, beta = true),
  CHARGE_PORT_CLOSE("charge_port_close", EvtfCategory.FUNCTION_A, true, beta = true),
  TRUNK("trunk", EvtfCategory.FUNCTION_A, true, beta = true),
  FRUNK("frunk", EvtfCategory.FUNCTION_A, true, beta = true),
  VENT_WINDOWS("vent_windows", EvtfCategory.FUNCTION_A, true, beta = true),
  CLOSE_WINDOWS("close_windows", EvtfCategory.FUNCTION_A, true, beta = true),
  HONK("honk", EvtfCategory.FUNCTION_A, true, beta = true),
  FLASH_LIGHTS("flash_lights", EvtfCategory.FUNCTION_A, true, beta = true),
  SENTRY_ON("sentry_on", EvtfCategory.FUNCTION_A, true, beta = true),
  SENTRY_OFF("sentry_off", EvtfCategory.FUNCTION_A, true, beta = true),
  CLIMATE_KEEP("climate_keep", EvtfCategory.FUNCTION_A, true, beta = true),
  DOG_MODE("dog_mode", EvtfCategory.FUNCTION_A, true, beta = true),
  CAMP_MODE("camp_mode", EvtfCategory.FUNCTION_A, true, beta = true),
  CLIMATE_KEEP_OFF("climate_keep_off", EvtfCategory.FUNCTION_A, true, beta = true),
  DEFROST_OFF("defrost_off", EvtfCategory.FUNCTION_A, true, beta = true),
  STEERING_WHEEL_HEATER_OFF("steering_wheel_heater_off", EvtfCategory.FUNCTION_A, true, beta = true),
  BIOWEAPON_ON("bioweapon_on", EvtfCategory.FUNCTION_A, true, beta = true),
  BIOWEAPON_OFF("bioweapon_off", EvtfCategory.FUNCTION_A, true, beta = true),
  OVERHEAT_PROTECTION_ON("overheat_protection_on", EvtfCategory.FUNCTION_A, true, beta = true),
  OVERHEAT_PROTECTION_OFF("overheat_protection_off", EvtfCategory.FUNCTION_A, true, beta = true),
  DOOR_DRIVER_OPEN("door_driver_open", EvtfCategory.FUNCTION_A, true, beta = true),
  DOOR_PASSENGER_OPEN("door_passenger_open", EvtfCategory.FUNCTION_A, true, beta = true),
  TRUNK_CLOSE("trunk_close", EvtfCategory.FUNCTION_A, true, beta = true),
  REMOTE_DRIVE("remote_drive", EvtfCategory.FUNCTION_A, true, beta = true),
  MEDIA_TOGGLE("media_toggle", EvtfCategory.FUNCTION_A, true, beta = true),
  MEDIA_NEXT("media_next", EvtfCategory.FUNCTION_A, true, beta = true),
  MEDIA_PREVIOUS("media_previous", EvtfCategory.FUNCTION_A, true, beta = true),
  // Seat heaters, each seat on its own: value 0 = off, 1 … 3 = level.
  SEAT_HEATER_FRONT_LEFT("seat_heater_fl", EvtfCategory.FUNCTION_A, true, needsValue = true),
  SEAT_HEATER_FRONT_RIGHT("seat_heater_fr", EvtfCategory.FUNCTION_A, true, needsValue = true),
  SEAT_HEATER_REAR_LEFT("seat_heater_rl", EvtfCategory.FUNCTION_A, true, needsValue = true),
  SEAT_HEATER_REAR_CENTER("seat_heater_rc", EvtfCategory.FUNCTION_A, true, needsValue = true),
  SEAT_HEATER_REAR_RIGHT("seat_heater_rr", EvtfCategory.FUNCTION_A, true, needsValue = true),
  // Ventilated front seats: value 0 = off, 1 … 3 = level.
  SEAT_COOLER_FRONT_LEFT("seat_cooler_fl", EvtfCategory.FUNCTION_A, true, needsValue = true),
  SEAT_COOLER_FRONT_RIGHT("seat_cooler_fr", EvtfCategory.FUNCTION_A, true, needsValue = true),
  // Volume: value in tenths (0 … 100 = 0 … 10, the car's scale).
  SET_VOLUME("set_volume", EvtfCategory.FUNCTION_A, true, needsValue = true),
  VOLUME_UP("volume_up", EvtfCategory.FUNCTION_A, true),
  VOLUME_DOWN("volume_down", EvtfCategory.FUNCTION_A, true),
  // Temperature for one side only (°C); the other side keeps its setting.
  SET_TEMPERATURE_DRIVER("set_temperature_driver", EvtfCategory.FUNCTION_A, true, needsValue = true),
  SET_TEMPERATURE_PASSENGER("set_temperature_passenger", EvtfCategory.FUNCTION_A, true, needsValue = true),
  OVERHEAT_PROTECTION_FAN_ONLY("overheat_protection_fan_only", EvtfCategory.FUNCTION_A, true),
  // Automatic seat climate (heating / ventilation chosen by the car) for a front seat: value 1 = on, 0 = off.
  SEAT_AUTO_FRONT_LEFT("seat_auto_fl", EvtfCategory.FUNCTION_A, true, needsValue = true),
  SEAT_AUTO_FRONT_RIGHT("seat_auto_fr", EvtfCategory.FUNCTION_A, true, needsValue = true);

  companion object {
    fun fromId(id: String?): EvtfAction? = entries.firstOrNull { it.id == id }
  }
}
