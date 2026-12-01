package de.juliandigitalproducts.evtriggerflows.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.DemoCar
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_HOME_TITLE
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Main user flows on a real device/emulator: onboarding, tabs, vehicles, demo car. */
@RunWith(AndroidJUnit4::class)
class MainFlowsE2eTest {
  private val compose = createEmptyComposeRule()

  @get:Rule
  val rules: RuleChain = RuleChain.outerRule(DisableAnimationsRule()).around(compose)

  @Test
  fun firstLaunchShowsTheWelcomeAndLetsGo() {
    seedApp(EvtfSettings(onboarded = false))
    launchApp().use {
      compose.onNodeWithText(string(R.string.onboarding_title)).assertIsDisplayed()
      compose.onNodeWithText(string(R.string.onboarding_cta)).performClick()
      assertTrue("onboarding not stored", eventually { storedSettings().onboarded })
      compose.waitUntil(5_000) { compose.onAllNodesWithTextCount(string(R.string.onboarding_title)) == 0 }
    }
  }

  @Test
  fun bottomTabsSwitchBetweenFavoritesVehicleAndSettings() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "vehicle"))
    launchApp().use {
      compose.onNodeWithText(string(R.string.tab_settings)).performClick()
      compose.onNodeWithText(string(R.string.settings_vehicles)).assertIsDisplayed()
      compose.onNodeWithText(string(R.string.tab_favorites)).performClick()
      // First the screen, then the store: the tab is written asynchronously after the navigation.
      compose.waitUntil(10_000) { compose.onAllNodesWithTag(TAG_HOME_TITLE).fetchSemanticsNodes().isNotEmpty() }
      compose.waitUntil(10_000) { storedSettings().lastTab == "home" }
      compose.onNodeWithText(string(R.string.tab_vehicle)).performClick()
      compose.waitUntil(10_000) { compose.onAllNodesWithTag(TAG_HOME_TITLE).fetchSemanticsNodes().isEmpty() }
      compose.waitUntil(10_000) { storedSettings().lastTab == "vehicle" }
    }
  }

  @Test
  fun addAndDeleteAVehicle() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    launchApp().use {
      compose.onNodeWithText(string(R.string.settings_vehicles)).performClick()
      compose.onNodeWithContentDescription(string(R.string.vehicle_add)).performClick()
      compose.onNodeWithText(string(R.string.vehicle_name)).performTextInput("E2E Car")
      compose.onNodeWithText(string(R.string.vehicle_vin)).performTextInput("5YJ3E1EA7KF000001")
      compose.onNodeWithText(string(R.string.save)).performClick()
      compose.onNodeWithText("E2E Car").assertIsDisplayed()
      assertTrue(eventually { storedVehicles().map { it.name } == listOf("E2E Car") })

      compose.onNodeWithContentDescription(string(R.string.delete)).performClick()
      compose.onNodeWithText(string(R.string.delete)).performClick()
      assertTrue("vehicle not deleted", eventually { storedVehicles().isEmpty() })
      compose.onNodeWithText(string(R.string.vehicle_empty)).assertIsDisplayed()
    }
  }

  @Test
  fun demoModeShowsTheDemoCarOnTheVehicleTab() {
    seedApp(EvtfSettings(onboarded = true, demoMode = true, lastTab = "vehicle"))
    runBlocking { EvtfStore.get(appContext).saveSnapshot(DemoCar.VEHICLE_ID, DemoCar.start(System.currentTimeMillis())) }
    launchApp().use {
      // The vehicle tab draws the animated car; with animations off it has to become idle and show the demo car.
      compose.waitUntil(10_000) { compose.onAllNodesWithTextCount(DemoCar.vehicle.name, substring = true) > 0 }
    }
  }
}
