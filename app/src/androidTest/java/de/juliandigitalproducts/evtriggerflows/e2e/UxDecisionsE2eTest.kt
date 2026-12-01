package de.juliandigitalproducts.evtriggerflows.e2e

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.core.DemoCar
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.nfc.NfcStatus
import de.juliandigitalproducts.evtriggerflows.nfc.NfcWriteActivity
import de.juliandigitalproducts.evtriggerflows.nfc.TAG_NFC_UNAVAILABLE
import de.juliandigitalproducts.evtriggerflows.nfc.nfcActionTag
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_ADDRESSES
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_DEMO_HINT
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_HOME_TITLE
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_VEHICLE_ADD
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_VEHICLE_CLOSE
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_VEHICLE_DISCARD
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_VEHICLE_FORM_FULLSCREEN
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_VEHICLE_NAME
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_VEHICLE_SAVE
import de.juliandigitalproducts.evtriggerflows.ui.screens.TAG_VEHICLE_VIN
import de.juliandigitalproducts.evtriggerflows.ui.tiles.TAG_SEAT_SHEET
import de.juliandigitalproducts.evtriggerflows.ui.tiles.TAG_TILE_BLOCKED
import de.juliandigitalproducts.evtriggerflows.ui.tiles.seatLevelTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import kotlin.math.abs

/** Mira's UX decisions (review 20.11.2026, U1–U13) on a real device / emulator. */
@RunWith(AndroidJUnit4::class)
class UxDecisionsE2eTest {
  private val compose = createEmptyComposeRule()

  @get:Rule
  val rules: RuleChain = RuleChain.outerRule(DisableAnimationsRule()).around(compose)

  private val first = Vehicle("v1", "Weißer Blitz", "5YJ3E1EA7KF000001")
  private val second = Vehicle("v2", "Zweitwagen", "7SAYGDEE1RA000002")

  private fun openAddVehicle() {
    compose.onNodeWithText(string(R.string.settings_vehicles)).performClick()
    compose.onNodeWithTag(TAG_VEHICLE_ADD).performClick()
  }

  @Test
  fun favoritesTitleIsTheVehicleAndSwitchesBetweenVehicles() {
    // U1: no app name, the vehicle's name; with two vehicles a switcher.
    seedApp(EvtfSettings(onboarded = true, lastTab = "home"), listOf(first, second))
    launchApp().use {
      compose.onNodeWithTag(TAG_HOME_TITLE).assertIsDisplayed()
        .assert(hasContentDescription(string(R.string.favorites_title_switch, first.name)))
      assertEquals(0, compose.onAllNodesWithTextCount(string(R.string.app_name)))
      compose.onNodeWithTag(TAG_HOME_TITLE).performClick()
      compose.onNodeWithText(second.name).performClick()
      assertTrue(eventually { runBlocking { EvtfStore.get(appContext).selectedVehicleId.first() } == second.id })
      compose.onNodeWithTag(TAG_HOME_TITLE).assert(hasContentDescription(string(R.string.favorites_title_switch, second.name)))
    }
  }

  @Test
  fun favoritesTitleWithoutVehicleSaysFavorites() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "home"))
    launchApp().use {
      compose.onNodeWithTag(TAG_HOME_TITLE).assert(hasText(string(R.string.tab_favorites)))
    }
  }

  @Test
  fun seatHeaterLevelsAreFullWidthSegmentsOfAtLeast48dp() {
    // U2: Off / 1 / 2 / 3 as equal segments, each touch target ≥ 48 × 48 dp.
    seedApp(EvtfSettings(onboarded = true, demoMode = true, multiTiles = true, homeActionIds = listOf("m_seats"), lastTab = "home"))
    runBlocking { EvtfStore.get(appContext).saveSnapshot(DemoCar.VEHICLE_ID, DemoCar.start(System.currentTimeMillis())) }
    launchApp().use {
      // "Driver" or "Driver · Auto" (not "Passenger", which may contain the word in other languages).
      val driver = string(R.string.seat_fl)
      compose.onNode(hasText(driver) or hasText("$driver · ${string(R.string.st_auto)}")).performClick()
      compose.onNodeWithTag(TAG_SEAT_SHEET).assertIsDisplayed()
      val widths = (0..3).map { lv ->
        val node = compose.onNodeWithTag(seatLevelTag(EvtfAction.SEAT_HEATER_FRONT_LEFT, lv), useUnmergedTree = true)
        node.assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        node.getUnclippedBoundsInRoot().let { (it.right - it.left).value }
      }
      assertTrue("segments differ: $widths", widths.all { abs(it - widths.first()) <= 1f })
      compose.onNodeWithTag(seatLevelTag(EvtfAction.SEAT_HEATER_FRONT_LEFT, 2), useUnmergedTree = true).performClick()
      // The demo answers after ~0.6 s: wait for the stored snapshot, then for the sheet to show it.
      compose.waitUntil(10_000) {
        runBlocking { EvtfStore.get(appContext).snapshot(DemoCar.VEHICLE_ID).first() }?.seatHeatFrontLeft == 2
      }
      compose.waitUntil(5_000) {
        compose.onAllNodes(hasTestTag(seatLevelTag(EvtfAction.SEAT_HEATER_FRONT_LEFT, 2)) and isSelected(), useUnmergedTree = true)
          .fetchSemanticsNodes().isNotEmpty()
      }
    }
  }

  @Test
  fun greyedTileExplainsWhyAndOffersTheFix() {
    // U3: Bluetooth functions off → snackbar with "Turn on"; then no vehicle → "Add vehicle".
    seedApp(EvtfSettings(onboarded = true, multiTiles = false, homeActionIds = listOf(EvtfAction.LOCK.id), lastTab = "home"))
    launchApp().use {
      assertTrue(compose.onAllNodesWithTag(TAG_TILE_BLOCKED, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
      compose.onNodeWithText(string(ActionInfo.labelRes(EvtfAction.LOCK))).performClick()
      compose.onNodeWithText(string(R.string.tile_blocked_ble_features)).assertIsDisplayed()
      compose.onNodeWithText(string(R.string.turn_on)).performClick()
      assertTrue(eventually { storedSettings().experimentalBle })
      compose.waitUntil(5_000) { compose.onAllNodesWithTextCount(string(R.string.tile_blocked_ble_features)) == 0 }
      // U3-a: the same tile, without a tab switch, now gives the next reason.
      compose.onNodeWithText(string(ActionInfo.labelRes(EvtfAction.LOCK))).performClick()
      compose.waitUntil(5_000) { compose.onAllNodesWithTextCount(string(R.string.tile_blocked_no_vehicle)) > 0 }
      assertEquals(0, compose.onAllNodesWithTextCount(string(R.string.tile_blocked_ble_features)))
      compose.onNodeWithText(string(R.string.vehicle_add)).assertIsDisplayed()
    }
  }

  @Test
  fun missingAddressOpensTheAddressesPage() {
    // U8 + U-b: one place for navigation addresses; the snackbar leads there.
    seedApp(EvtfSettings(onboarded = true, multiTiles = false, homeActionIds = listOf(EvtfAction.NAVIGATE_HOME.id), lastTab = "home"))
    launchApp().use {
      compose.onNodeWithText(string(ActionInfo.labelRes(EvtfAction.NAVIGATE_HOME))).performClick()
      compose.waitUntil(5_000) { compose.onAllNodesWithTextCount(string(R.string.address_missing)) > 0 }
      compose.onNodeWithText(string(R.string.address_add)).performClick()
      compose.waitUntil(5_000) { compose.onAllNodesWithTag(TAG_ADDRESSES).fetchSemanticsNodes().isNotEmpty() }
      assertTrue(compose.onAllNodesWithTextCount(string(R.string.settings_home_address)) > 0)
    }
  }

  @Test
  fun closingTheVehicleFormWithChangesAsksFirst() {
    // U-c: ✕ with input asks; "Keep editing" keeps it, "Discard" closes without saving.
    assumeTrue("full-screen form only on phones", appContext.resources.configuration.screenWidthDp < 600)
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    launchApp().use {
      openAddVehicle()
      compose.onNodeWithTag(TAG_VEHICLE_CLOSE).performClick()
      // Nothing typed yet: closes right away.
      compose.waitUntil(5_000) { compose.onAllNodesWithTag(TAG_VEHICLE_FORM_FULLSCREEN).fetchSemanticsNodes().isEmpty() }

      compose.onNodeWithTag(TAG_VEHICLE_ADD).performClick()
      compose.onNodeWithTag(TAG_VEHICLE_NAME).performTextInput("Halb fertig")
      compose.onNodeWithTag(TAG_VEHICLE_CLOSE).performClick()
      compose.onNodeWithText(string(R.string.discard_changes_title)).assertIsDisplayed()
      compose.onNodeWithText(string(R.string.keep_editing)).performClick()
      compose.onNodeWithTag(TAG_VEHICLE_NAME).assert(hasText("Halb fertig"))

      compose.onNodeWithTag(TAG_VEHICLE_CLOSE).performClick()
      compose.onNodeWithTag(TAG_VEHICLE_DISCARD).performClick()
      compose.waitUntil(5_000) { compose.onAllNodesWithTag(TAG_VEHICLE_FORM_FULLSCREEN).fetchSemanticsNodes().isEmpty() }
      assertTrue(storedVehicles().isEmpty())
    }
  }

  @Test
  fun vehicleFormValidatesOnSave() {
    // U4 + U13: full-screen form on phones; empty fields get their hint, nothing is saved.
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    launchApp().use {
      openAddVehicle()
      if (appContext.resources.configuration.screenWidthDp < 600) compose.onNodeWithTag(TAG_VEHICLE_FORM_FULLSCREEN).assertIsDisplayed()
      compose.onNodeWithTag(TAG_VEHICLE_SAVE).performClick()
      compose.onNodeWithText(string(R.string.vehicle_name_required)).assertIsDisplayed()
      compose.onNodeWithText(string(R.string.vehicle_vin_required)).assertIsDisplayed()
      compose.onNodeWithTag(TAG_VEHICLE_NAME).assertIsFocused()

      compose.onNodeWithTag(TAG_VEHICLE_NAME).performTextInput("E2E Car")
      // Lower case is upper-cased; I, O and Q never appear in a VIN.
      compose.onNodeWithTag(TAG_VEHICLE_VIN).performTextInput("5yj3e1ea7kf00000q")
      compose.onNodeWithTag(TAG_VEHICLE_VIN).assert(hasText("5YJ3E1EA7KF00000Q"))
      compose.onNodeWithTag(TAG_VEHICLE_SAVE).performClick()
      compose.onNodeWithText(string(R.string.vehicle_vin_invalid)).assertIsDisplayed()
      assertTrue(storedVehicles().isEmpty())
    }
  }

  @Test
  fun duplicateVinIsRefusedWithTheExistingName() {
    // U5
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"), listOf(first))
    launchApp().use {
      openAddVehicle()
      compose.onNodeWithTag(TAG_VEHICLE_NAME).performTextInput("Doppelt")
      compose.onNodeWithTag(TAG_VEHICLE_VIN).performTextInput(first.vin.lowercase())
      compose.onNodeWithTag(TAG_VEHICLE_SAVE).performClick()
      compose.onNodeWithText(string(R.string.vehicle_vin_duplicate, first.name)).assertIsDisplayed()
      Thread.sleep(500)
      assertEquals(listOf(first.id), storedVehicles().map { it.id })
    }
  }

  @Test
  fun demoModeSaysNothingIsSentOnTheAutomationScreen() {
    // U6
    seedApp(EvtfSettings(onboarded = true, demoMode = true, lastTab = "settings"))
    launchApp().use {
      compose.onNodeWithText(string(R.string.settings_automation)).performScrollTo().performClick()
      compose.onNodeWithTag(TAG_DEMO_HINT).assertIsDisplayed()
      compose.onNodeWithText(string(R.string.automation_demo_hint)).assertIsDisplayed()
    }
  }

  @Test
  fun deviceWithoutNfcShowsTheHintAndDisabledEntries() {
    // U12: emulators have no NFC; on a phone with NFC this case can't happen.
    assumeFalse("device has NFC", NfcStatus.hasNfc(appContext))
    seedApp(EvtfSettings(onboarded = true))
    ActivityScenario.launch(NfcWriteActivity::class.java).use {
      compose.onNodeWithTag(TAG_NFC_UNAVAILABLE).assertIsDisplayed()
      compose.onNodeWithText(string(R.string.nfc_triggers_unavailable)).assertIsDisplayed()
      compose.onNodeWithTag(nfcActionTag(EvtfAction.OPEN_TESLA_APP)).assertIsNotEnabled()
      compose.onNodeWithTag(nfcActionTag(EvtfAction.LOCK)).performScrollTo().assertIsNotEnabled()
    }
  }
}
