package de.juliandigitalproducts.evtriggerflows.core

/** Where a command request came from. Decided by EV Trigger Flows itself, never taken from an intent extra. */
enum class TriggerSource {
  /** A tap inside the EV Trigger Flows app (the UI already ran its confirmation / biometric flow). */
  IN_APP,

  /** The user confirmed the command on EV Trigger Flows's confirmation screen. */
  CONFIRMED,

  /** EV Trigger Flows's own shortcuts, widgets, Samsung Routines (via those shortcuts) or Tasker with the token. */
  TRUSTED,

  /** EV Trigger Flows's own watch app (same signing key); critical actions are confirmed on the watch. */
  WATCH,

  /** An NFC tag written by EV Trigger Flows (its token is readable by anyone holding the tag). */
  NFC,

  /** Proximity unlock: EV Trigger Flows itself noticed the phone walking up to the car (only ever unlocks). */
  PROXIMITY,

  /** Anything else: other apps, links, foreign tags. */
  EXTERNAL,
}

sealed interface PolicyDecision {
  data object Allow : PolicyDecision

  /** Ask the user first (notification → confirmation screen). */
  data object Confirm : PolicyDecision

  data class Deny(val reason: DenyReason) : PolicyDecision
}

enum class DenyReason { INACTIVE, BLE_DISABLED, PHONE_LOCKED, NOT_ALLOWED_EXTERNAL }

/**
 * Who may run what. BLE ("Function A") actions are gated by source, lock state and the automation
 * settings; Basic ("Function B") actions only open apps/links and are always allowed while EV Trigger Flows is active.
 */
object ActionPolicy {

  /** Actions that physically open the car (or switch its guard off). */
  val critical: Set<EvtfAction> = setOf(
    EvtfAction.UNLOCK,
    EvtfAction.CHARGE_PORT_OPEN,
    EvtfAction.TRUNK,
    EvtfAction.FRUNK,
    EvtfAction.VENT_WINDOWS,
    EvtfAction.SENTRY_OFF,
    EvtfAction.DOOR_DRIVER_OPEN,
    EvtfAction.DOOR_PASSENGER_OPEN,
    EvtfAction.REMOTE_DRIVE,
  )

  /** Actions eligible for direct execution without confirmation. Remote drive can never be executed directly. */
  val criticalDirectAllowed: Set<EvtfAction> = critical - EvtfAction.REMOTE_DRIVE

  fun isCritical(action: EvtfAction): Boolean = action in critical

  /**
   * True if running [action] really talks to the car, so Bluetooth permissions, the adapter and the
   * BLE checks matter. Basic actions only open apps; the demo mode only changes the made-up car.
   */
  fun needsBluetooth(action: EvtfAction, settings: EvtfSettings): Boolean =
    action.category == EvtfCategory.FUNCTION_A && !settings.demoMode

  fun decide(
    action: EvtfAction,
    source: TriggerSource,
    phoneLocked: Boolean,
    settings: EvtfSettings,
  ): PolicyDecision {
    if (!settings.active && source != TriggerSource.IN_APP && source != TriggerSource.CONFIRMED) {
      return PolicyDecision.Deny(DenyReason.INACTIVE)
    }
    if (action.category == EvtfCategory.FUNCTION_B) {
      // Basic actions only open apps. Those that take a caller-supplied value (an address sent to the car, a
      // location shared) are not free for every other app: they need the allow-list like BLE actions.
      return if (source == TriggerSource.EXTERNAL && action.needsValue && action.id !in settings.externalActionIds) {
        PolicyDecision.Deny(DenyReason.NOT_ALLOWED_EXTERNAL)
      } else PolicyDecision.Allow
    }
    // The demo sends nothing, so it needs neither the Bluetooth switch nor Bluetooth itself.
    if (!settings.experimentalBle && !settings.demoMode) return PolicyDecision.Deny(DenyReason.BLE_DISABLED)

    val critical = isCritical(action)
    return when (source) {
      TriggerSource.IN_APP, TriggerSource.CONFIRMED -> PolicyDecision.Allow

      // The watch confirms critical actions itself (and only sends them from a secured watch). The phone's own
      // rules still apply: while the phone is locked a critical action only runs when that is allowed, otherwise
      // it is confirmed on the phone. Remote drive is always confirmed.
      TriggerSource.WATCH ->
        if (critical) {
          if (action != EvtfAction.REMOTE_DRIVE && (!phoneLocked || settings.criticalDirectWhenLocked)) PolicyDecision.Allow
          else PolicyDecision.Confirm
        } else if (!phoneLocked || settings.automationWhenLocked) PolicyDecision.Allow
        else PolicyDecision.Deny(DenyReason.PHONE_LOCKED)

      TriggerSource.TRUSTED ->
        if (!critical) {
          if (!phoneLocked || settings.automationWhenLocked) PolicyDecision.Allow
          else PolicyDecision.Deny(DenyReason.PHONE_LOCKED)
        } else if (action != EvtfAction.REMOTE_DRIVE && action.id in settings.criticalDirectIds && (!phoneLocked || settings.criticalDirectWhenLocked)) {
          PolicyDecision.Allow
        } else {
          PolicyDecision.Confirm
        }

      // Walking up to the car: unlock straight away while the phone is unlocked (or when allowed while locked),
      // otherwise ask. Nothing but unlocking is ever triggered this way.
      TriggerSource.PROXIMITY ->
        if (action != EvtfAction.UNLOCK || !settings.proximityUnlock) PolicyDecision.Deny(DenyReason.NOT_ALLOWED_EXTERNAL)
        else if (!phoneLocked || settings.proximityWhenLocked) PolicyDecision.Allow
        else PolicyDecision.Confirm

      // A tag can be read and copied by anyone: never open the car straight from a tag.
      TriggerSource.NFC ->
        if (critical) PolicyDecision.Confirm
        else if (!phoneLocked || settings.automationWhenLocked) PolicyDecision.Allow
        else PolicyDecision.Deny(DenyReason.PHONE_LOCKED)

      TriggerSource.EXTERNAL ->
        if (critical || action.id !in settings.externalActionIds) PolicyDecision.Deny(DenyReason.NOT_ALLOWED_EXTERNAL)
        else if (phoneLocked) PolicyDecision.Deny(DenyReason.PHONE_LOCKED)
        else PolicyDecision.Allow
    }
  }

  /** Allowed value range for actions that take a number, or null if the action takes free text / nothing. */
  fun valueRange(action: EvtfAction): IntRange? = when (action) {
    EvtfAction.CHARGE_LIMIT -> 50..100
    EvtfAction.CHARGING_AMPS -> 1..48
    EvtfAction.SET_TEMPERATURE, EvtfAction.SET_TEMPERATURE_DRIVER, EvtfAction.SET_TEMPERATURE_PASSENGER -> 15..28
    EvtfAction.SEAT_HEATER_FRONT_LEFT, EvtfAction.SEAT_HEATER_FRONT_RIGHT, EvtfAction.SEAT_HEATER_REAR_LEFT,
    EvtfAction.SEAT_HEATER_REAR_CENTER, EvtfAction.SEAT_HEATER_REAR_RIGHT,
    EvtfAction.SEAT_COOLER_FRONT_LEFT, EvtfAction.SEAT_COOLER_FRONT_RIGHT -> 0..3
    EvtfAction.SET_VOLUME -> 0..100
    EvtfAction.SEAT_AUTO_FRONT_LEFT, EvtfAction.SEAT_AUTO_FRONT_RIGHT -> 0..1
    else -> null
  }

  /** Parses and range-checks a numeric value; null if the action needs a number and [value] isn't a valid one. */
  fun parseValue(action: EvtfAction, value: String?): Int? {
    val range = valueRange(action) ?: return null
    val number = value?.trim()?.replace(',', '.')?.toDoubleOrNull()?.let { Math.round(it).toInt() } ?: return null
    return number.takeIf { it in range }
  }
}
