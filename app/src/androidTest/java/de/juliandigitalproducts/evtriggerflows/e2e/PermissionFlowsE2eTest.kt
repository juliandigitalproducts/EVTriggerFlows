package de.juliandigitalproducts.evtriggerflows.e2e

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.automation.Notifier
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.ui.PermissionState
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_ALLOW_NOTIFICATIONS
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.util.regex.Pattern

/**
 * Emulator bugs E1 and E2 (20.11.2026). Revoking a permission kills the app process (and this test with it), so the
 * tests only grant: run them on a fresh install, as `connectedDebugAndroidTest` does (it uninstalls afterwards).
 */
@RunWith(AndroidJUnit4::class)
class PermissionFlowsE2eTest {
  private val compose = createEmptyComposeRule()
  private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

  @get:Rule
  val rules: RuleChain = RuleChain.outerRule(DisableAnimationsRule()).around(compose)

  @After
  fun backToTheApp() {
    // Leave the system settings page or permission dialog the test opened.
    repeat(2) { if (device.currentPackageName != appContext.packageName) device.pressBack() }
  }

  /** E1: after "don't ask again" the button opens the app's notification settings instead of doing nothing. */
  @Test
  fun permanentlyDeniedNotificationPermissionOpensTheNotificationSettings() {
    assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
    assumeFalse("notifications are already allowed", Notifier.canNotify(appContext))
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    // State after two denials: asked before, and Android no longer shows a rationale (fresh install: also false).
    PermissionState.markNotificationsAsked(appContext)
    launchApp().use {
      openAutomation()
      compose.onNodeWithTag(TAG_ALLOW_NOTIFICATIONS).performScrollTo().performClick()
      assertTrue("notification settings did not open", device.wait(Until.hasObject(By.pkg("com.android.settings")), 5_000))
    }
  }

  /** B10 on Android 13+: the first tap still shows Android's own permission dialog. */
  @Test
  fun firstTapShowsTheRuntimePermissionDialog() {
    assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
    assumeFalse("notifications are already allowed", Notifier.canNotify(appContext))
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    PermissionState.markNotificationsAsked(appContext, asked = false)
    launchApp().use {
      openAutomation()
      compose.onNodeWithTag(TAG_ALLOW_NOTIFICATIONS).performScrollTo().performClick()
      val dialog = device.wait(Until.hasObject(By.pkg(Pattern.compile(".*permissioncontroller"))), 5_000)
      assertTrue("permission dialog did not appear", dialog)
      assertTrue(PermissionState.notificationsAsked(appContext))
    }
  }

  /** E2: the "location is not always allowed" hint disappears when the screen comes back with the permission. */
  @Test
  fun backgroundLocationHintIsReCheckedOnResume() {
    assumeFalse("background location is already allowed", PermissionState.hasBackgroundLocation(appContext))
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    // Foreground location first: Android grants "all the time" only on top of it.
    automation.grantRuntimePermission(appContext.packageName, Manifest.permission.ACCESS_FINE_LOCATION)
    automation.grantRuntimePermission(appContext.packageName, Manifest.permission.ACCESS_COARSE_LOCATION)
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings", experimentalBle = true, proximityUnlock = true))
    launchApp().use { scenario ->
      compose.onNodeWithText(string(R.string.settings_behavior_page)).performScrollTo().performClick()
      val hint = string(R.string.proximity_background_location)
      compose.onNodeWithText(hint).performScrollTo().assertIsDisplayed()

      // What "Allow all the time" in the app's settings page does, then the user comes back.
      automation.grantRuntimePermission(appContext.packageName, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
      scenario.moveToState(Lifecycle.State.STARTED)
      scenario.moveToState(Lifecycle.State.RESUMED)
      compose.waitUntil(5_000) { compose.onAllNodesWithTextCount(hint) == 0 }
    }
  }

  private fun openAutomation() {
    compose.onNodeWithText(string(R.string.settings_automation)).performScrollTo().performClick()
  }
}
