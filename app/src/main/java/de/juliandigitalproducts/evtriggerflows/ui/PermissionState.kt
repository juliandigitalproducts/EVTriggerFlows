package de.juliandigitalproducts.evtriggerflows.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/** How the "Allow notifications" button gets the user to a state where EV Trigger Flows may post notifications. */
enum class NotificationRequest {
  /** Android's runtime permission dialog. */
  RUNTIME_DIALOG,

  /** The app's notification settings page. */
  APP_SETTINGS,
}

/** What "try again" does after a permission was denied. */
enum class DeniedAction {
  /** Ask again: Android still shows its dialog. */
  RETRY,

  /** "Don't ask again" (or denied twice): only the app's settings page can grant it now. */
  SETTINGS,
}

/** The permission a denial snackbar is about, and whether its text is the location one. */
data class ProximityDenial(val permission: String, val locationMissing: Boolean)

/** Permission checks the screens re-read when they come back (after the user changed something in the settings). */
object PermissionState {
  private const val PREFS = "evtf_permission_state"
  private const val KEY_NOTIFICATIONS_ASKED = "notifications_asked"

  /**
   * Android 12/12L has no runtime notification permission, and on Android 13+ a request after the user denied it
   * twice ("don't ask again") is answered without a dialog: in both cases only the settings page helps
   * (review 20.11.2026: B10, emulator bug E1).
   */
  fun notificationRequest(sdkInt: Int, askedBefore: Boolean, showRationale: Boolean): NotificationRequest = when {
    sdkInt < Build.VERSION_CODES.TIRAMISU -> NotificationRequest.APP_SETTINGS
    askedBefore && !showRationale -> NotificationRequest.APP_SETTINGS
    else -> NotificationRequest.RUNTIME_DIALOG
  }

  /** What the button does right now on this device. */
  fun notificationRequest(context: Context): NotificationRequest {
    val activity = context.findActivity()
    val showRationale = activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
    return notificationRequest(Build.VERSION.SDK_INT, notificationsAsked(context), showRationale)
  }

  fun notificationsAsked(context: Context): Boolean = prefs(context).getBoolean(KEY_NOTIFICATIONS_ASKED, false)

  fun markNotificationsAsked(context: Context, asked: Boolean = true) {
    prefs(context).edit { putBoolean(KEY_NOTIFICATIONS_ASKED, asked) }
  }

  fun notificationSettingsIntent(context: Context): Intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  /** Location "Allow all the time", needed by unlock when approaching (the car's Bluetooth signal in the background). */
  fun hasBackgroundLocation(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED

  fun hasLocation(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

  /**
   * Right after a denial Android reports "show a rationale" only while it would still show its dialog; without it
   * the user chose "don't ask again" and a new request would be answered silently.
   */
  fun afterDenial(showRationale: Boolean): DeniedAction = if (showRationale) DeniedAction.RETRY else DeniedAction.SETTINGS

  fun afterDenial(context: Context, permission: String): DeniedAction {
    val activity = context.findActivity()
    return afterDenial(activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission))
  }

  /**
   * After "Unlock when walking up" was denied: which permission the snackbar is about. Location wins when it is
   * missing, so the location message gets the location's own "try again" / settings answer, not the one of
   * Bluetooth ("Nearby devices", which Android asks for in the same request) (emulator finding U10-a).
   */
  fun proximityDenial(missing: List<String>): ProximityDenial? {
    val location = missing.firstOrNull { it == Manifest.permission.ACCESS_FINE_LOCATION }
      ?: missing.firstOrNull { it == Manifest.permission.ACCESS_COARSE_LOCATION }
    if (location != null) return ProximityDenial(location, locationMissing = true)
    return missing.firstOrNull()?.let { ProximityDenial(it, locationMissing = false) }
  }

  /** "Nearby devices" (Bluetooth scan / connect): Android shows its own dialog for it next to the location one. */
  fun isNearbyDevices(permission: String): Boolean =
    permission == Manifest.permission.BLUETOOTH_SCAN || permission == Manifest.permission.BLUETOOTH_CONNECT

  fun isLocation(permission: String): Boolean =
    permission == Manifest.permission.ACCESS_FINE_LOCATION || permission == Manifest.permission.ACCESS_COARSE_LOCATION

  fun missing(context: Context, permissions: Array<String>): List<String> =
    permissions.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }

  fun appSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
}
