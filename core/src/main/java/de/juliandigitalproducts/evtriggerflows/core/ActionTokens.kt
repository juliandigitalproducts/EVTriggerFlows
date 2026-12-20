package de.juliandigitalproducts.evtriggerflows.core

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * One token per action (code review A2). EV Trigger Flows hands tokens to launchers, Samsung Routines and Tasker; before, one
 * install-wide token let anyone holding a single shortcut run every action as trusted, critical ones included.
 * Now a token is HMAC-SHA256(install secret, action id) and only opens its own action. The value (charge limit,
 * temperature …) is not part of it, so Tasker can still pass a variable; ActionPolicy range-checks it.
 */
object ActionTokens {
  private const val CONTEXT = "evtf-action-token:v1:"
  private const val GRANT_CONTEXT = "evtf-grant-token:v1:"
  /** Prefix of a grant token (see [forGrant]): `g1.<grant id>.<mac>`. */
  const val GRANT_PREFIX = "g1."
  private val GRANT_ID = Regex("^[a-z0-9]{8,32}$")

  private fun mac(secret: String, message: String): String {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
    val digest = mac.doFinal(message.toByteArray(Charsets.UTF_8))
    return digest.take(16).joinToString("") { "%02x".format(it) } // 128 bit
  }

  fun forAction(secret: String, actionId: String): String = mac(secret, CONTEXT + actionId)

  /**
   * Token for one other app (code review E1): issued through Android's "create shortcut" dialog after the user
   * confirmed the app by its package name. It is bound to the action AND the value picked in the dialog and
   * carries its own grant id, so each grant can be revoked on its own without touching EV Trigger Flows's shortcuts.
   */
  fun forGrant(secret: String, grantId: String, actionId: String, value: String?): String {
    require(GRANT_ID.matches(grantId)) { "invalid grant id" }
    return GRANT_PREFIX + grantId + "." + mac(secret, GRANT_CONTEXT + grantId + "|" + actionId + "|" + value.orEmpty().trim())
  }

  /** Grant id of a grant token, or null if [candidate] is none. */
  fun grantIdOf(candidate: String?): String? {
    if (candidate == null || !candidate.startsWith(GRANT_PREFIX)) return null
    val id = candidate.removePrefix(GRANT_PREFIX).substringBefore('.', "")
    return id.takeIf { GRANT_ID.matches(it) }
  }

  /** Constant-time check of a grant token for exactly this action and value; [isActive] says if the grant still exists. */
  fun matchesGrant(candidate: String?, secret: String, actionId: String?, value: String?, isActive: (String) -> Boolean): Boolean {
    val id = grantIdOf(candidate) ?: return false
    if (actionId.isNullOrBlank() || secret.isBlank() || !isActive(id)) return false
    val expected = forGrant(secret, id, actionId, value)
    return java.security.MessageDigest.isEqual(candidate!!.toByteArray(Charsets.UTF_8), expected.toByteArray(Charsets.UTF_8))
  }

  /** Constant-time check of [candidate] against the token of [actionId]. */
  fun matches(candidate: String?, secret: String, actionId: String?): Boolean {
    if (candidate.isNullOrBlank() || actionId.isNullOrBlank() || secret.isBlank()) return false
    val expected = forAction(secret, actionId)
    return java.security.MessageDigest.isEqual(candidate.toByteArray(Charsets.UTF_8), expected.toByteArray(Charsets.UTF_8))
  }

  /**
   * Trust level of an incoming request for [actionId]. [extraToken] comes from intent extras (shortcuts, widgets,
   * Tasker) and must be that action's token from [triggerSecret]; [uriToken] from an `evtf://run?token=…` URI (NFC
   * tags) and must be that action's token from [nfcSecret]. Never trust a source named by the caller.
   * The secrets are read only when needed (the app creates a missing one on first read).
   */
  inline fun resolveSource(
    actionId: String?,
    extraToken: String?,
    uriToken: String?,
    triggerSecret: () -> String,
    nfcSecret: () -> String,
    grantCheck: (String?) -> Boolean = { false },
  ): TriggerSource = when {
    grantIdOf(extraToken) != null -> if (grantCheck(extraToken)) TriggerSource.TRUSTED else TriggerSource.EXTERNAL
    matches(extraToken, triggerSecret(), actionId) -> TriggerSource.TRUSTED
    matches(uriToken, nfcSecret(), actionId) -> TriggerSource.NFC
    else -> TriggerSource.EXTERNAL
  }
}
