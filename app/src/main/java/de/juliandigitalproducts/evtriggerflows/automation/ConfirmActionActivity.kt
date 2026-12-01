package de.juliandigitalproducts.evtriggerflows.automation

import android.app.AlertDialog
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.ui.BiometricGate

/**
 * Confirmation for a critical command that an automation asked for (opened from EV Trigger Flows's notification only:
 * not exported). Opening it from the lock screen already requires unlocking the phone; with "Biometric
 * lock" on, EV Trigger Flows additionally asks for fingerprint / face / device credential.
 */
class ConfirmActionActivity : FragmentActivity() {
  private var dialog: AlertDialog? = null
  /** True while the biometric prompt is open: after a rotation it is asked again instead of showing the dialog. */
  private var authenticating = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val request = ActionRequest.from(intent)
    val action = request?.action
    if (request == null || action == null) {
      finish()
      return
    }
    Notifier.cancelConfirmation(this, action)
    val label = getString(ActionInfo.labelRes(action))
    if (savedInstanceState?.getBoolean(KEY_AUTHENTICATING) == true) {
      authenticateAndRun(request, label)
      return
    }

    dialog = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
      .setTitle(getString(R.string.confirm_title, label))
      .setMessage(R.string.confirm_critical_message)
      .setPositiveButton(R.string.confirm_action) { _, _ -> authenticateAndRun(request, label) }
      .setNegativeButton(R.string.cancel) { _, _ -> finish() }
      .setOnCancelListener { finish() }
      .show()
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putBoolean(KEY_AUTHENTICATING, authenticating)
  }

  override fun onDestroy() {
    // Rotation: the window must not leak; the new instance shows the dialog again.
    dialog?.dismiss()
    dialog = null
    super.onDestroy()
  }

  private fun authenticateAndRun(request: ActionRequest, label: String) {
    authenticating = true
    lifecycleScope.launch {
      val settings = EvtfStore.get(this@ConfirmActionActivity).settings.first()
      val run = {
        ActionLauncher.runNow(this@ConfirmActionActivity, request.copy(source = TriggerSource.CONFIRMED))
        finish()
      }
      if (settings.biometricLock || request.action == de.juliandigitalproducts.evtriggerflows.core.EvtfAction.REMOTE_DRIVE) {
        BiometricGate.authenticate(this@ConfirmActionActivity, label, onSuccess = run, onFailure = { finish() })
      } else {
        run()
      }
    }
  }

  private companion object {
    const val KEY_AUTHENTICATING = "authenticating"
  }
}
