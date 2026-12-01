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

  fun forAction(secret: String, actionId: String): String {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
    val digest = mac.doFinal((CONTEXT + actionId).toByteArray(Charsets.UTF_8))
    return digest.take(16).joinToString("") { "%02x".format(it) } // 128 bit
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
  ): TriggerSource = when {
    matches(extraToken, triggerSecret(), actionId) -> TriggerSource.TRUSTED
    matches(uriToken, nfcSecret(), actionId) -> TriggerSource.NFC
    else -> TriggerSource.EXTERNAL
  }
}
