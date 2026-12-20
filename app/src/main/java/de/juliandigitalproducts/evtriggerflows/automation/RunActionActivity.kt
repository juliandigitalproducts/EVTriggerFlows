package de.juliandigitalproducts.evtriggerflows.automation

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.action.CommandDispatcher
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.core.IntentContract
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.shortcut.ShortcutSync
import de.juliandigitalproducts.evtriggerflows.core.VehicleSelection

/**
 * Exported entry point for EV Trigger Flows shortcuts (also what Samsung Routines starts), widgets, NFC tags and other
 * apps. It only decides the trust level from the token, then hands off and closes immediately:
 * BLE actions run in [CommandService], Basic actions open their target right away, delayed ones are scheduled.
 */
class RunActionActivity : ComponentActivity() {
  private var pending: ActionRequest? = null

  private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
    val request = pending
    pending = null
    if (request != null && de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.hasBlePermission(this)) {
      ActionLauncher.runNow(this, request)
    } else {
      Toast.makeText(this, R.string.fail_permission, Toast.LENGTH_LONG).show()
    }
    finish()
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (savedInstanceState != null) {
      // Recreated while the permission dialog was open: keep the request that waits for it.
      pending = savedInstanceState.getBundle(KEY_PENDING)?.let { b ->
        ActionRequest.from(android.content.Intent().putExtras(b))
      }
      // Without a waiting request the first instance was stopped before it finished (its coroutine was cancelled):
      // handle the intent again below, otherwise this invisible activity would never close.
      if (pending != null) return
    }

    val data = intent.data
    val actionId = intent.getStringExtra(IntentContract.EXTRA_ACTION_ID) ?: data?.getQueryParameter("action")
    val value = intent.getStringExtra(IntentContract.EXTRA_VALUE) ?: data?.getQueryParameter("value")
    val vehicleId = intent.getStringExtra(IntentContract.EXTRA_VEHICLE_ID) ?: data?.getQueryParameter("vehicle")
    val delayMs = intent.getLongExtra(IntentContract.EXTRA_DELAY_MS, 0L)
    val extraToken = intent.getStringExtra(IntentContract.EXTRA_TOKEN)
    val uriToken = data?.getQueryParameter("token")

    lifecycleScope.launch {
      val store = EvtfStore.get(this@RunActionActivity)
      val source = store.resolveSource(actionId, extraToken, uriToken, value)

      if (actionId == IntentContract.ACTION_ID_SET_ACTIVE || actionId == IntentContract.ACTION_ID_SET_PASSIVE) {
        setActive(store, source, actionId == IntentContract.ACTION_ID_SET_ACTIVE)
        finish()
        return@launch
      }

      val action = EvtfAction.fromId(actionId)
      if (action == null) {
        finish()
        return@launch
      }
      val request = ActionRequest(action.id, source, value, vehicleId)

      if (delayMs > 0) {
        ActionLauncher.schedule(this@RunActionActivity, request, delayMs)
        val minutes = ((delayMs + 59_999) / 60_000).toInt()
        Toast.makeText(this@RunActionActivity, getString(R.string.scheduled_in, minutes), Toast.LENGTH_SHORT).show()
        finish()
        return@launch
      }

      if (action.category == EvtfCategory.FUNCTION_B) {
        // Visible activity: Android lets us open the target app directly.
        val settings = store.settings.first()
        val vehicles = store.vehicles.first()
        val vehicle = VehicleSelection.pick(vehicles, vehicleId, store.selectedVehicleId.first())
        CommandDispatcher.run(this@RunActionActivity, action, vehicle, settings, value, source, vehicleId)
        finish()
        return@launch
      }

      // The demo sends nothing: no Bluetooth permission needed.
      val needsBluetooth = de.juliandigitalproducts.evtriggerflows.core.ActionPolicy.needsBluetooth(action, store.settings.first())
      if (needsBluetooth && !TeslaController.hasBlePermission(this@RunActionActivity)) {
        pending = request
        permissionLauncher.launch(de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController.BLE_PERMISSIONS)
        return@launch
      }
      ActionLauncher.runNow(this@RunActionActivity, request)
      finish()
    }
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    pending?.let { outState.putBundle(KEY_PENDING, it.putInto(android.content.Intent()).extras) }
  }

  private suspend fun setActive(store: EvtfStore, source: TriggerSource, active: Boolean) {
    // Switching EV Trigger Flows on/off needs a shortcut token; a readable NFC tag must not be able to switch protection off.
    if (source != TriggerSource.TRUSTED) {
      Toast.makeText(this, R.string.deny_external, Toast.LENGTH_LONG).show()
      return
    }
    store.updateSettings { it.copy(active = active) }
    de.juliandigitalproducts.evtriggerflows.status.StatusPoller.syncAll(this)
    ShortcutSync.refresh(this)
    Toast.makeText(this, if (active) R.string.evtf_now_active else R.string.evtf_now_passive, Toast.LENGTH_SHORT).show()
  }

  private companion object {
    const val KEY_PENDING = "pending_request"
  }
}
