package de.juliandigitalproducts.evtriggerflows.core

/** Shared Data Layer paths/keys for phone <-> watch sync. */
object WearContract {
  const val PATH_CONFIG = "/evtf/config"
  const val PATH_STATUS = "/evtf/status"
  const val MSG_RUN = "/evtf/run"
  /** Phone → watch: "1|label" on success, "0|label: reason" on failure. */
  const val MSG_RESULT = "/evtf/result"
  /** Capability the phone app advertises, so the watch sends commands only to the phone running EV Trigger Flows. */
  const val CAPABILITY_PHONE = "evtf_phone"
  /** Capability the watch app advertises, so the phone can tell whether EV Trigger Flows is installed on the watch. */
  const val CAPABILITY_WATCH = "evtf_watch"

  /** Phone → watch: one of the WATCH_CMD_* commands. The watch answers with [MSG_WATCH_STATE]. */
  const val MSG_WATCH_COMMAND = "/evtf/watch/command"
  /** Watch → phone: an encoded [WatchState]. */
  const val MSG_WATCH_STATE = "/evtf/watch/state"
  const val WATCH_CMD_STATE = "state"
  const val WATCH_CMD_PROBE = "probe"
  const val WATCH_CMD_PAIR = "pair"
  const val WATCH_CMD_DIRECT_ON = "direct_on"
  const val WATCH_CMD_DIRECT_OFF = "direct_off"
  const val WATCH_CMD_KEYCARD_ON = "keycard_on"
  const val WATCH_CMD_KEYCARD_OFF = "keycard_off"

  /** Watch → phone: open the watch-pairing assistant (fallback when the watch can't open it directly). */
  const val MSG_OPEN_WEAR_PAIR = "/evtf/phone/open_wear_pair"
  /** Deep link the watch opens on the phone (RemoteActivityHelper) to show the watch-pairing assistant. */
  const val DEEP_LINK_WEAR_PAIR = "evtf://wear-pair"

  const val KEY_ACTION_IDS = "action_ids"
  const val KEY_ACTION_LABELS = "action_labels"
  const val KEY_UPDATED = "updated"

  /** VIN + name of the vehicle selected on the phone, so the watch can act without VIN entry. */
  const val KEY_VIN = "vin"

  const val KEY_BATTERY = "battery"
  const val KEY_RANGE = "range"
  const val KEY_CHARGING = "charging"
  const val KEY_LOCKED = "locked"
  const val KEY_VEHICLE = "vehicle"
  const val KEY_INSIDE = "inside"
  const val KEY_OUTSIDE = "outside"
  const val KEY_CLIMATE = "climate"
  /** The whole VehicleSnapshot as JSON (charging power, time to full, energy added, seats …). */
  const val KEY_SNAPSHOT = "snapshot"

  /** Tiles on the watch's first screen (4 or 7). */
  const val KEY_GRID = "grid"
  /** Actions for the watch-face complications "EV Trigger Flows action 1 … [COMPLICATION_SLOTS]". */
  const val KEY_COMPLICATION_IDS = "complication_ids"
  const val KEY_COMPLICATION_LABELS = "complication_labels"
  const val COMPLICATION_SLOTS = 4
  val DEFAULT_COMPLICATION_IDS = listOf("lock", "unlock", "climate_on", "flash_lights")

  const val GRID_SMALL = 4
  const val GRID_LARGE = 7
}
