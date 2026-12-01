package de.juliandigitalproducts.evtriggerflows.nfc

import android.app.KeyguardManager
import android.content.Context
import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import de.juliandigitalproducts.evtriggerflows.core.nfc.KeyCardApdu
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore

/**
 * Emulates a Tesla NFC key card over HCE with the phone's own card key.
 * Only responds when the user turned on "NFC key card" in settings and the phone is unlocked.
 */
class TeslaKeyCardService : HostApduService() {
  @Volatile private var enabled = false
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + de.juliandigitalproducts.evtriggerflows.AppScope.logErrors("key card service"))

  override fun onCreate() {
    super.onCreate()
    val store = EvtfStore.get(this)
    // The app start already loaded the switch (KeyCardRegistration); only if the service starts first, wait briefly
    // for it instead of blocking the main thread on DataStore without limit (code review A28).
    enabled = KeyCardRegistration.cachedEnabled
      ?: runCatching { runBlocking { withTimeoutOrNull(300) { store.settings.first().nfcKeyCard } } }.getOrNull()
      ?: false
    scope.launch { store.settings.collect { enabled = it.nfcKeyCard } }
    de.juliandigitalproducts.evtriggerflows.core.nfc.NfcLog.preload(this)
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }

  override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray =
    KeyCardApdu.process(this, commandApdu, enabled, isLocked())

  override fun onDeactivated(reason: Int) = KeyCardApdu.deactivated(this, reason)

  private fun isLocked(): Boolean {
    val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    return km != null && km.isDeviceLocked
  }
}
