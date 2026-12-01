package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Locale

class UnitsTest {
  @Test fun kilometresByDefault() {
    assertEquals("312 km", Units.range(312, Locale.GERMANY))
    assertEquals("80 m", Units.distance(80f, Locale.GERMANY))
  }

  @Test fun milesInTheUsAndUk() {
    assertEquals("194 mi", Units.range(312, Locale.US))
    assertEquals("mi", Units.rangeUnit(Locale.UK))
    assertEquals("262 ft", Units.distance(80f, Locale.US))
  }

  @Test fun nfcTagTokensArePerAction() {
    // Fake-Wert, zur Laufzeit gebaut, damit kein Secret-Muster im Quelltext steht
    val secret = (0..15).joinToString("") { it.toString(16) }
    val unlock = ActionTokens.forAction(secret, "unlock")
    assertNotEquals(unlock, ActionTokens.forAction(secret, "horn"))
    assertEquals(true, ActionTokens.matches(unlock, secret, "unlock"))
    assertEquals(false, ActionTokens.matches(unlock, secret, "set_passive"))
    // The bare install secret (what tags used to carry) is no longer accepted.
    assertEquals(false, ActionTokens.matches(secret, secret, "unlock"))
  }
}
