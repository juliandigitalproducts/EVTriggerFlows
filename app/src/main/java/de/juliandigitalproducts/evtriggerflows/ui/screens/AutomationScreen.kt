package de.juliandigitalproducts.evtriggerflows.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import android.widget.Toast
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.automation.Notifier
import de.juliandigitalproducts.evtriggerflows.core.ActionPolicy
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.core.IntentContract
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import de.juliandigitalproducts.evtriggerflows.shortcut.ShortcutSync
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.ui.EvtfUiState
import de.juliandigitalproducts.evtriggerflows.ui.EvtfViewModel
import de.juliandigitalproducts.evtriggerflows.ui.NotificationRequest
import de.juliandigitalproducts.evtriggerflows.ui.PermissionState
import de.juliandigitalproducts.evtriggerflows.ui.components.ActionCheckRow

/** Settings → Automation: what Samsung Routines, Tasker, widgets, NFC tags and other apps may do. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationScreen(vm: EvtfViewModel, state: EvtfUiState, onBack: () -> Unit) {
  val s = state.settings
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var tokenVersion by remember { mutableIntStateOf(0) }
  // Tasker gets the token of one action (code review A2): choose the action, then copy its token.
  val tokenTargets = remember {
    listOf(IntentContract.ACTION_ID_SET_ACTIVE, IntentContract.ACTION_ID_SET_PASSIVE) +
      EvtfAction.entries.filter { it.enabled }.map { it.id }
  }
  var tokenAction by remember { mutableStateOf(tokenTargets.first()) }
  var tokenMenu by remember { mutableStateOf(false) }
  val token by produceState<String?>(initialValue = null, tokenVersion, tokenAction) {
    value = EvtfStore.get(context).actionToken(tokenAction)
  }
  var notifyAllowed by remember { mutableStateOf(Notifier.canNotify(context)) }
  val notifyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
    notifyAllowed = Notifier.canNotify(context)
  }
  // Re-check when the screen comes back, e.g. after notifications were allowed in the system settings.
  LifecycleResumeEffect(Unit) {
    notifyAllowed = Notifier.canNotify(context)
    onPauseOrDispose { }
  }
  var confirmRotate by remember { mutableStateOf(false) }
  var confirmNfc by remember { mutableStateOf(false) }

  val critical = EvtfAction.entries.filter { it.enabled && it in ActionPolicy.criticalDirectAllowed }
  // Allow-listable for other apps: non-critical BLE actions and basic actions that take a value (address, location).
  val nonCritical = EvtfAction.entries.filter {
    it.enabled && ((it.category == EvtfCategory.FUNCTION_A && !ActionPolicy.isCritical(it)) || (it.category == EvtfCategory.FUNCTION_B && it.needsValue))
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_automation)) },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
        },
      )
    },
  ) { padding ->
    Column(
      Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (s.demoMode) {
        androidx.compose.material3.Card(
          colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
          modifier = Modifier.fillMaxWidth().testTag(TAG_DEMO_HINT),
        ) {
          Text(
            stringResource(R.string.automation_demo_hint),
            Modifier.padding(14.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
          )
        }
      }
      RoutinesHint()
      OverlayPermissionCard()
      Text(stringResource(R.string.automation_intro), style = MaterialTheme.typography.bodyMedium)

      if (!notifyAllowed) {
        Text(stringResource(R.string.automation_notify_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        Button(
          onClick = {
            when (PermissionState.notificationRequest(context)) {
              NotificationRequest.RUNTIME_DIALOG -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionState.markNotificationsAsked(context)
                notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
              // Android 12/12L or "don't ask again": the dialog would not appear, the settings page does.
              NotificationRequest.APP_SETTINGS -> runBestEffort("open notification settings") { context.startActivity(PermissionState.notificationSettingsIntent(context)) }
            }
          },
          modifier = Modifier.testTag(TAG_ALLOW_NOTIFICATIONS),
        ) {
          Text(stringResource(R.string.automation_notify_allow))
        }
      }

      HorizontalDivider()
      Title(stringResource(R.string.automation_section_trusted))
      Toggle(stringResource(R.string.automation_when_locked), stringResource(R.string.automation_when_locked_desc), s.automationWhenLocked) {
        vm.updateSettings { it.copy(automationWhenLocked = !it.automationWhenLocked) }
      }

      HorizontalDivider()
      Title(stringResource(R.string.automation_section_critical))
      Hint(stringResource(R.string.automation_critical_desc))
      critical.forEach { action ->
        ActionCheckRow(action, action.id in s.criticalDirectIds) {
          vm.updateSettings {
            val ids = if (action.id in it.criticalDirectIds) it.criticalDirectIds - action.id else it.criticalDirectIds + action.id
            it.copy(criticalDirectIds = ids, criticalDirectWhenLocked = it.criticalDirectWhenLocked && ids.isNotEmpty())
          }
        }
      }
      if (s.criticalDirectIds.isNotEmpty()) {
        Toggle(stringResource(R.string.automation_critical_locked), stringResource(R.string.automation_critical_locked_desc), s.criticalDirectWhenLocked) {
          vm.updateSettings { it.copy(criticalDirectWhenLocked = !it.criticalDirectWhenLocked) }
        }
      }

      HorizontalDivider()
      Title(stringResource(R.string.automation_section_external))
      Hint(stringResource(R.string.automation_external_desc))
      nonCritical.forEach { action ->
        ActionCheckRow(action, action.id in s.externalActionIds) {
          vm.updateSettings {
            val ids = if (action.id in it.externalActionIds) it.externalActionIds - action.id else it.externalActionIds + action.id
            it.copy(externalActionIds = ids)
          }
        }
      }

      HorizontalDivider()
      Toggle(stringResource(R.string.automation_status_broadcast), stringResource(R.string.automation_status_broadcast_desc), s.statusBroadcast) {
        vm.updateSettings { it.copy(statusBroadcast = !it.statusBroadcast) }
      }

      HorizontalDivider()
      Title(stringResource(R.string.automation_grants_title))
      Hint(stringResource(R.string.automation_grants_desc))
      val grants by vm.grants.collectAsState(initial = emptyList())
      if (grants.isEmpty()) Hint(stringResource(R.string.automation_grants_empty))
      grants.forEach { grant ->
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
          Column(Modifier.weight(1f)) {
            Text(ShortcutSync.label(context, grant.actionId, grant.value.ifBlank { null }))
            Hint(grant.packageName.ifBlank { stringResource(R.string.create_shortcut_unknown_app) })
          }
          TextButton(onClick = { vm.revokeGrant(grant.id) }) { Text(stringResource(R.string.automation_grant_revoke)) }
        }
      }

      HorizontalDivider()
      Title(stringResource(R.string.automation_section_token))
      Hint(stringResource(R.string.automation_token_desc))
      Box {
        OutlinedButton(onClick = { tokenMenu = true }) {
          Text(stringResource(R.string.automation_token_action, ShortcutSync.label(context, tokenAction, null)))
        }
        DropdownMenu(expanded = tokenMenu, onDismissRequest = { tokenMenu = false }) {
          tokenTargets.forEach { id ->
            DropdownMenuItem(text = { Text(ShortcutSync.label(context, id, null)) }, onClick = { tokenAction = id; tokenMenu = false })
          }
        }
      }
      Text(
        token?.let { it.take(8) + "…" + it.takeLast(4) } ?: "…",
        fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.primary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = {
          token?.let {
            clipboard.setText(AnnotatedString(it))
            Toast.makeText(context, R.string.automation_token_copied, Toast.LENGTH_SHORT).show()
          }
        }) { Text(stringResource(R.string.automation_token_copy)) }
        OutlinedButton(onClick = { confirmRotate = true }) { Text(stringResource(R.string.automation_token_rotate)) }
      }
      OutlinedButton(onClick = { confirmNfc = true }) { Text(stringResource(R.string.automation_nfc_revoke)) }
    }
  }

  if (confirmRotate) {
    AlertDialog(
      onDismissRequest = { confirmRotate = false },
      title = { Text(stringResource(R.string.automation_token_rotate)) },
      text = { Text(stringResource(R.string.automation_token_rotate_desc)) },
      confirmButton = {
        TextButton(onClick = {
          confirmRotate = false
          vm.rotateTriggerToken { tokenVersion++ }
        }) { Text(stringResource(R.string.ok)) }
      },
      dismissButton = { TextButton(onClick = { confirmRotate = false }) { Text(stringResource(R.string.cancel)) } },
    )
  }
  if (confirmNfc) {
    AlertDialog(
      onDismissRequest = { confirmNfc = false },
      title = { Text(stringResource(R.string.automation_nfc_revoke)) },
      text = { Text(stringResource(R.string.automation_nfc_revoke_desc)) },
      confirmButton = {
        TextButton(onClick = {
          confirmNfc = false
          vm.rotateNfcToken()
        }) { Text(stringResource(R.string.ok)) }
      },
      dismissButton = { TextButton(onClick = { confirmNfc = false }) { Text(stringResource(R.string.cancel)) } },
    )
  }
}

@Composable
private fun Title(text: String) {
  Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun Hint(text: String) {
  Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Toggle(title: String, desc: String?, checked: Boolean, onToggle: () -> Unit) {
  Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge)
      if (desc != null) Hint(desc)
    }
    Switch(checked = checked, onCheckedChange = { onToggle() })
  }
}

/** Test tag of the "Allow notifications" button (E2E tests). */
internal const val TAG_ALLOW_NOTIFICATIONS = "automation_allow_notifications"
const val TAG_DEMO_HINT = "automation_demo_hint"
