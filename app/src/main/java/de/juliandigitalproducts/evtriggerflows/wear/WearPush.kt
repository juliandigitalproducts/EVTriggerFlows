package de.juliandigitalproducts.evtriggerflows.wear

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.VehicleSnapshot
import de.juliandigitalproducts.evtriggerflows.core.WearContract
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort

object WearPush {
  fun pushConfig(
    context: Context,
    actions: List<EvtfAction>,
    vin: String = "",
    vehicleName: String = "",
    grid: Int = WearContract.GRID_SMALL,
    complications: List<EvtfAction> = emptyList(),
  ) {
    val ids = ArrayList(actions.map { it.id })
    val labels = ArrayList(actions.map { context.getString(ActionInfo.labelRes(it)) })
    val request = PutDataMapRequest.create(WearContract.PATH_CONFIG).apply {
      dataMap.putStringArrayList(WearContract.KEY_ACTION_IDS, ids)
      dataMap.putStringArrayList(WearContract.KEY_ACTION_LABELS, labels)
      dataMap.putInt(WearContract.KEY_GRID, grid)
      dataMap.putStringArrayList(WearContract.KEY_COMPLICATION_IDS, ArrayList(complications.map { it.id }))
      dataMap.putStringArrayList(WearContract.KEY_COMPLICATION_LABELS, ArrayList(complications.map { context.getString(ActionInfo.labelRes(it)) }))
      dataMap.putString(WearContract.KEY_VIN, vin)
      dataMap.putString(WearContract.KEY_VEHICLE, vehicleName)
      dataMap.putLong(WearContract.KEY_UPDATED, System.currentTimeMillis())
    }.asPutDataRequest().setUrgent()
    runBestEffort("send watch configuration") { Wearable.getDataClient(context).putDataItem(request) }
  }

  fun pushStatus(context: Context, snapshot: VehicleSnapshot, vehicleName: String) {
    val request = PutDataMapRequest.create(WearContract.PATH_STATUS).apply {
      dataMap.putInt(WearContract.KEY_BATTERY, snapshot.batteryPercent)
      dataMap.putInt(WearContract.KEY_RANGE, snapshot.rangeKm)
      dataMap.putBoolean(WearContract.KEY_CHARGING, snapshot.charging)
      dataMap.putFloat(WearContract.KEY_INSIDE, snapshot.insideTempC)
      dataMap.putFloat(WearContract.KEY_OUTSIDE, snapshot.outsideTempC)
      dataMap.putBoolean(WearContract.KEY_CLIMATE, snapshot.climateOn)
      snapshot.locked?.let { dataMap.putBoolean(WearContract.KEY_LOCKED, it) } ?: dataMap.remove(WearContract.KEY_LOCKED)
      dataMap.putString(WearContract.KEY_VEHICLE, vehicleName)
      dataMap.putLong(WearContract.KEY_UPDATED, snapshot.updatedAt)
      dataMap.putString(WearContract.KEY_SNAPSHOT, kotlinx.serialization.json.Json.encodeToString(VehicleSnapshot.serializer(), snapshot))
    }.asPutDataRequest().setUrgent()
    runBestEffort("send watch status") { Wearable.getDataClient(context).putDataItem(request) }
  }
}
