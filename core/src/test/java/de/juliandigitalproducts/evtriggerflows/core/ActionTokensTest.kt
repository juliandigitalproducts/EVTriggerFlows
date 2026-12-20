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

  @Test fun grantTokenIsBoundToActionValueAndActiveGrant() {
    val id = "a1b2c3d4e5f6"
    val token = ActionTokens.forGrant(secret, id, EvtfAction.CHARGE_LIMIT.id, " 80 ")
    val active = setOf(id)
    fun ok(t: String?, action: String?, value: String?, grants: Set<String> = active) =
      ActionTokens.matchesGrant(t, secret, action, value, isActive = { it in grants })
    assertTrue(token.startsWith("g1.$id."))
    assertEquals(id, ActionTokens.grantIdOf(token))
    assertTrue(ok(token, EvtfAction.CHARGE_LIMIT.id, "80"))
    assertFalse("other value", ok(token, EvtfAction.CHARGE_LIMIT.id, "100"))
    assertFalse("no value", ok(token, EvtfAction.CHARGE_LIMIT.id, null))
    assertFalse("other action", ok(token, EvtfAction.UNLOCK.id, "80"))
    assertFalse("revoked", ok(token, EvtfAction.CHARGE_LIMIT.id, "80", emptySet()))
    assertFalse("other install", ActionTokens.matchesGrant(token, secret.reversed(), EvtfAction.CHARGE_LIMIT.id, "80") { true })
    val forged = "g1.zzzzzzzz9." + token.substringAfterLast('.')
    assertFalse("forged id", ok(forged, EvtfAction.CHARGE_LIMIT.id, "80", setOf("zzzzzzzz9")))
    assertEquals(null, ActionTokens.grantIdOf("g1.UPPER.x"))
  }

  @Test fun aRevokedGrantTokenIsNeverTrustedEvenIfItLooksLikeAnActionToken() {
    val id = "q9w8e7r6t5"
    val token = ActionTokens.forGrant(secret, id, EvtfAction.LOCK.id, null)
    fun resolve(grants: Set<String>) = ActionTokens.resolveSource(
      EvtfAction.LOCK.id, token, null, triggerSecret = { secret }, nfcSecret = { secret.reversed() },
      grantCheck = { ActionTokens.matchesGrant(it, secret, EvtfAction.LOCK.id, null) { g -> g in grants } },
    )
    assertEquals(TriggerSource.TRUSTED, resolve(setOf(id)))
    assertEquals(TriggerSource.EXTERNAL, resolve(emptySet()))
  }
}
