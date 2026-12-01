package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionTokensTest {
  // Fake-Wert, zur Laufzeit gebaut, damit kein Secret-Muster im Quelltext steht
  private val secret = (0 until 24).joinToString("") { "${((it + 10) % 16).toString(16)}${((it + 1) % 16).toString(16)}" }

  @Test fun tokenOpensOnlyItsOwnAction() {
    val climate = ActionTokens.forAction(secret, EvtfAction.CLIMATE_ON.id)
    assertTrue(ActionTokens.matches(climate, secret, EvtfAction.CLIMATE_ON.id))
    assertFalse(ActionTokens.matches(climate, secret, EvtfAction.UNLOCK.id))
    assertFalse(ActionTokens.matches(climate, secret, IntentContract.ACTION_ID_SET_PASSIVE))
  }

  @Test fun tokensDifferPerActionAndInstall() {
    assertNotEquals(ActionTokens.forAction(secret, "unlock"), ActionTokens.forAction(secret, "lock"))
    assertNotEquals(ActionTokens.forAction(secret, "unlock"), ActionTokens.forAction(secret.reversed(), "unlock"))
    assertEquals(ActionTokens.forAction(secret, "unlock"), ActionTokens.forAction(secret, "unlock"))
    assertEquals(32, ActionTokens.forAction(secret, "unlock").length)
  }

  @Test fun theInstallSecretItselfIsNoLongerAToken() {
    assertFalse(ActionTokens.matches(secret, secret, EvtfAction.UNLOCK.id))
    assertFalse(ActionTokens.matches("", secret, "unlock"))
    assertFalse(ActionTokens.matches(ActionTokens.forAction(secret, "unlock"), secret, null))
  }

  @Test fun resolveSourceTrustsOnlyTheActionsOwnTokenFromTheRightSecret() {
    // Fake-Wert, zur Laufzeit gebaut, damit kein Secret-Muster im Quelltext steht
    val nfcSecret = (0 until 24).joinToString("") { (15 - it % 16).toString(16).repeat(2) }
    fun resolve(extra: String?, uri: String?, action: String = EvtfAction.LOCK.id) =
      ActionTokens.resolveSource(action, extra, uri, triggerSecret = { secret }, nfcSecret = { nfcSecret })
    val lock = ActionTokens.forAction(secret, EvtfAction.LOCK.id)
    val lockNfc = ActionTokens.forAction(nfcSecret, EvtfAction.LOCK.id)
    assertEquals(TriggerSource.TRUSTED, resolve(lock, null))
    assertEquals(TriggerSource.NFC, resolve(null, lockNfc))
    assertEquals(TriggerSource.TRUSTED, resolve(lock, lockNfc))
    // A tag's token in the extras, a shortcut's token in a URI or another action's token: just another app.
    assertEquals(TriggerSource.EXTERNAL, resolve(lockNfc, null))
    assertEquals(TriggerSource.EXTERNAL, resolve(null, lock))
    assertEquals(TriggerSource.EXTERNAL, resolve(lock, lockNfc, action = EvtfAction.UNLOCK.id))
    assertEquals(TriggerSource.EXTERNAL, resolve(null, null))
  }

  @Test fun resolveSourceReadsTheNfcSecretOnlyWhenNeeded() {
    var nfcReads = 0
    val source = ActionTokens.resolveSource(EvtfAction.LOCK.id, ActionTokens.forAction(secret, EvtfAction.LOCK.id), null,
      triggerSecret = { secret }, nfcSecret = { nfcReads++; "unused" })
    assertEquals(TriggerSource.TRUSTED, source)
    assertEquals(0, nfcReads)
  }
}
