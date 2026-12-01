package de.juliandigitalproducts.evtriggerflows

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import de.juliandigitalproducts.evtriggerflows.debug.DebugReport
import de.juliandigitalproducts.evtriggerflows.shortcut.ShortcutSync

/** Code review 2026-11-03: shortcut presets (A13) and the public bug report (A15). */
class ReviewFixesTest {
  @Test fun presetsRoundTripAndRejectActionsWithoutValue() {
    val entry = ShortcutSync.presetEntry("charge_limit", " 80 ")
    assertEquals("charge_limit" to "80", ShortcutSync.parsePreset(entry))
    assertNull(ShortcutSync.parsePreset("unlock|1"))           // takes no value
    assertNull(ShortcutSync.parsePreset("charge_limit|"))      // value missing
    assertNull(ShortcutSync.parsePreset("no_such_action|1"))
  }

  @Test fun bugReportShortensBluetoothNamesAndAddresses() {
    val log = "scan: S1a2b3c4d5e6f7a8bC rssi=-60, SffffeeeeddddccccC\nconnect AA:BB:CC:DD:EE:FF ok"
    val masked = DebugReport.maskIdentifiers(log)
    assertTrue(masked, masked.contains("S1a2b…C"))
    assertTrue(masked, masked.contains("Sffff…C"))
    assertTrue(masked, masked.contains("AA:BB:CC:…"))
    assertFalse(masked, masked.contains("5e6f7a8b"))
    assertFalse(masked, masked.contains("DD:EE:FF"))
  }

  @Test fun car3dPitchUpMovesFrontHigherOnScreen() {
    val p = de.juliandigitalproducts.evtriggerflows.ui.components.car.V3(0f, 0f, 1.5f)
    val initialPitch = 18f
    val dragUpY = -40f
    val newPitch = (initialPitch + dragUpY * .15f).coerceIn(4f, 55f)
    val camBefore = de.juliandigitalproducts.evtriggerflows.ui.components.car.CarCamera(-35f, initialPitch, 1000f, 1000f)
    val camAfter = de.juliandigitalproducts.evtriggerflows.ui.components.car.CarCamera(-35f, newPitch, 1000f, 1000f)
    // Smaller screen Y means higher up on screen when swiping up (dragUpY < 0).
    assertTrue(camAfter.project(p).offset.y < camBefore.project(p).offset.y)
  }

  @Test fun remoteDriveExcludedFromCriticalDirectActions() {
    assertFalse(de.juliandigitalproducts.evtriggerflows.core.ActionPolicy.criticalDirectAllowed.contains(de.juliandigitalproducts.evtriggerflows.core.EvtfAction.REMOTE_DRIVE))
    assertTrue(de.juliandigitalproducts.evtriggerflows.core.ActionPolicy.critical.contains(de.juliandigitalproducts.evtriggerflows.core.EvtfAction.REMOTE_DRIVE))
  }

  @Test fun carFxIdleAnimationsPauseWhenNoPulsesOrToggles() {
    val emptyFx = de.juliandigitalproducts.evtriggerflows.ui.components.car.CarFxState()
    assertFalse(emptyFx.hasActiveAnimations(1_000_000L))

    val activeFx = de.juliandigitalproducts.evtriggerflows.ui.components.car.CarFxState(
      pulses = mapOf(de.juliandigitalproducts.evtriggerflows.ui.components.car.CarEffect.LIGHTS to 1_000_000L),
    )
    assertTrue(activeFx.hasActiveAnimations(1_000_500L))
    assertFalse(activeFx.hasActiveAnimations(1_005_000L))
  }

  @Test fun remoteDriveAllowedOnlyWhenInAppOrConfirmed() {
    val settings = de.juliandigitalproducts.evtriggerflows.core.EvtfSettings(active = true, experimentalBle = true)
    // In-app or user-confirmed are allowed
    assertEquals(
      de.juliandigitalproducts.evtriggerflows.core.PolicyDecision.Allow,
      de.juliandigitalproducts.evtriggerflows.core.ActionPolicy.decide(de.juliandigitalproducts.evtriggerflows.core.EvtfAction.REMOTE_DRIVE, de.juliandigitalproducts.evtriggerflows.core.TriggerSource.CONFIRMED, phoneLocked = false, settings = settings),
    )
    assertEquals(
      de.juliandigitalproducts.evtriggerflows.core.PolicyDecision.Allow,
      de.juliandigitalproducts.evtriggerflows.core.ActionPolicy.decide(de.juliandigitalproducts.evtriggerflows.core.EvtfAction.REMOTE_DRIVE, de.juliandigitalproducts.evtriggerflows.core.TriggerSource.IN_APP, phoneLocked = false, settings = settings),
    )
    // Trusted automations (e.g. Tasker) must require confirmation
    assertEquals(
      de.juliandigitalproducts.evtriggerflows.core.PolicyDecision.Confirm,
      de.juliandigitalproducts.evtriggerflows.core.ActionPolicy.decide(de.juliandigitalproducts.evtriggerflows.core.EvtfAction.REMOTE_DRIVE, de.juliandigitalproducts.evtriggerflows.core.TriggerSource.TRUSTED, phoneLocked = false, settings = settings),
    )
  }

  @Test fun actionTokensRejectMissingOrInvalidToken() {
    // Fake-Wert, zur Laufzeit gebaut, damit kein Secret-Muster im Quelltext steht
    val secret = (0 until 24).joinToString("") { "${((it + 10) % 16).toString(16)}${((it + 1) % 16).toString(16)}" }
    val validToken = de.juliandigitalproducts.evtriggerflows.core.ActionTokens.forAction(secret, de.juliandigitalproducts.evtriggerflows.core.EvtfAction.UNLOCK.id)
    assertTrue(de.juliandigitalproducts.evtriggerflows.core.ActionTokens.matches(validToken, secret, de.juliandigitalproducts.evtriggerflows.core.EvtfAction.UNLOCK.id))
    assertFalse(de.juliandigitalproducts.evtriggerflows.core.ActionTokens.matches("wrong_token", secret, de.juliandigitalproducts.evtriggerflows.core.EvtfAction.UNLOCK.id))
    assertFalse(de.juliandigitalproducts.evtriggerflows.core.ActionTokens.matches(null, secret, de.juliandigitalproducts.evtriggerflows.core.EvtfAction.UNLOCK.id))
    assertFalse(de.juliandigitalproducts.evtriggerflows.core.ActionTokens.matches(validToken, secret, de.juliandigitalproducts.evtriggerflows.core.EvtfAction.FRUNK.id))
  }
}
