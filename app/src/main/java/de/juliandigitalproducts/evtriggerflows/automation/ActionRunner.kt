package de.juliandigitalproducts.evtriggerflows.automation

import android.content.Context
import com.google.android.gms.wearable.Wearable
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import kotlinx.coroutines.flow.first
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.action.CommandDispatcher
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.VehicleSelection
import de.juliandigitalproducts.evtriggerflows.core.WearContract
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore

/** Runs an [ActionRequest] outside the UI (service or worker) and reports back to the watch if needed. */
object ActionRunner {
  suspend fun execute(context: Context, request: ActionRequest): CommandResult {
    val action = request.action ?: return CommandResult.Failure("unknown action")
    val store = EvtfStore.get(context)
    val settings = store.settings.first()
    val vehicles = store.vehicles.first()
    // A request that names a vehicle never falls back to another car (e.g. a deleted vehicle's id).
    val vehicle = VehicleSelection.pick(vehicles, request.vehicleId, store.selectedVehicleId.first())
    val result = CommandDispatcher.run(context, action, vehicle, settings, request.value, request.source, request.vehicleId)
    request.replyNode?.let { replyToWatch(context, it, action.id, result) }
    return result
  }

  private fun replyToWatch(context: Context, node: String, actionId: String, result: CommandResult) {
    val label = de.juliandigitalproducts.evtriggerflows.core.EvtfAction.fromId(actionId)?.let { context.getString(ActionInfo.labelRes(it)) } ?: actionId
    val text = when (result) {
      is CommandResult.Success -> "1|$label"
      is CommandResult.NotImplemented -> "0|$label"
      // The watch shows a toast: keep it short ("Bluetooth is off.", "Vehicle not in range.").
      is CommandResult.Failure -> "0|$label: ${de.juliandigitalproducts.evtriggerflows.action.UnavailableText.short(context, result)}"
    }
    runBestEffort("send command result") { Wearable.getMessageClient(context).sendMessage(node, WearContract.MSG_RESULT, text.toByteArray()) }
  }
}
