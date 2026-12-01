package de.juliandigitalproducts.evtriggerflows.action

import android.content.Context
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.automation.Notifier
import de.juliandigitalproducts.evtriggerflows.core.Availability
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.Unavailable

/** Short texts for [Unavailable]: the app's snackbars and the watch's result toast use the same words. */
object UnavailableText {
  fun res(reason: Unavailable): Int = when (reason) {
    Unavailable.BLE_FEATURES_OFF -> R.string.tile_blocked_ble_features
    Unavailable.NO_VEHICLE -> R.string.tile_blocked_no_vehicle
    Unavailable.BLUETOOTH_OFF -> R.string.tile_blocked_bluetooth
    Unavailable.OUT_OF_RANGE -> R.string.tile_blocked_not_reachable
  }

  /** A short hint for small screens (the watch); other failures keep their full text. */
  fun short(context: Context, failure: CommandResult.Failure): String =
    Availability.fromFailure(failure)?.let { context.getString(res(it)) } ?: Notifier.failureText(context, failure)
}
