package de.juliandigitalproducts.evtriggerflows.shortcut

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.core.IntentContract
import de.juliandigitalproducts.evtriggerflows.ui.screens.ValueInputDialog
import de.juliandigitalproducts.evtriggerflows.ui.theme.EvtfAppTheme

/**
 * Android's "create shortcut" flow (ACTION_CREATE_SHORTCUT): lets Tasker, launchers and automation apps pick
 * any EV Trigger Flows action, including a value (address, charge limit …). The returned shortcut carries EV Trigger Flows's token, so
 * the app the user created it in can run it as a trusted trigger.
 */
class CreateShortcutActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setResult(Activity.RESULT_CANCELED)
    // The shortcut (with its own grant token) goes to the calling app: show the user who that is, by package name
    // too – the label alone can be faked (code review E1).
    val callerPackage = callingActivity?.packageName
    val caller = callerPackage?.let { pkg ->
      runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
    }
    val actions = EvtfAction.entries.filter { it.enabled }
    val ids = listOf(IntentContract.ACTION_ID_SET_ACTIVE, IntentContract.ACTION_ID_SET_PASSIVE) +
      actions.filter { it.category == EvtfCategory.FUNCTION_B }.map { it.id } +
      actions.filter { it.category == EvtfCategory.FUNCTION_A }.map { it.id }

    setContent {
      EvtfAppTheme {
        var valueAction by remember { mutableStateOf<EvtfAction?>(null) }
        var confirm by remember { mutableStateOf<Pair<String, String?>?>(null) }
        Surface(Modifier.fillMaxSize()) {
          Column(Modifier.systemBarsPadding().padding(16.dp)) {
            Text(stringResource(R.string.create_shortcut_title), style = MaterialTheme.typography.titleLarge)
            if (caller != null) {
              Text(
                stringResource(R.string.create_shortcut_for, caller),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
              )
            }
            Text(
              stringResource(R.string.create_shortcut_desc),
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(vertical = 8.dp),
            )
            val palette = de.juliandigitalproducts.evtriggerflows.ui.theme.EvtfColors.current
            LazyColumn {
              items(ids) { id ->
                val action = EvtfAction.fromId(id)
                val critical = action != null && de.juliandigitalproducts.evtriggerflows.core.ActionPolicy.isCritical(action)
                val icon = when {
                  action != null -> de.juliandigitalproducts.evtriggerflows.ui.components.iconFor(action)
                  id == IntentContract.ACTION_ID_SET_ACTIVE -> androidx.compose.material.icons.Icons.Filled.PlayArrow
                  else -> androidx.compose.material.icons.Icons.Filled.Pause
                }
                androidx.compose.material3.ListItem(
                  headlineContent = { Text(ShortcutSync.label(this@CreateShortcutActivity, id, null)) },
                  leadingContent = {
                    androidx.compose.material3.Icon(icon, contentDescription = null, tint = if (critical) palette.critical else palette.accent)
                  },
                  colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                  modifier = Modifier.clickable {
                    if (action != null && action.needsValue) valueAction = action else confirm = id to null
                  },
                )
              }
            }
          }
        }
        valueAction?.let { action ->
          ValueInputDialog(
            action = action,
            onConfirm = { v -> valueAction = null; confirm = action.id to v },
            onDismiss = { valueAction = null },
          )
        }
        confirm?.let { (id, value) ->
          androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.create_shortcut_confirm_title)) },
            text = {
              Text(
                stringResource(
                  R.string.create_shortcut_confirm_text,
                  caller ?: stringResource(R.string.create_shortcut_unknown_app),
                  callerPackage ?: "?",
                  ShortcutSync.label(this@CreateShortcutActivity, id, value),
                ),
              )
            },
            confirmButton = {
              androidx.compose.material3.TextButton(onClick = { confirm = null; finishWith(id, value, callerPackage) }) {
                Text(stringResource(R.string.create_shortcut_allow))
              }
            },
            dismissButton = {
              androidx.compose.material3.TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel)) }
            },
          )
        }
      }
    }
  }

  private fun finishWith(actionId: String, value: String?, callerPackage: String?) {
    lifecycleScope.launch {
      val info = ShortcutSync.forCreateShortcut(this@CreateShortcutActivity, actionId, value, callerPackage)
      setResult(Activity.RESULT_OK, ShortcutManagerCompat.createShortcutResultIntent(this@CreateShortcutActivity, info))
      finish()
    }
  }
}
