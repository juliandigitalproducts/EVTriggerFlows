package de.juliandigitalproducts.evtriggerflows.e2e

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.geo.CarFinder
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CarFinderTest {
  private val context = InstrumentationRegistry.getInstrumentation().targetContext

  @Test fun ageSwitchesUnitsAndIgnoresClockSkew() {
    val now = System.currentTimeMillis()
    fun age(minutes: Long) = CarFinder.ageText(context, now - minutes * 60_000)
    assertEquals(context.getString(R.string.finder_age_now), age(-1))
    assertEquals(context.getString(R.string.finder_age_now), age(0))
    assertEquals(context.getString(R.string.finder_age_minutes, 59), age(59))
    assertEquals(context.getString(R.string.finder_age_hours, 1), age(60))
    assertEquals(context.getString(R.string.finder_age_hours, 47), age(48 * 60 - 1))
    for ((locale, expected) in listOf(Locale.ENGLISH to "2 days ago", Locale.GERMAN to "vor 2 Tagen")) {
      val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
      assertEquals(expected, CarFinder.ageText(context.createConfigurationContext(config), now - 48 * 3_600_000L))
    }
  }

  @Test fun arrowsAndCardinalsAgreeAcrossNorthAndSectorBoundaries() {
    val names = context.resources.getStringArray(R.array.compass_directions)
    for ((bearing, index) in listOf(-90f to 6, 22.49f to 0, 22.5f to 1, 337.49f to 7, 337.5f to 0, 450f to 2)) {
      assertEquals(names[index], CarFinder.cardinal(context, bearing))
      assertEquals("↑↗→↘↓↙←↖"[index].toString(), CarFinder.arrow(bearing))
    }
  }

  @Test fun aSingleZeroCoordinateIsStillAValidParkingLocation() {
    assertNull(CarFinder.carLocation(EvtfSettings(carLat = 0.0, carLng = 0.0)))
    for ((lat, lng) in listOf(0.0 to 20.0, -20.0 to 0.0)) {
      val location = requireNotNull(CarFinder.carLocation(EvtfSettings(carLat = lat, carLng = lng)))
      assertEquals(lat, location.latitude, 0.0)
      assertEquals(lng, location.longitude, 0.0)
    }
  }
}
