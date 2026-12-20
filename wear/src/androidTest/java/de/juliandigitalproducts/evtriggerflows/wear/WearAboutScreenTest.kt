package de.juliandigitalproducts.evtriggerflows.wear

import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.wear.compose.material.MaterialTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WearAboutScreenTest {
  @get:Rule val compose = createComposeRule()

  @Test fun tilePickerLoadsRoundAndSquarePreviews() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    for (shape in listOf(Configuration.SCREENLAYOUT_ROUND_YES, Configuration.SCREENLAYOUT_ROUND_NO)) {
      val config = Configuration(context.resources.configuration)
      config.screenLayout = (config.screenLayout and Configuration.SCREENLAYOUT_ROUND_MASK.inv()) or shape
      val preview = checkNotNull(context.createConfigurationContext(config).getDrawable(R.drawable.tile_preview))
      assertTrue(preview.intrinsicWidth > 0 && preview.intrinsicHeight == preview.intrinsicWidth)
    }
  }

  @Test fun aboutShowsInstalledVersionAndReturns() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    var returned = false
    compose.setContent {
      MaterialTheme {
        WearAboutScreen(onBack = { returned = true })
      }
    }
    compose.onNodeWithText(context.getString(R.string.wear_about)).assertIsDisplayed()
    compose.onNodeWithText(context.getString(R.string.wear_about_version, BuildConfig.VERSION_NAME)).assertIsDisplayed()
    compose.onNodeWithText(context.getString(R.string.back)).assertIsDisplayed().performClick()
    compose.runOnIdle { assertTrue(returned) }
  }
}
