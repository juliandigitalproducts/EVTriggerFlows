package de.juliandigitalproducts.evtriggerflows.ui

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** B10 + emulator bug E1: the "Allow notifications" button must never be a dead end. */
class PermissionStateTest {
  private val android12 = 31
  private val android12L = 32
  private val android13 = 33
  private val android15 = 35

  @Test
  fun android12And12LOpenTheSettingsBecauseThereIsNoRuntimePermission() {
    for (sdk in listOf(android12, android12L)) {
      assertEquals(NotificationRequest.APP_SETTINGS, PermissionState.notificationRequest(sdk, askedBefore = false, showRationale = false))
    }
  }

  @Test
  fun firstRequestOnAndroid13PlusShowsTheDialog() {
    assertEquals(NotificationRequest.RUNTIME_DIALOG, PermissionState.notificationRequest(android13, askedBefore = false, showRationale = false))
  }

  @Test
  fun deniedOnceTheDialogCanStillBeShown() {
    assertEquals(NotificationRequest.RUNTIME_DIALOG, PermissionState.notificationRequest(android15, askedBefore = true, showRationale = true))
  }

  @Test
  fun permanentlyDeniedOpensTheSettingsInsteadOfDoingNothing() {
    assertEquals(NotificationRequest.APP_SETTINGS, PermissionState.notificationRequest(android15, askedBefore = true, showRationale = false))
  }

  @Test
  fun deniedWithRationaleOffersTryAgain() {
    // U10: the location dialog would still appear.
    assertEquals(DeniedAction.RETRY, PermissionState.afterDenial(showRationale = true))
  }

  @Test
  fun deniedForGoodOffersTheSettingsPage() {
    // "Don't ask again": a new request would be answered silently, only the app's settings page helps.
    assertEquals(DeniedAction.SETTINGS, PermissionState.afterDenial(showRationale = false))
  }

  /** U10-a: Bluetooth denied for good must not turn the location snackbar's "Try again" into "Settings". */
  @Test
  fun proximityDenialIsAboutLocationWhenLocationIsMissing() {
    val all = listOf(
      Manifest.permission.BLUETOOTH_SCAN,
      Manifest.permission.BLUETOOTH_CONNECT,
      Manifest.permission.ACCESS_FINE_LOCATION,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    )
    assertEquals(ProximityDenial(Manifest.permission.ACCESS_FINE_LOCATION, locationMissing = true), PermissionState.proximityDenial(all))
    // Approximate location granted, precise denied: still the location message.
    assertEquals(
      ProximityDenial(Manifest.permission.ACCESS_FINE_LOCATION, locationMissing = true),
      PermissionState.proximityDenial(listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.ACCESS_FINE_LOCATION)),
    )
    assertEquals(
      ProximityDenial(Manifest.permission.ACCESS_COARSE_LOCATION, locationMissing = true),
      PermissionState.proximityDenial(listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.ACCESS_COARSE_LOCATION)),
    )
  }

  @Test
  fun proximityDenialFallsBackToNearbyDevices() {
    assertEquals(
      ProximityDenial(Manifest.permission.BLUETOOTH_SCAN, locationMissing = false),
      PermissionState.proximityDenial(listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)),
    )
    assertNull(PermissionState.proximityDenial(emptyList()))
  }

  @Test
  fun permissionGroupsForTheProximitySheet() {
    assertEquals(true, PermissionState.isNearbyDevices(Manifest.permission.BLUETOOTH_SCAN))
    assertEquals(true, PermissionState.isNearbyDevices(Manifest.permission.BLUETOOTH_CONNECT))
    assertEquals(false, PermissionState.isNearbyDevices(Manifest.permission.ACCESS_FINE_LOCATION))
    assertEquals(true, PermissionState.isLocation(Manifest.permission.ACCESS_COARSE_LOCATION))
    assertEquals(false, PermissionState.isLocation(Manifest.permission.BLUETOOTH_SCAN))
  }
}
