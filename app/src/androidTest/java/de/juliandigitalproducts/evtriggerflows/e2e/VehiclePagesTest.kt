package de.juliandigitalproducts.evtriggerflows.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Read-only navigation. Never start pairing, enable a key or issue a vehicle command. */
@RunWith(AndroidJUnit4::class)
class VehiclePagesTest {
  private val compose = createEmptyComposeRule()

  @get:Rule
  val rules: RuleChain = RuleChain.outerRule(DisableAnimationsRule()).around(compose)

  private fun row(id: Int) = compose.onNodeWithText(string(id)).performScrollTo().assertIsDisplayed()
  private fun icon(id: Int) = compose.onNodeWithContentDescription(string(id)).assertIsDisplayed()
  private fun back() = icon(R.string.back).performClick()

  @Test fun demoVehicleOpensFullScreenAndFinder() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "vehicle", demoMode = true, experimentalBle = true, car3d = true))
    launchApp().use {
      icon(R.string.car3d_open).performClick()
      compose.onNodeWithText(string(R.string.car3d_hint)).assertIsDisplayed()
      icon(R.string.car3d_reset).performClick()
      back()
      icon(R.string.finder_title).performClick()
      compose.onNodeWithText(string(R.string.finder_title)).assertIsDisplayed()
      back()
      icon(R.string.car3d_open)
    }
  }

  @Test fun menuShowsLauncherOptionsAndReturns() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    launchApp().use {
      row(R.string.settings_menu).performClick()
      row(R.string.menu_launcher_title).performClick()
      row(R.string.menu_launcher_desc)
      back()
      row(R.string.menu_widget_title)
      back()
      row(R.string.settings_menu)
    }
  }

  @Test fun guideOpensPhonePairingAndKeyCardWithoutVehicle() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    launchApp().use {
      row(R.string.guide_title).performClick()
      row(R.string.guide_ble_title).performClick()
      row(R.string.pair_open_assistant).performClick()
      row(R.string.pair_intro)
      row(R.string.pair_check_vehicle_missing)
      back()
      row(R.string.nfc_keycard).performClick()
      row(R.string.keycard_title).performClick()
      row(R.string.keycard_intro)
      row(R.string.keycard_check_hce)
      back()
      row(R.string.nfc_keycard)
    }
  }

  @Test fun watchAssistantsShowSeparateInstructions() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    launchApp().use {
      row(R.string.settings_wear).performClick()
      for ((title, intro) in listOf(
        R.string.wear_pair_title to R.string.wear_pair_intro,
        R.string.wear_keycard_title to R.string.wear_keycard_intro,
      )) {
        val feature = hasContentDescription(string(R.string.watch_start_assistant, string(title)))
        compose.onNode(hasText(string(R.string.pair_open_assistant_short)) and feature)
          .performScrollTo().assertIsDisplayed().performClick()
        row(intro)
        back()
        row(title)
      }
    }
  }
}
