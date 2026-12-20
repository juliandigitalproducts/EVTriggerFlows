package de.juliandigitalproducts.evtriggerflows.automation

import androidx.core.net.toUri
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Android only lets a background app open other apps when the user granted "Display over other apps".
 * EV Trigger Flows needs that for watch taps and automations that open the Tesla app or navigation on the phone.
 */
object BackgroundLaunch {
  fun allowed(context: Context): Boolean = Settings.canDrawOverlays(context)

  fun settingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri())
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
