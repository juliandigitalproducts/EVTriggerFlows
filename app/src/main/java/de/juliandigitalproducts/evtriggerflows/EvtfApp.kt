package de.juliandigitalproducts.evtriggerflows

import android.app.Application
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.shortcut.ShortcutSync

class EvtfApp : Application() {
  override fun onCreate() {
    super.onCreate()
    de.juliandigitalproducts.evtriggerflows.automation.Notifier.ensureChannels(this)
    de.juliandigitalproducts.evtriggerflows.core.ble.TofuPinning.init(this)
    ShortcutSync.refresh(this)
    // Widgets render their tiles with per-action tokens (code review A2); after an update they are redrawn once.
    AppScope.background.launch {
      de.juliandigitalproducts.evtriggerflows.widget.ActionsWidget().updateAll(this@EvtfApp)
    }
    de.juliandigitalproducts.evtriggerflows.nfc.KeyCardRegistration.start(this)
  }
}
