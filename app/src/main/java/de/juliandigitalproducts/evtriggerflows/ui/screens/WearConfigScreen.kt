package de.juliandigitalproducts.evtriggerflows.ui.screens

import androidx.core.net.toUri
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import de.juliandigitalproducts.evtriggerflows.action.ActionInfo
import de.juliandigitalproducts.evtriggerflows.core.WearContract
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import de.juliandigitalproducts.evtriggerflows.ui.components.iconFor
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.ui.EvtfUiState
import de.juliandigitalproducts.evtriggerflows.ui.EvtfViewModel
import de.juliandigitalproducts.evtriggerflows.ui.components.ActionCheckRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WearConfigScreen(
  vm: EvtfViewModel,
  state: EvtfUiState,
  onBack: () -> Unit,
  onPairWatch: () -> Unit = {},
  onWatchKeyCard: () -> Unit = {},
) {
  // The watch can't ask for a value (address, percent …), so those actions aren't offered there.
  val funcB = EvtfAction.entries.filter { it.category == EvtfCategory.FUNCTION_B && it.enabled && !it.needsValue }
  val funcA = EvtfAction.entries.filter { it.category == EvtfCategory.FUNCTION_A && it.enabled && !it.needsValue }
  val defaultIds = funcB.filter { !it.beta }.map { it.id }
  val current = state.settings.wearActionIds.ifEmpty { defaultIds }

  fun toggle(action: EvtfAction) {
    val next = if (action.id in current) current - action.id else current + action.id
    vm.setWearActions(next.mapNotNull { EvtfAction.fromId(it) })
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_wear)) },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
        },
      )
    },
  ) { padding ->
    Column(
      Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(stringResource(R.string.settings_wear_desc), style = MaterialTheme.typography.bodyMedium)
      WatchSetupHint()
      OverlayPermissionCard()
      WatchPairCard(onPairWatch)
      WatchFeatureCard(
        title = stringResource(R.string.wear_keycard_title),
        text = stringResource(R.string.wear_keycard_card_desc),
        onOpen = onWatchKeyCard,
      )
      WatchLayoutSection(state.settings.wearGrid) { grid -> vm.updateSettings { it.copy(wearGrid = grid) } }
      WatchComplicationSection(state.settings.wearComplicationIds, funcA + funcB) { ids -> vm.updateSettings { it.copy(wearComplicationIds = ids) } }
      SectionLabel(stringResource(R.string.wear_actions_title))
      Text(
        stringResource(R.string.wear_actions_desc, if (state.settings.wearGrid == WearContract.GRID_LARGE) 7 else 4),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      funcB.forEach { action -> ActionCheckRow(action, action.id in current) { toggle(action) } }
      Text(
        stringResource(R.string.menu_group_direct),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
      )
      funcA.forEach { action -> ActionCheckRow(action, action.id in current) { toggle(action) } }
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
  )
}

/** 4 or 7 big tiles on the watch's first screen (square watches: 2×2 or 3×3). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatchLayoutSection(grid: Int, onChange: (Int) -> Unit) {
  SectionLabel(stringResource(R.string.wear_layout_title))
  Text(stringResource(R.string.wear_layout_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
    FilterChip(
      selected = grid != WearContract.GRID_LARGE,
      onClick = { onChange(WearContract.GRID_SMALL) },
      label = { Text(stringResource(R.string.wear_layout_small)) },
    )
    FilterChip(
      selected = grid == WearContract.GRID_LARGE,
      onClick = { onChange(WearContract.GRID_LARGE) },
      label = { Text(stringResource(R.string.wear_layout_large)) },
    )
  }
}

/** What the watch-face complications offer: status values are separate sources, actions sit in four slots. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatchComplicationSection(ids: List<String>, choices: List<EvtfAction>, onChange: (List<String>) -> Unit) {
  SectionLabel(stringResource(R.string.wear_complications_title))
  Text(stringResource(R.string.wear_complications_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  val slots = (0 until WearContract.COMPLICATION_SLOTS).map { ids.getOrNull(it) ?: WearContract.DEFAULT_COMPLICATION_IDS[it] }
  slots.forEachIndexed { index, id ->
    var open by remember { mutableStateOf(false) }
    val selected = EvtfAction.fromId(id)
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }, modifier = Modifier.padding(top = 6.dp)) {
      OutlinedTextField(
        value = selected?.let { stringResource(ActionInfo.labelRes(it)) } ?: id,
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(R.string.wear_complication_slot, index + 1)) },
        leadingIcon = { selected?.let { Icon(iconFor(it), contentDescription = null) } },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
      )
      ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        choices.forEach { action ->
          DropdownMenuItem(
            text = { Text(stringResource(ActionInfo.labelRes(action))) },
            leadingIcon = { Icon(iconFor(action), contentDescription = null) },
            onClick = {
              open = false
              onChange(slots.toMutableList().also { it[index] = action.id })
            },
          )
        }
      }
    }
  }
}

/** Entry to the watch-pairing assistant (direct Bluetooth control from the watch). */
@Composable
private fun WatchPairCard(onOpen: () -> Unit) =
  WatchFeatureCard(stringResource(R.string.wear_pair_title), stringResource(R.string.wear_pair_card_desc), onOpen)

/**
 * Tells what to do when no watch is connected or EV Trigger Flows isn't installed on it: everything on this screen
 * needs EV Trigger Flows running on the watch.
 */
@Composable
private fun WatchSetupHint() {
  val context = androidx.compose.ui.platform.LocalContext.current
  var reach by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(de.juliandigitalproducts.evtriggerflows.wear.WatchLink.Reach.UNKNOWN) }
  androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
    val job = kotlinx.coroutines.MainScope().launch {
      val state = de.juliandigitalproducts.evtriggerflows.debug.DebugReport.refreshWatch(context)
      reach = if (state != null) de.juliandigitalproducts.evtriggerflows.wear.WatchLink.Reach.OK else de.juliandigitalproducts.evtriggerflows.wear.WatchLink.reach.value
    }
    onPauseOrDispose { job.cancel() }
  }
  val (title, text) = when (reach) {
    de.juliandigitalproducts.evtriggerflows.wear.WatchLink.Reach.NO_WATCH -> R.string.wear_setup_no_watch_title to R.string.wear_setup_no_watch_text
    de.juliandigitalproducts.evtriggerflows.wear.WatchLink.Reach.NO_APP -> R.string.wear_setup_no_app_title to
      if (de.juliandigitalproducts.evtriggerflows.BuildConfig.PLAY_STORE) R.string.wear_setup_no_app_text_play else R.string.wear_setup_no_app_text
    else -> return
  }
  androidx.compose.material3.Card(
    colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
  ) {
    Column(Modifier.padding(14.dp)) {
      Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
      stringResource(text).split('\n').filter { it.isNotBlank() }.forEachIndexed { i, line ->
        Text("${i + 1}. ${line.trim()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(top = 4.dp))
      }
      androidx.compose.material3.Button(
        onClick = {
          runBestEffort("open watch installer") {
            context.startActivity(
              // The Play build installs the watch app from Google Play, never from an APK download.
              android.content.Intent(android.content.Intent.ACTION_VIEW, (if (de.juliandigitalproducts.evtriggerflows.BuildConfig.PLAY_STORE) "market://details?id=${context.packageName}" else RELEASES_URL).toUri())
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
          }
        },
        modifier = Modifier.padding(top = 8.dp),
      ) { Text(stringResource(if (de.juliandigitalproducts.evtriggerflows.BuildConfig.PLAY_STORE) R.string.wear_setup_open_play else R.string.wear_setup_download)) }
    }
  }
}

private const val RELEASES_URL = "https://allinonemediamanager.de/dl/evtf/wear"

@Composable
private fun WatchFeatureCard(title: String, text: String, onOpen: () -> Unit) {
  androidx.compose.material3.Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
      }
      val startLabel = stringResource(R.string.watch_start_assistant, title)
      androidx.compose.material3.Button(
        onClick = onOpen,
        modifier = Modifier.padding(start = 10.dp).semantics { contentDescription = startLabel },
      ) {
        Text(stringResource(R.string.pair_open_assistant_short))
      }
    }
  }
}
