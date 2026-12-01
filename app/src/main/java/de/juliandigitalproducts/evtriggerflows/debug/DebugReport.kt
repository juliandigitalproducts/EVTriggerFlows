package de.juliandigitalproducts.evtriggerflows.debug

import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import de.juliandigitalproducts.evtriggerflows.BuildConfig
import de.juliandigitalproducts.evtriggerflows.automation.BackgroundLaunch
import de.juliandigitalproducts.evtriggerflows.automation.Notifier
import de.juliandigitalproducts.evtriggerflows.core.Vin
import de.juliandigitalproducts.evtriggerflows.core.WatchState
import de.juliandigitalproducts.evtriggerflows.core.WearContract
import de.juliandigitalproducts.evtriggerflows.core.ble.BleLog
import de.juliandigitalproducts.evtriggerflows.core.ble.BleTransport
import de.juliandigitalproducts.evtriggerflows.core.ble.TeslaController
import de.juliandigitalproducts.evtriggerflows.core.ble.VehicleKey
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.nfc.KeyCardRegistration
import de.juliandigitalproducts.evtriggerflows.wear.WatchLink
import de.juliandigitalproducts.evtriggerflows.core.VehicleSelection

/**
 * Debug report for problem reports: app and device info, setup state and the Bluetooth logs of phone and watch.
 * The VIN is shortened; no keys or tokens are included.
 */
object DebugReport {
  /** Asks the watch for a fresh report (if one is reachable) and waits briefly for the answer. */
  suspend fun refreshWatch(context: Context): WatchState? {
    val before = WatchLink.state.value
    if (!WatchLink.send(context, WearContract.WATCH_CMD_STATE)) return before
    return withTimeoutOrNull(4_000) { WatchLink.state.first { it != null && it !== before } } ?: before
  }

  suspend fun build(context: Context, watch: WatchState?, maxLogLines: Int = Int.MAX_VALUE): String {
    val store = EvtfStore.get(context)
    val settings = store.settings.first()
    val vehicles = store.vehicles.first()
    val selectedId = store.selectedVehicleId.first()
    val selected = VehicleSelection.selected(vehicles, selectedId)
    val fingerprint = if (VehicleKey.isSupported) runCatching { VehicleKey.publicKeyFingerprint().take(23) }.getOrNull() else null
    return maskIdentifiers(buildString {
      appendLine("EV Trigger Flows debug report")
      appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
      appendLine("Phone: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
      appendLine("Tesla app installed: ${KeyCardRegistration.teslaAppInstalled(context)}")
      appendLine(
        "Settings: active=${settings.active} ble=${settings.experimentalBle} nfcKeyCard=${settings.nfcKeyCard} " +
          "theme=${settings.theme} status=${settings.statusMode} smart=${settings.smartMinutes}min interval=${settings.intervalMinutes}min demo=${settings.demoMode}",
      )
      appendLine("Vehicles: ${vehicles.size}")
      selected?.let { v ->
        val vin = Vin.normalize(v.vin)
        appendLine("Selected VIN: ${maskVin(vin)} valid=${Vin.isValid(vin)} bleName=${Vin.bleLocalName(vin)}")
      }
      appendLine(
        "Bluetooth: on=${BleTransport.isBluetoothOn(context)} permission=${TeslaController.hasBlePermission(context)} " +
          "keySupported=${VehicleKey.isSupported} key=${fingerprint ?: "-"}",
      )
      appendLine(
        "Location: permission=${BleTransport.hasLocationPermission(context)} on=${BleTransport.isLocationOn(context)}",
      )
      appendLine("Notifications=${Notifier.canNotify(context)} overlay=${BackgroundLaunch.allowed(context)}")
      appendLine("NFC: ${de.juliandigitalproducts.evtriggerflows.nfc.NfcStatus.summary(context)}")
      appendLine()
      appendLine("--- Phone Bluetooth log ---")
      appendLine(tail(BleLog.text(), maxLogLines).ifBlank { "(empty: run \"Test connection\" or pairing first)" })
      appendLine()
      appendLine("--- NFC key card log ---")
      appendLine(tail(de.juliandigitalproducts.evtriggerflows.core.nfc.NfcLog.text(context), maxLogLines).ifBlank { "(empty: no card reader contact yet)" })
      appendLine()
      appendLine("--- Watch ---")
      when {
        watch == null -> appendLine("No answer from a watch (${WatchLink.reach.value}).")
        else -> {
          appendLine("Watch: ${watch.model}, SDK ${watch.sdk}, app ${watch.appVersion}")
          appendLine(
            "supported=${watch.supported} permission=${watch.permission} bluetooth=${watch.bluetoothOn} " +
              "location=${watch.locationPermission}/${watch.locationOn} " +
              "direct=${watch.directMode} vin=${maskVin(watch.vin)}",
          )
          appendLine("last: running=${watch.running} step=${watch.step} outcome=${watch.outcome} code=${watch.code} probe=${watch.probe}")
          appendLine("--- Watch Bluetooth log ---")
          appendLine(tail(watch.log, maxLogLines).ifBlank { "(empty)" })
          appendLine(
            "Watch NFC: nfc=${watch.nfc} on=${watch.nfcOn} hce=${watch.cardEmulation} keyCard=${watch.keyCard} " +
              "lastContact=${watch.nfcContactAgeSec}s",
          )
          appendLine("--- Watch NFC key card log ---")
          appendLine(tail(watch.nfcLog, maxLogLines).ifBlank { "(empty)" })
        }
      }
    })
  }

  fun share(context: Context, report: String) {
    val send = Intent(Intent.ACTION_SEND)
      .setType("text/plain")
      .putExtra(Intent.EXTRA_SUBJECT, "EV Trigger Flows debug report ${BuildConfig.VERSION_NAME}")
      .putExtra(Intent.EXTRA_TEXT, report)
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  }

  private fun tail(text: String, maxLines: Int): String {
    val lines = text.lines()
    return if (lines.size <= maxLines) text else "(… ${lines.size - maxLines} earlier lines)\n" + lines.takeLast(maxLines).joinToString("\n")
  }

  /**
   * Bug reports are shared by the user (mail, chat, possibly public): Tesla Bluetooth names ("S" + 16 hex digits + "C", derived from the
   * VIN) of the own and of other cars nearby, and Bluetooth addresses, are shortened (code review A15). Enough is
   * left to tell devices apart in the log.
   */
  fun maskIdentifiers(text: String): String = text
    .replace(Regex("""\bS([0-9a-f]{4})[0-9a-f]{12}C\b"""), "S$1…C")
    .replace(Regex("""\b([0-9A-Fa-f]{2}:[0-9A-Fa-f]{2}:[0-9A-Fa-f]{2}):[0-9A-Fa-f]{2}:[0-9A-Fa-f]{2}:[0-9A-Fa-f]{2}\b"""), "$1:…")

  /** "5YJ3E7EB0KF123456" → "5YJ…3456": enough to compare, not the full VIN. */
  fun maskVin(vin: String): String = if (vin.length < 8) (if (vin.isBlank()) "-" else "…") else vin.take(3) + "…" + vin.takeLast(4)
}
