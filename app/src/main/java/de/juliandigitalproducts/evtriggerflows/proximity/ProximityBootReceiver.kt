package de.juliandigitalproducts.evtriggerflows.proximity

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.AppScope
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.core.VehicleSelection

/** Restarts proximity unlock after a reboot or an app update, if it is turned on. */
class ProximityBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
    val pending = goAsync()
    // AppScope logs a failure (e.g. unreadable settings) instead of crashing; finally still ends the broadcast.
    AppScope.background.launch {
      try {
        val store = EvtfStore.get(context)
        val settings = store.settings.first()
        val vehicles = store.vehicles.first()
        val id = store.selectedVehicleId.first()
        ProximityService.sync(context, settings, VehicleSelection.selected(vehicles, id))
      } finally {
        pending.finish()
      }
    }
  }
}
