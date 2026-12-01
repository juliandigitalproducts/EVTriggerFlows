package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ActionPolicyTest {
  private val ble = EvtfSettings(experimentalBle = true)
  private val allow = PolicyDecision.Allow
  private val confirm = PolicyDecision.Confirm

  private fun decide(action: EvtfAction, source: TriggerSource, locked: Boolean = false, settings: EvtfSettings = ble) =
    ActionPolicy.decide(action, source, locked, settings)

  @Test
  fun basicActionsAreAlwaysAllowedWhileActive() {
    for (source in TriggerSource.entries) {
      assertEquals(allow, decide(EvtfAction.NAVIGATE_HOME, source, locked = true, settings = EvtfSettings()))
    }
  }

  @Test
  fun passiveModeBlocksAutomationButNotTheApp() {
    val passive = ble.copy(active = false)
    assertEquals(PolicyDecision.Deny(DenyReason.INACTIVE), decide(EvtfAction.CLIMATE_ON, TriggerSource.TRUSTED, settings = passive))
    assertEquals(PolicyDecision.Deny(DenyReason.INACTIVE), decide(EvtfAction.NAVIGATE_HOME, TriggerSource.TRUSTED, settings = passive))
    assertEquals(allow, decide(EvtfAction.CLIMATE_ON, TriggerSource.IN_APP, settings = passive))
  }

  @Test
  fun bleNeedsTheExperimentalSwitch() {
    assertEquals(
      PolicyDecision.Deny(DenyReason.BLE_DISABLED),
      decide(EvtfAction.LOCK, TriggerSource.TRUSTED, settings = EvtfSettings()),
    )
  }

  @Test
  fun routinesRunNonCriticalActionsEvenWhenLocked() {
    assertEquals(allow, decide(EvtfAction.CLIMATE_ON, TriggerSource.TRUSTED, locked = true))
    assertEquals(allow, decide(EvtfAction.LOCK, TriggerSource.TRUSTED, locked = true))
    assertEquals(
      PolicyDecision.Deny(DenyReason.PHONE_LOCKED),
      decide(EvtfAction.CLIMATE_ON, TriggerSource.TRUSTED, locked = true, settings = ble.copy(automationWhenLocked = false)),
    )
  }

  @Test
  fun routinesConfirmCriticalActionsByDefault() {
    for (action in ActionPolicy.critical) {
      assertEquals(confirm, decide(action, TriggerSource.TRUSTED))
      assertEquals(confirm, decide(action, TriggerSource.TRUSTED, locked = true))
    }
  }

  @Test
  fun criticalOptInRunsDirectlyOnlyWhenUnlockedUnlessExtended() {
    val optIn = ble.copy(criticalDirectIds = listOf(EvtfAction.UNLOCK.id))
    assertEquals(allow, decide(EvtfAction.UNLOCK, TriggerSource.TRUSTED, settings = optIn))
    assertEquals(confirm, decide(EvtfAction.UNLOCK, TriggerSource.TRUSTED, locked = true, settings = optIn))
    assertEquals(confirm, decide(EvtfAction.TRUNK, TriggerSource.TRUSTED, settings = optIn))
    val locked = optIn.copy(criticalDirectWhenLocked = true)
    assertEquals(allow, decide(EvtfAction.UNLOCK, TriggerSource.TRUSTED, locked = true, settings = locked))
  }

  @Test
  fun remoteDriveNeverRunsDirectlyEvenIfInCriticalDirectIds() {
    val optIn = ble.copy(criticalDirectIds = listOf(EvtfAction.REMOTE_DRIVE.id), criticalDirectWhenLocked = true)
    assertEquals(confirm, decide(EvtfAction.REMOTE_DRIVE, TriggerSource.TRUSTED, settings = optIn))
    assertEquals(confirm, decide(EvtfAction.REMOTE_DRIVE, TriggerSource.TRUSTED, locked = false, settings = optIn))
  }

  @Test
  fun nfcTagsNeverOpenTheCarDirectly() {
    val optIn = ble.copy(criticalDirectIds = ActionPolicy.critical.map { it.id }, criticalDirectWhenLocked = true)
    assertEquals(confirm, decide(EvtfAction.UNLOCK, TriggerSource.NFC, settings = optIn))
    assertEquals(allow, decide(EvtfAction.CLIMATE_ON, TriggerSource.NFC))
  }

  @Test
  fun externalCallersAreDeniedUnlessAllowListed() {
    val denied = PolicyDecision.Deny(DenyReason.NOT_ALLOWED_EXTERNAL)
    assertEquals(denied, decide(EvtfAction.CLIMATE_ON, TriggerSource.EXTERNAL))
    assertEquals(denied, decide(EvtfAction.UNLOCK, TriggerSource.EXTERNAL))
    val listed = ble.copy(externalActionIds = listOf(EvtfAction.CLIMATE_ON.id, EvtfAction.UNLOCK.id))
    assertEquals(allow, decide(EvtfAction.CLIMATE_ON, TriggerSource.EXTERNAL, settings = listed))
    assertEquals(PolicyDecision.Deny(DenyReason.PHONE_LOCKED), decide(EvtfAction.CLIMATE_ON, TriggerSource.EXTERNAL, locked = true, settings = listed))
    assertEquals(denied, decide(EvtfAction.UNLOCK, TriggerSource.EXTERNAL, settings = listed))
  }

  @Test
  fun watchMayRunCriticalActionsItConfirmedWhileThePhoneAllowsIt() {
    assertEquals(allow, decide(EvtfAction.UNLOCK, TriggerSource.WATCH, locked = false))
    assertEquals(allow, decide(EvtfAction.CLIMATE_ON, TriggerSource.WATCH, locked = true))
    // Phone locked: confirmed on the phone unless critical actions are allowed while locked.
    assertEquals(confirm, decide(EvtfAction.UNLOCK, TriggerSource.WATCH, locked = true))
    assertEquals(allow, decide(EvtfAction.UNLOCK, TriggerSource.WATCH, locked = true, settings = ble.copy(criticalDirectWhenLocked = true)))
    assertEquals(confirm, decide(EvtfAction.REMOTE_DRIVE, TriggerSource.WATCH, locked = false))
  }

  @Test
  fun externalAppsCannotSendAddressesWithoutAllowList() {
    val denied = PolicyDecision.Deny(DenyReason.NOT_ALLOWED_EXTERNAL)
    assertEquals(denied, decide(EvtfAction.NAVIGATE_ADDRESS, TriggerSource.EXTERNAL))
    assertEquals(denied, decide(EvtfAction.SHARE_LOCATION, TriggerSource.EXTERNAL))
    assertEquals(allow, decide(EvtfAction.NAVIGATE_ADDRESS, TriggerSource.TRUSTED))
    assertEquals(allow, decide(EvtfAction.NAVIGATE_ADDRESS, TriggerSource.EXTERNAL, settings = ble.copy(externalActionIds = listOf(EvtfAction.NAVIGATE_ADDRESS.id))))
  }

  @Test
  fun valuesAreRangeChecked() {
    assertEquals(80, ActionPolicy.parseValue(EvtfAction.CHARGE_LIMIT, "80"))
    assertEquals(null, ActionPolicy.parseValue(EvtfAction.CHARGE_LIMIT, "120"))
    assertEquals(null, ActionPolicy.parseValue(EvtfAction.CHARGE_LIMIT, "abc"))
    assertEquals(22, ActionPolicy.parseValue(EvtfAction.SET_TEMPERATURE, "21,6"))
    assertEquals(16, ActionPolicy.parseValue(EvtfAction.CHARGING_AMPS, " 16 "))
  }

  @Test
  fun proximityOnlyUnlocksAndAsksWhileLocked() {
    val on = ble.copy(proximityUnlock = true)
    assertEquals(allow, decide(EvtfAction.UNLOCK, TriggerSource.PROXIMITY, locked = false, settings = on))
    assertEquals(confirm, decide(EvtfAction.UNLOCK, TriggerSource.PROXIMITY, locked = true, settings = on))
    assertEquals(allow, decide(EvtfAction.UNLOCK, TriggerSource.PROXIMITY, locked = true, settings = on.copy(proximityWhenLocked = true)))
    // Switched off, or anything but unlocking: never.
    assertEquals(PolicyDecision.Deny(DenyReason.NOT_ALLOWED_EXTERNAL), decide(EvtfAction.UNLOCK, TriggerSource.PROXIMITY, settings = ble))
    assertEquals(PolicyDecision.Deny(DenyReason.NOT_ALLOWED_EXTERNAL), decide(EvtfAction.TRUNK, TriggerSource.PROXIMITY, settings = on))
  }
}
