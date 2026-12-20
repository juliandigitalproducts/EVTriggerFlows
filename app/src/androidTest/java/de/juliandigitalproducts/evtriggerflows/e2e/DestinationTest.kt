package de.juliandigitalproducts.evtriggerflows.e2e

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.juliandigitalproducts.evtriggerflows.action.DeepLinks
import de.juliandigitalproducts.evtriggerflows.core.NavigationApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DestinationTest {
  private val destination = "A & B #2, München"

  @Test fun sharePreservesTheFullAddressInsideTheChooser() {
    val chooser = DeepLinks.shareDestination(destination)
    assertEquals(Intent.ACTION_CHOOSER, chooser.action)
    assertTrue(chooser.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    val share = requireNotNull(IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java))
    assertEquals(Intent.ACTION_SEND, share.action)
    assertEquals("text/plain", share.type)
    assertEquals(destination, share.getStringExtra(Intent.EXTRA_TEXT))
  }

  @Test fun navigationKeepsSpecialCharactersInsideTheAddressWithoutStartingMaps() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    for (app in listOf(NavigationApp.GOOGLE_MAPS, NavigationApp.WAZE)) {
      val intent = DeepLinks.navigate(context, app, destination)
      assertEquals(Intent.ACTION_VIEW, intent.action)
      assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
      val encoded = Uri.encode(destination)
      val preferred = if (app == NavigationApp.WAZE) "https://waze.com/ul?q=$encoded&navigate=yes" else "google.navigation:q=$encoded"
      assertTrue(intent.dataString in listOf(preferred, "geo:0,0?q=$encoded"))
    }
  }
}
