package de.juliandigitalproducts.evtriggerflows.e2e

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsPagesTest {
  private val compose = createEmptyComposeRule()

  @get:Rule
  val rules: RuleChain = RuleChain.outerRule(DisableAnimationsRule()).around(compose)

  private fun row(id: Int) = compose.onNodeWithText(string(id)).performScrollTo().assertIsDisplayed()

  private fun back() {
    compose.onNodeWithContentDescription(string(R.string.back)).performClick()
  }

  @Test
  fun settingsPagesHaveContentAndReturnToSettings() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    launchApp().use {
      val pages = listOf(
        R.string.guide_title to R.string.guide_intro,
        R.string.settings_wear to R.string.settings_wear_desc,
        R.string.settings_design_page to R.string.settings_design_desc,
        R.string.settings_behavior_page to R.string.settings_haptics,
        R.string.settings_backup to R.string.backup_export,
        R.string.report_title to R.string.report_intro,
      )
      for ((entry, content) in pages) {
        row(entry).performClick()
        compose.onNodeWithText(string(content)).assertExists()
        back()
        row(entry).assertHasClickAction()
      }
    }
  }

  @Test
  fun bothSourceLinksAreEnabledAndPrivacyIsReachable() {
    seedApp(EvtfSettings(onboarded = true, lastTab = "settings"))
    launchApp().use {
      row(R.string.settings_about).performClick()
      row(R.string.about_privacy).assertHasClickAction().assertIsEnabled()
      row(R.string.about_source).assertHasClickAction().assertIsEnabled()
      row(R.string.about_notices).performClick()
      row(R.string.about_source).assertHasClickAction().assertIsEnabled()
      assertEquals("https://git.juliandigitalproducts.de/jdaniels/EVTriggerFlows", string(R.string.about_source_url))
      back()
      row(R.string.about_licenses).performClick()
      compose.onNodeWithText(string(R.string.about_licenses)).assertIsDisplayed()
      back()
      back()
      row(R.string.settings_about)
    }
  }
}
