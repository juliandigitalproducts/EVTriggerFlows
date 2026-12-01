package de.juliandigitalproducts.evtriggerflows.action

import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction

object ActionInfo {
  fun labelRes(action: EvtfAction): Int = when (action) {
    EvtfAction.OPEN_TESLA_APP -> R.string.a_open_tesla_app
    EvtfAction.OPEN_CHARGING -> R.string.a_open_charging
    EvtfAction.OPEN_CLIMATE -> R.string.a_open_climate
    EvtfAction.OPEN_CONTROLS -> R.string.a_open_controls
    EvtfAction.OPEN_LOCATION -> R.string.a_open_location
    EvtfAction.NAVIGATE_HOME -> R.string.a_navigate_home
    EvtfAction.NAVIGATE_WORK -> R.string.a_navigate_work
    EvtfAction.NAVIGATE_ADDRESS -> R.string.a_navigate_address
    EvtfAction.SHARE_LOCATION -> R.string.a_share_location
    EvtfAction.WAKE -> R.string.a_wake
    EvtfAction.LOCK -> R.string.a_lock
    EvtfAction.UNLOCK -> R.string.a_unlock
    EvtfAction.CLIMATE_ON -> R.string.a_climate_on
    EvtfAction.CLIMATE_OFF -> R.string.a_climate_off
    EvtfAction.SET_TEMPERATURE -> R.string.a_set_temperature
    EvtfAction.STEERING_WHEEL_HEATER -> R.string.a_steering_wheel_heater
    EvtfAction.DEFROST -> R.string.a_defrost
    EvtfAction.CHARGE_START -> R.string.a_charge_start
    EvtfAction.CHARGE_STOP -> R.string.a_charge_stop
    EvtfAction.CHARGE_LIMIT -> R.string.a_charge_limit
    EvtfAction.CHARGING_AMPS -> R.string.a_charging_amps
    EvtfAction.CHARGE_PORT_OPEN -> R.string.a_charge_port_open
    EvtfAction.CHARGE_PORT_CLOSE -> R.string.a_charge_port_close
    EvtfAction.TRUNK -> R.string.a_trunk
    EvtfAction.FRUNK -> R.string.a_frunk
    EvtfAction.VENT_WINDOWS -> R.string.a_vent_windows
    EvtfAction.CLOSE_WINDOWS -> R.string.a_close_windows
    EvtfAction.HONK -> R.string.a_honk
    EvtfAction.FLASH_LIGHTS -> R.string.a_flash_lights
    EvtfAction.SENTRY_ON -> R.string.a_sentry_on
    EvtfAction.SENTRY_OFF -> R.string.a_sentry_off
    EvtfAction.CLIMATE_KEEP -> R.string.a_climate_keep
    EvtfAction.DOG_MODE -> R.string.a_dog_mode
    EvtfAction.CAMP_MODE -> R.string.a_camp_mode
    EvtfAction.CLIMATE_KEEP_OFF -> R.string.a_climate_keep_off
    EvtfAction.DEFROST_OFF -> R.string.a_defrost_off
    EvtfAction.STEERING_WHEEL_HEATER_OFF -> R.string.a_steering_wheel_heater_off
    EvtfAction.BIOWEAPON_ON -> R.string.a_bioweapon_on
    EvtfAction.BIOWEAPON_OFF -> R.string.a_bioweapon_off
    EvtfAction.OVERHEAT_PROTECTION_ON -> R.string.a_overheat_protection_on
    EvtfAction.OVERHEAT_PROTECTION_OFF -> R.string.a_overheat_protection_off
    EvtfAction.DOOR_DRIVER_OPEN -> R.string.a_door_driver_open
    EvtfAction.DOOR_PASSENGER_OPEN -> R.string.a_door_passenger_open
    EvtfAction.TRUNK_CLOSE -> R.string.a_trunk_close
    EvtfAction.REMOTE_DRIVE -> R.string.a_remote_drive
    EvtfAction.MEDIA_TOGGLE -> R.string.a_media_toggle
    EvtfAction.MEDIA_NEXT -> R.string.a_media_next
    EvtfAction.MEDIA_PREVIOUS -> R.string.a_media_previous
    EvtfAction.SEAT_HEATER_FRONT_LEFT -> R.string.a_seat_heater_fl
    EvtfAction.SEAT_HEATER_FRONT_RIGHT -> R.string.a_seat_heater_fr
    EvtfAction.SEAT_HEATER_REAR_LEFT -> R.string.a_seat_heater_rl
    EvtfAction.SEAT_HEATER_REAR_CENTER -> R.string.a_seat_heater_rc
    EvtfAction.SEAT_HEATER_REAR_RIGHT -> R.string.a_seat_heater_rr
    EvtfAction.SEAT_COOLER_FRONT_LEFT -> R.string.a_seat_cooler_fl
    EvtfAction.SEAT_COOLER_FRONT_RIGHT -> R.string.a_seat_cooler_fr
    EvtfAction.SET_VOLUME -> R.string.a_set_volume
    EvtfAction.VOLUME_UP -> R.string.a_volume_up
    EvtfAction.VOLUME_DOWN -> R.string.a_volume_down
    EvtfAction.SET_TEMPERATURE_DRIVER -> R.string.a_set_temperature_driver
    EvtfAction.SET_TEMPERATURE_PASSENGER -> R.string.a_set_temperature_passenger
    EvtfAction.OVERHEAT_PROTECTION_FAN_ONLY -> R.string.a_overheat_protection_fan_only
    EvtfAction.SEAT_AUTO_FRONT_LEFT -> R.string.a_seat_auto_fl
    EvtfAction.SEAT_AUTO_FRONT_RIGHT -> R.string.a_seat_auto_fr
  }
}
