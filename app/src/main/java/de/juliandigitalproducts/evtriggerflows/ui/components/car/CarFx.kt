package de.juliandigitalproducts.evtriggerflows.ui.components.car

import de.juliandigitalproducts.evtriggerflows.core.EvtfAction

/** What the car drawing shows besides its status: doors and lids that were opened, lights, heating … */
enum class CarEffect {
  DOOR_DRIVER, DOOR_PASSENGER, TRUNK, FRUNK, CHARGE_PORT, WINDOWS, DEFROST, WHEEL_HEAT, BIOWEAPON, CLIMATE,
  CHARGING, SENTRY, MIRRORS_FOLDED,
  // One-shot effects:
  LIGHTS, HONK, WAKE, LOCK, UNLOCK, DRIVE, MEDIA, AIRFLOW,
}

/** A part that is open / on: since when, and until when it is shown (the car doesn't report every part back). */
data class FxToggle(val on: Boolean, val since: Long, val until: Long = Long.MAX_VALUE)

data class CarFxState(
  val toggles: Map<CarEffect, FxToggle> = emptyMap(),
  val pulses: Map<CarEffect, Long> = emptyMap(),
) {
  /** 0 … 1 how far a part is open, animated over [durationMs]. */
  fun openness(effect: CarEffect, now: Long, durationMs: Long = 700): Float {
    val t = toggles[effect] ?: return 0f
    val on = t.on && now < t.until
    val changedAt = if (t.on && now >= t.until) t.until else t.since
    val p = ((now - changedAt).toFloat() / durationMs).coerceIn(0f, 1f)
    val eased = p * p * (3 - 2 * p)
    return if (on) eased else if (t.on || t.since > 0) 1f - eased else 0f
  }

  /** Progress 0 … 1 of a one-shot effect, or null when it isn't running. */
  fun pulse(effect: CarEffect, now: Long, durationMs: Long): Float? {
    val start = pulses[effect] ?: return null
    val p = (now - start).toFloat() / durationMs
    return if (p in 0f..1f) p else null
  }

  /** True when any pulse or transition animation is currently running. */
  fun hasActiveAnimations(now: Long = System.currentTimeMillis()): Boolean {
    val anyPulse = pulses.any { (_, start) -> (now - start) in 0..3500 }
    if (anyPulse) return true
    return toggles.any { (_, t) ->
      (now - t.since) in 0..2000 || (t.until != Long.MAX_VALUE && (now - t.until) in -500..2000)
    }
  }

  fun with(action: EvtfAction, now: Long): CarFxState {
    fun CarFxState.on(e: CarEffect, holdMs: Long = Long.MAX_VALUE) =
      copy(toggles = toggles + (e to FxToggle(true, now, if (holdMs == Long.MAX_VALUE) Long.MAX_VALUE else now + holdMs)))
    fun CarFxState.off(e: CarEffect): CarFxState {
      val current = toggles[e] ?: return this
      if (!current.on || now >= current.until) return this
      return copy(toggles = toggles + (e to FxToggle(false, now)))
    }
    fun CarFxState.pulse(e: CarEffect) = copy(pulses = pulses + (e to now))
    return when (action) {
      EvtfAction.DOOR_DRIVER_OPEN -> on(CarEffect.DOOR_DRIVER, 12_000)
      EvtfAction.DOOR_PASSENGER_OPEN -> on(CarEffect.DOOR_PASSENGER, 12_000)
      EvtfAction.TRUNK -> on(CarEffect.TRUNK, 20_000)
      EvtfAction.TRUNK_CLOSE -> off(CarEffect.TRUNK)
      EvtfAction.FRUNK -> on(CarEffect.FRUNK, 20_000)
      EvtfAction.CHARGE_PORT_OPEN -> on(CarEffect.CHARGE_PORT, 120_000)
      EvtfAction.CHARGE_PORT_CLOSE -> off(CarEffect.CHARGE_PORT)
      EvtfAction.VENT_WINDOWS -> on(CarEffect.WINDOWS)
      EvtfAction.CLOSE_WINDOWS -> off(CarEffect.WINDOWS)
      EvtfAction.DEFROST -> on(CarEffect.DEFROST, 15 * 60_000)
      EvtfAction.DEFROST_OFF -> off(CarEffect.DEFROST)
      EvtfAction.STEERING_WHEEL_HEATER -> on(CarEffect.WHEEL_HEAT, 15 * 60_000)
      EvtfAction.STEERING_WHEEL_HEATER_OFF -> off(CarEffect.WHEEL_HEAT)
      EvtfAction.BIOWEAPON_ON -> on(CarEffect.BIOWEAPON)
      EvtfAction.BIOWEAPON_OFF -> off(CarEffect.BIOWEAPON)
      EvtfAction.CLIMATE_ON, EvtfAction.CLIMATE_KEEP, EvtfAction.DOG_MODE, EvtfAction.CAMP_MODE -> on(CarEffect.CLIMATE)
      EvtfAction.CLIMATE_OFF -> off(CarEffect.CLIMATE)
      EvtfAction.FLASH_LIGHTS -> pulse(CarEffect.LIGHTS)
      EvtfAction.HONK -> pulse(CarEffect.HONK)
      EvtfAction.WAKE -> pulse(CarEffect.WAKE)
      EvtfAction.LOCK -> pulse(CarEffect.LOCK).on(CarEffect.MIRRORS_FOLDED)
      EvtfAction.UNLOCK -> pulse(CarEffect.UNLOCK).off(CarEffect.MIRRORS_FOLDED)
      EvtfAction.CHARGE_START -> on(CarEffect.CHARGING, 10 * 60_000)
      EvtfAction.CHARGE_STOP -> off(CarEffect.CHARGING)
      EvtfAction.SENTRY_ON -> on(CarEffect.SENTRY)
      EvtfAction.SENTRY_OFF -> off(CarEffect.SENTRY)
      EvtfAction.REMOTE_DRIVE -> pulse(CarEffect.DRIVE)
      EvtfAction.MEDIA_TOGGLE, EvtfAction.MEDIA_NEXT, EvtfAction.MEDIA_PREVIOUS,
      EvtfAction.SET_VOLUME, EvtfAction.VOLUME_UP, EvtfAction.VOLUME_DOWN -> pulse(CarEffect.MEDIA)
      EvtfAction.SET_TEMPERATURE, EvtfAction.SET_TEMPERATURE_DRIVER, EvtfAction.SET_TEMPERATURE_PASSENGER,
      EvtfAction.OVERHEAT_PROTECTION_ON, EvtfAction.OVERHEAT_PROTECTION_FAN_ONLY,
      EvtfAction.SEAT_COOLER_FRONT_LEFT, EvtfAction.SEAT_COOLER_FRONT_RIGHT -> pulse(CarEffect.AIRFLOW)
      else -> this
    }
  }
}
