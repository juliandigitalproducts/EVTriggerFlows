package de.juliandigitalproducts.evtriggerflows.shortcut

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.AppScope
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.automation.RunActionActivity
import de.juliandigitalproducts.evtriggerflows.core.ActionTokens
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.IntentContract
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore

/**
 * Launcher shortcuts. Each carries the token of its own action, which is what makes Samsung Routines (which starts
 * these shortcuts) a trusted trigger. [refresh] re-issues dynamic and pinned shortcuts after the secret is renewed
 * and at every app start (so shortcuts from versions with the install-wide token are converted automatically).
 */
object ShortcutSync {
  private const val PIN_PREFIX = "pin_"

  fun refresh(context: Context) {
    val app = context.applicationContext
    val store = EvtfStore.get(app)
    AppScope.background.launch {
      val settings = store.settings.first()
      val secret = store.triggerToken()
      // Icon-menu actions first (rank 0–3: the launcher shows these), then the extra routine actions.
      val ids = publishedActionIds(app, settings.launcherMenuActionIds, settings.routineActionIds)
      val plain = ids.mapIndexed { rank, id -> build(app, "dyn_$id", id, null, secret, rank) }
      // Fixed-value actions after the plain ones, as long as the launcher accepts more shortcuts.
      val presets = settings.presets.mapNotNull { parsePreset(it) }
        .take((maxPublished(app) - plain.size).coerceAtLeast(0))
        .mapIndexed { i, (id, value) -> build(app, presetShortcutId(id, value), id, value, secret, plain.size + i) }
      val dynamic = plain + presets
      runBestEffort("refresh shortcuts") { ShortcutManagerCompat.setDynamicShortcuts(app, dynamic) }
      runBestEffort("refresh pinned shortcuts") {
        val pinned = ShortcutManagerCompat.getShortcuts(app, ShortcutManagerCompat.FLAG_MATCH_PINNED)
          .filter { it.id.startsWith(PIN_PREFIX) }
          .mapNotNull { info ->
            val intent = info.intent
            val actionId = intent.getStringExtra(IntentContract.EXTRA_ACTION_ID) ?: return@mapNotNull null
            build(app, info.id, actionId, intent.getStringExtra(IntentContract.EXTRA_VALUE), secret)
          }
        if (pinned.isNotEmpty()) ShortcutManagerCompat.updateShortcuts(app, pinned)
      }
    }
  }

  /** Max number of app shortcuts this launcher accepts (usually 15); Samsung Routines lists these. */
  fun maxPublished(context: Context): Int =
    runCatching { ShortcutManagerCompat.getMaxShortcutCountPerActivity(context) }.getOrDefault(5).coerceIn(4, 15)

  fun publishedActionIds(context: Context, menu: List<String>, routine: List<String>): List<String> {
    val valid = { id: String -> EvtfAction.fromId(id)?.let { !it.needsValue } == true }
    val first = menu.filter(valid).distinct().take(4)
    val extra = routine.filter { valid(it) && it !in first }.distinct()
    return (first + extra).take(maxPublished(context))
  }

  /** "set_temperature|21" → (action id, value); null if malformed or the action takes no value. */
  fun parsePreset(entry: String): Pair<String, String>? {
    val id = entry.substringBefore('|')
    val value = entry.substringAfter('|', "").trim()
    val action = EvtfAction.fromId(id) ?: return null
    if (!action.needsValue || value.isEmpty()) return null
    return id to value
  }

  fun presetEntry(actionId: String, value: String): String = "$actionId|${value.trim()}"

  private fun presetShortcutId(actionId: String, value: String): String =
    "dyn_p_${actionId}_" + value.filter { it.isLetterOrDigit() }.take(20) + "_" + Integer.toHexString(value.hashCode())

  fun pinToHome(context: Context, action: EvtfAction, value: String? = null) = pinToHome(context, action.id, value)

  fun pinToHome(context: Context, actionId: String, value: String? = null) {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return
    val store = EvtfStore.get(context)
    AppScope.background.launch {
      val info = build(context, "$PIN_PREFIX${actionId}_${System.currentTimeMillis()}", actionId, value, store.triggerToken())
      runBestEffort("request pinned shortcut") { ShortcutManagerCompat.requestPinShortcut(context, info, null) }
    }
  }

  /**
   * A shortcut for the CREATE_SHORTCUT flow (Tasker, launchers, possibly Samsung Routines). It carries a grant token
   * of its own for [callerPackage] (code review E1): bound to this action and value, revocable in Automation.
   */
  suspend fun forCreateShortcut(context: Context, actionId: String, value: String?, callerPackage: String?): ShortcutInfoCompat {
    val token = EvtfStore.get(context).createGrant(callerPackage, actionId, value)
    return build(context, "$PIN_PREFIX${actionId}_${System.currentTimeMillis()}", actionId, value, token = token)
  }

  fun label(context: Context, actionId: String, value: String?): String {
    val base = when (actionId) {
      IntentContract.ACTION_ID_SET_ACTIVE -> context.getString(R.string.shortcut_set_active)
      IntentContract.ACTION_ID_SET_PASSIVE -> context.getString(R.string.shortcut_set_passive)
      else -> EvtfAction.fromId(actionId)?.let { context.getString(ActionInfo.labelRes(it)) } ?: actionId
    }
    if (value.isNullOrBlank()) return base
    val unit = when (EvtfAction.fromId(actionId)) {
      EvtfAction.SET_TEMPERATURE -> " °C"
      EvtfAction.CHARGE_LIMIT -> " %"
      EvtfAction.CHARGING_AMPS -> " A"
      else -> ""
    }
    return "$base: ${value.trim()}$unit"
  }

  /** [secret]: the install secret; the shortcut gets only the token of [actionId]. */
  private fun build(
    context: Context, id: String, actionId: String, value: String?, secret: String? = null, rank: Int = 0, token: String? = null,
  ): ShortcutInfoCompat {
    val label = label(context, actionId, value)
    val intent = Intent(context, RunActionActivity::class.java).apply {
      action = IntentContract.ACTION_RUN
      putExtra(IntentContract.EXTRA_ACTION_ID, actionId)
      if (!value.isNullOrBlank()) putExtra(IntentContract.EXTRA_VALUE, value)
      putExtra(IntentContract.EXTRA_TOKEN, token ?: ActionTokens.forAction(requireNotNull(secret), actionId))
    }
    return ShortcutInfoCompat.Builder(context, id)
      .setShortLabel(label.take(24))
      .setLongLabel(label)
      .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
      .setIntent(intent)
      .setRank(rank)
      .build()
  }
}
