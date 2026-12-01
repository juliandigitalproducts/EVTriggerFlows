package de.juliandigitalproducts.evtriggerflows.core.ble

import de.juliandigitalproducts.evtriggerflows.core.EvtfAction

internal data class Command(val domain: Int, val payload: ByteArray)

internal object Commands {

  /**
   * The command for [action]. [climate] is the car's current temperature setting (driver to passenger), needed
   * to change one side without touching the other.
   */
  fun forAction(action: EvtfAction, value: Int?, climate: Pair<Float, Float>? = null): Command? = when (action) {
    EvtfAction.WAKE -> vcsecRke(30)
    EvtfAction.LOCK -> vcsecRke(1)
    EvtfAction.UNLOCK -> vcsecRke(0)
    EvtfAction.TRUNK -> vcsecClosure(field = 5, move = 1)
    EvtfAction.FRUNK -> vcsecClosure(field = 6, move = 1)

    EvtfAction.CLIMATE_ON -> infotainment(10, buildProto { bool(1, true) })
    EvtfAction.CLIMATE_OFF -> infotainment(10, buildProto { bool(1, false) })
    EvtfAction.STEERING_WHEEL_HEATER -> infotainment(13, buildProto { bool(1, true) })
    EvtfAction.CHARGE_START -> infotainment(6, buildProto { message(2, ByteArray(0)) })
    EvtfAction.CHARGE_STOP -> infotainment(6, buildProto { message(5, ByteArray(0)) })
    EvtfAction.CHARGE_LIMIT -> value?.let { infotainment(5, buildProto { varint(1, it.toLong()) }) }
    EvtfAction.CHARGING_AMPS -> value?.let { infotainment(43, buildProto { varint(1, it.toLong()) }) }
    EvtfAction.SET_TEMPERATURE -> value?.let {
      infotainment(14, buildProto { float(6, it.toFloat()); float(7, it.toFloat()) })
    }
    EvtfAction.DEFROST -> infotainment(12, buildProto { bool(1, true) })
    EvtfAction.CHARGE_PORT_OPEN -> infotainment(62, ByteArray(0))
    EvtfAction.CHARGE_PORT_CLOSE -> infotainment(61, ByteArray(0))
    EvtfAction.VENT_WINDOWS -> infotainment(34, buildProto { message(3, ByteArray(0)) })
    EvtfAction.CLOSE_WINDOWS -> infotainment(34, buildProto { message(4, ByteArray(0)) })
    EvtfAction.HONK -> infotainment(27, ByteArray(0))
    EvtfAction.FLASH_LIGHTS -> infotainment(26, ByteArray(0))
    EvtfAction.SENTRY_ON -> infotainment(30, buildProto { bool(1, true) })
    EvtfAction.SENTRY_OFF -> infotainment(30, buildProto { bool(1, false) })
    EvtfAction.CLIMATE_KEEP -> infotainment(44, buildProto { enum(1, 1) })
    EvtfAction.DOG_MODE -> infotainment(44, buildProto { enum(1, 2) })
    EvtfAction.CAMP_MODE -> infotainment(44, buildProto { enum(1, 3) })
    EvtfAction.CLIMATE_KEEP_OFF -> infotainment(44, buildProto { enum(1, 0) })
    EvtfAction.DEFROST_OFF -> infotainment(12, buildProto { bool(1, false) })
    EvtfAction.STEERING_WHEEL_HEATER_OFF -> infotainment(13, buildProto { bool(1, false) })
    EvtfAction.BIOWEAPON_ON -> infotainment(35, buildProto { bool(1, true) })
    EvtfAction.BIOWEAPON_OFF -> infotainment(35, buildProto { bool(1, false) })
    EvtfAction.OVERHEAT_PROTECTION_ON -> infotainment(50, buildProto { bool(1, true) })
    EvtfAction.OVERHEAT_PROTECTION_OFF -> infotainment(50, buildProto { bool(1, false) })
    // ClosureMoveRequest: 1 front driver door, 2 front passenger door, 5 rear trunk; move type 3 OPEN, 4 CLOSE.
    // Opening a door releases its latch; not every model supports it.
    EvtfAction.DOOR_DRIVER_OPEN -> vcsecClosure(field = 1, move = 3)
    EvtfAction.DOOR_PASSENGER_OPEN -> vcsecClosure(field = 2, move = 3)
    EvtfAction.TRUNK_CLOSE -> vcsecClosure(field = 5, move = 4)
    // RKE_ACTION_REMOTE_DRIVE: keyless driving for about two minutes.
    EvtfAction.REMOTE_DRIVE -> vcsecRke(20)
    EvtfAction.MEDIA_TOGGLE -> infotainment(15, ByteArray(0))
    EvtfAction.MEDIA_NEXT -> infotainment(19, ByteArray(0))
    EvtfAction.MEDIA_PREVIOUS -> infotainment(20, ByteArray(0))
    // HvacSeatHeaterActions: one HvacSeatHeaterAction with a level (2 off, 3 low, 4 medium, 5 high) and a seat.
    EvtfAction.SEAT_HEATER_FRONT_LEFT -> value?.let { seatHeater(7, it) }
    EvtfAction.SEAT_HEATER_FRONT_RIGHT -> value?.let { seatHeater(8, it) }
    EvtfAction.SEAT_HEATER_REAR_LEFT -> value?.let { seatHeater(9, it) }
    EvtfAction.SEAT_HEATER_REAR_CENTER -> value?.let { seatHeater(11, it) }
    EvtfAction.SEAT_HEATER_REAR_RIGHT -> value?.let { seatHeater(12, it) }
    // HvacSeatCoolerActions: level 1 off … 4 high, position 1 front left / 2 front right.
    EvtfAction.SEAT_COOLER_FRONT_LEFT -> value?.let { seatCooler(1, it) }
    EvtfAction.SEAT_COOLER_FRONT_RIGHT -> value?.let { seatCooler(2, it) }
    // MediaUpdateVolume: absolute volume 0 … 10 (field 3), or a step up / down (field 1, sint32).
    EvtfAction.SET_VOLUME -> value?.takeIf { it in 0..100 }?.let { infotainment(16, buildProto { float(3, it / 10f) }) }
    EvtfAction.VOLUME_UP -> infotainment(16, buildProto { varint(1, zigzag(1)) })
    EvtfAction.VOLUME_DOWN -> infotainment(16, buildProto { varint(1, zigzag(-1)) })
    EvtfAction.SET_TEMPERATURE_DRIVER -> value?.let { temperatures(it.toFloat(), climate?.second ?: it.toFloat()) }
    EvtfAction.SET_TEMPERATURE_PASSENGER -> value?.let { temperatures(climate?.first ?: it.toFloat(), it.toFloat()) }
    // AutoSeatClimateAction: CarSeat { on = 1, seat_position = 2 (1 front left, 2 front right) }.
    EvtfAction.SEAT_AUTO_FRONT_LEFT -> value?.takeIf { it in 0..1 }?.let { autoSeat(1, it == 1) }
    EvtfAction.SEAT_AUTO_FRONT_RIGHT -> value?.takeIf { it in 0..1 }?.let { autoSeat(2, it == 1) }
    EvtfAction.OVERHEAT_PROTECTION_FAN_ONLY -> infotainment(50, buildProto { bool(1, true); bool(2, true) })
    else -> null
  }

  private fun seatHeater(seatField: Int, level: Int): Command? {
    if (level !in 0..3) return null
    val action = buildProto { message(2 + level, ByteArray(0)); message(seatField, ByteArray(0)) }
    return infotainment(36, buildProto { message(1, action) })
  }

  private fun seatCooler(position: Int, level: Int): Command? {
    if (level !in 0..3) return null
    return infotainment(49, buildProto { message(1, buildProto { enum(1, level + 1); enum(2, position) }) })
  }

  private fun autoSeat(position: Int, on: Boolean) =
    infotainment(48, buildProto { message(1, buildProto { bool(1, on); enum(2, position) }) })

  private fun temperatures(driver: Float, passenger: Float) =
    infotainment(14, buildProto { float(6, driver); float(7, passenger) })

  private fun zigzag(n: Int): Long = ((n shl 1) xor (n shr 31)).toLong() and 0xFFFFFFFFL

  private fun vcsecRke(action: Int) =
    Command(Domain.VEHICLE_SECURITY, buildProto { enum(2, action) })

  private fun vcsecClosure(field: Int, move: Int) =
    Command(
      Domain.VEHICLE_SECURITY,
      buildProto { message(4, buildProto { enum(field, move) }) },
    )

  private fun infotainment(vehicleActionField: Int, submessage: ByteArray) =
    Command(
      Domain.INFOTAINMENT,
      buildProto { message(2, buildProto { message(vehicleActionField, submessage) }) },
    )

  fun statusRequest(): Command =
    Command(Domain.VEHICLE_SECURITY, buildProto { message(1, buildProto { enum(1, 0) }) })

  /** GetVehicleData categories (car_server.proto): charge, climate, closures. */
  const val DATA_CHARGE = 2
  const val DATA_CLIMATE = 3
  const val DATA_CLOSURES = 8
  const val DATA_MEDIA = 15
  val ONE_SIDE_TEMPERATURE = setOf(EvtfAction.SET_TEMPERATURE_DRIVER, EvtfAction.SET_TEMPERATURE_PASSENGER)
  val STATUS_CATEGORIES = listOf(DATA_CHARGE, DATA_CLIMATE, DATA_CLOSURES, DATA_MEDIA)

  /**
   * Vehicle data for one category. Over BLE the whole answer must fit in one message: asking for several
   * categories at once fails with fault 25 (response size exceeds MTU), so callers ask one by one.
   */
  fun vehicleData(category: Int): Command =
    Command(
      Domain.INFOTAINMENT,
      buildProto {
        message(2, buildProto {
          message(1, buildProto { message(category, ByteArray(0)) })
        })
      },
    )
}
