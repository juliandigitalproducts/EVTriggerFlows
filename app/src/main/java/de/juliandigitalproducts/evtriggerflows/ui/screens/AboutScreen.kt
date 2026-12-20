package de.juliandigitalproducts.evtriggerflows.ui.screens

import androidx.core.net.toUri
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Source
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.juliandigitalproducts.evtriggerflows.BuildConfig
import de.juliandigitalproducts.evtriggerflows.R
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit, onOpenLicenses: () -> Unit, onOpenNotices: () -> Unit) {
  val context = LocalContext.current
  val privacyUrl = stringResource(R.string.about_privacy_url)
  val websiteUrl = stringResource(R.string.about_website_url)
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_about)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
          }
        },
      )
    },
  ) { padding ->
    Column(
      Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
      Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))
      Text(stringResource(R.string.about_description), style = MaterialTheme.typography.bodyMedium)
      Text(stringResource(R.string.about_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(stringResource(R.string.about_license), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      HorizontalDivider()
      LinkRow(stringResource(R.string.about_licenses), Icons.Filled.Source, onOpenLicenses)
      LinkRow(stringResource(R.string.about_privacy), Icons.Filled.Policy) {
        context.openAboutUrl(privacyUrl)
      }
      SourceCodeLink()
      LinkRow(stringResource(R.string.about_website), Icons.Filled.Public) {
        context.openAboutUrl(websiteUrl)
      }
      LinkRow(stringResource(R.string.about_notices), Icons.Filled.Description, onOpenNotices)
    }
  }
}

@Composable
internal fun SourceCodeLink() {
  val context = LocalContext.current
  val url = stringResource(R.string.about_source_url)
  LinkRow(stringResource(R.string.about_source), Icons.Filled.Code) {
    context.openAboutUrl(url)
  }
}

private fun android.content.Context.openAboutUrl(url: String) {
  runBestEffort("open about link") { startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
}
