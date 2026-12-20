package de.juliandigitalproducts.evtriggerflows.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import kotlinx.coroutines.launch
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.ui.theme.EvtfAppTheme

class NfcWriteActivity : ComponentActivity() {
  private var adapter: NfcAdapter? = null
  private var token: String = ""
  private var armedActionId: String? = null
  private var onResult: ((Boolean) -> Unit)? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    adapter = NfcAdapter.getDefaultAdapter(this)
    // Tags get their own token (Settings → Automation can revoke all tags without touching shortcuts).
    lifecycleScope.launch { token = EvtfStore.get(this@NfcWriteActivity).nfcToken() }

    setContent {
      EvtfAppTheme {
        var status by remember { mutableStateOf<String?>(null) }
        var armedLabel by remember { mutableStateOf<String?>(null) }

        val actions = remember {
          EvtfAction.entries.filter { it.enabled && !it.needsValue }
        }

        fun arm(action: EvtfAction, label: String) {
          armedActionId = action.id
          onResult = { ok ->
            runOnUiThread {
              armedActionId = null
              status = getString(if (ok) R.string.nfc_written else R.string.nfc_write_failed)
              armedLabel = null
              disableReader()
            }
          }
          armedLabel = label
          status = null
          enableReader()
        }

        NfcScreen(
          hasNfc = adapter != null,
          armedLabel = armedLabel,
          status = status,
          actions = actions,
          onPick = { arm(it, resources.getString(de.juliandigitalproducts.evtriggerflows.action.ActionInfo.labelRes(it))) },
          onCancelWrite = {
            armedActionId = null
            armedLabel = null
            disableReader()
          },
          onBack = { finish() },
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    // Reader mode ends with onPause (screen off, permission dialog …): turn it on again while a write is armed,
    // otherwise Android's own tag dispatch reads the tag and runs its EV Trigger Flows action instead of overwriting it.
    if (armedActionId != null) enableReader()
  }

  override fun onPause() {
    super.onPause()
    disableReader()
  }

  private fun enableReader() {
    val flags = NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
      NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V or
      NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK
    runBestEffort("enable NFC reader") { adapter?.enableReaderMode(this, { tag -> onTag(tag) }, flags, null) }
  }

  private fun disableReader() {
    runBestEffort("disable NFC reader") { adapter?.disableReaderMode(this) }
  }

  private fun onTag(tag: Tag) {
    val actionId = armedActionId ?: return
    if (token.isBlank()) {
      onResult?.invoke(false)
      return
    }
    // Each tag carries the token of its own action only: reading one tag does not unlock any other action.
    val uri = "evtf://run?action=$actionId&token=${de.juliandigitalproducts.evtriggerflows.core.ActionTokens.forAction(token, actionId)}"
    val message = NdefMessage(arrayOf(NdefRecord.createUri(uri)))
    val ok = writeTag(tag, message)
    onResult?.invoke(ok)
  }

  private fun writeTag(tag: Tag, message: NdefMessage): Boolean = runCatching {
    val ndef = Ndef.get(tag)
    if (ndef != null) {
      ndef.connect()
      val writable = ndef.isWritable && ndef.maxSize >= message.toByteArray().size
      if (writable) ndef.writeNdefMessage(message)
      ndef.close()
      writable
    } else {
      val formatable = NdefFormatable.get(tag) ?: return false
      formatable.connect()
      formatable.format(message)
      formatable.close()
      true
    }
  }.getOrDefault(false)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun NfcScreen(
  hasNfc: Boolean,
  armedLabel: String?,
  status: String?,
  actions: List<EvtfAction>,
  onPick: (EvtfAction) -> Unit,
  onCancelWrite: () -> Unit,
  onBack: () -> Unit,
) {
  val palette = de.juliandigitalproducts.evtriggerflows.ui.theme.EvtfColors.current
  androidx.compose.material3.Scaffold(
    topBar = {
      androidx.compose.material3.TopAppBar(
        title = { Text(stringResource(R.string.settings_nfc)) },
        navigationIcon = {
          androidx.compose.material3.IconButton(onClick = onBack) {
            androidx.compose.material3.Icon(
              androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.back),
            )
          }
        },
      )
    },
  ) { padding ->
    Column(
      Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (!hasNfc) {
        Card(
          colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            stringResource(R.string.nfc_triggers_unavailable),
            Modifier.padding(16.dp).testTag(TAG_NFC_UNAVAILABLE),
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.titleSmall,
          )
        }
      }
      de.juliandigitalproducts.evtriggerflows.ui.screens.NfcOffCard()
      Text(stringResource(R.string.nfc_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (armedLabel != null) {
        Card(
          colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(Modifier.padding(16.dp)) {
            androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(
              stringResource(R.string.nfc_hold_tag, armedLabel),
              Modifier.padding(top = 12.dp),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            androidx.compose.material3.TextButton(onClick = onCancelWrite) { Text(stringResource(R.string.cancel)) }
          }
        }
      }
      status?.let {
        Card(
          colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.titleSmall)
        }
      }
      val groups = listOf(
        R.string.nfc_group_basic to actions.filter { it.category == de.juliandigitalproducts.evtriggerflows.core.EvtfCategory.FUNCTION_B },
        R.string.menu_group_direct to actions.filter { it.category == de.juliandigitalproducts.evtriggerflows.core.EvtfCategory.FUNCTION_A },
      )
      groups.forEach { (title, list) ->
        if (list.isEmpty()) return@forEach
        Text(
          stringResource(title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(top = 8.dp),
        )
        Card(
          colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          modifier = Modifier.fillMaxWidth(),
        ) {
          list.forEachIndexed { index, action ->
            val critical = de.juliandigitalproducts.evtriggerflows.core.ActionPolicy.isCritical(action)
            // Without NFC the entries stay visible (what the feature does) but look and act disabled.
            androidx.compose.material3.ListItem(
              headlineContent = { Text(stringResource(de.juliandigitalproducts.evtriggerflows.action.ActionInfo.labelRes(action))) },
              supportingContent = if (critical) {
                { Text(stringResource(R.string.nfc_critical_hint), color = palette.critical) }
              } else null,
              leadingContent = {
                androidx.compose.material3.Icon(
                  de.juliandigitalproducts.evtriggerflows.ui.components.iconFor(action),
                  contentDescription = null,
                  tint = if (critical) palette.critical else palette.accent,
                )
              },
              colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
              modifier = Modifier
                .alpha(if (hasNfc) 1f else DISABLED_ALPHA)
                .clickable(enabled = hasNfc && armedLabel == null) { onPick(action) }
                .testTag(nfcActionTag(action)),
            )
            if (index < list.lastIndex) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }
        }
      }
    }
  }
}

private const val DISABLED_ALPHA = .38f

const val TAG_NFC_UNAVAILABLE = "nfc_unavailable"

fun nfcActionTag(action: EvtfAction) = "nfc_action_${action.id}"
