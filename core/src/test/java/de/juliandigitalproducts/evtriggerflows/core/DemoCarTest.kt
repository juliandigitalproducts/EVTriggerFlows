package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoCarTest {
  private val t0 = 1_800_000_000_000L

  @Test
  fun startsFromTheDemoStartWhenNothingIsStored() {
    val next = DemoCar.next(null, EvtfAction.UNLOCK, null, t0)
    assertEquals(false, next.locked)
    assertEquals(50, next.batteryPercent)
    assertEquals(t0, next.updatedAt)
  }

  @Test
  fun chargingIsProjectedToNowBeforeTheAction() {
    val stored = DemoCar.start(t0)
    val later = DemoCar.next(stored, EvtfAction.LOCK, null, t0 + 30 * 60_000L)
    assertTrue("battery should have risen while charging: ${later.batteryPercent}", later.batteryPercent > stored.batteryPercent)
    assertEquals(t0 + 30 * 60_000L, later.updatedAt)
  }

  @Test
  fun newChargeLimitGivesAFittingTimeToFull() {
    val next = DemoCar.next(DemoCar.start(t0), EvtfAction.CHARGE_LIMIT, 100, t0)
    assertEquals(100, next.chargeLimit)
    // 50 % of a 75 kWh pack at 22 kW ≈ 102 min.
    assertEquals(((100 - 50) * .75f / 22f * 60f).toInt(), next.minutesToFull)
    assertEquals(22, next.chargingPowerKw)
  }

  @Test
  fun stoppingDoesNotRecomputeTheCharger() {
    val next = DemoCar.next(DemoCar.start(t0), EvtfAction.CHARGE_STOP, null, t0)
    assertFalse(next.charging)
  }
}
