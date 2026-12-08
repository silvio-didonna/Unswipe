package io.github.silviodidonna.unswipe.ui.settings

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalContext
import io.github.silviodidonna.unswipe.ui.common.CheckboxRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.data.capture.CaptureSettings
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import io.github.silviodidonna.unswipe.ui.common.BackButton
import io.github.silviodidonna.unswipe.ui.common.ConfirmDialog
import io.github.silviodidonna.unswipe.ui.common.ExportDialog
import io.github.silviodidonna.unswipe.ui.common.MessageEffect
import io.github.silviodidonna.unswipe.ui.common.openPrivacyPolicy
import io.github.silviodidonna.unswipe.ui.common.rememberExportLauncher
import io.github.silviodidonna.unswipe.ui.lock.LocalDeviceAuth
import kotlinx.coroutines.launch

private val CAP_CHOICES_MB = listOf(100L, 250L, 500L, 1024L)
private const val MB = 1024L * 1024

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onOpenIgnored: () -> Unit, onBack: () -> Unit) {
  val viewModel = hiltViewModel<SettingsViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  MessageEffect(state.message, snackbar, viewModel::messageShown)
  val auth = LocalDeviceAuth.current
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val noBrowser = stringResource(R.string.privacy_policy_unavailable)
  val noScreenLock = stringResource(R.string.lock_needs_screen_lock)
  var exporting by rememberSaveable { mutableStateOf(false) }
  var confirmDelete by rememberSaveable { mutableStateOf(false) }
  val startExport = rememberExportLauncher(viewModel::export)
  ExportDialog(
    exporting,
    onDismiss = { exporting = false },
    onChoose = {
      exporting = false
      startExport(it)
    },
  )
  if (confirmDelete) {
    ConfirmDialog(
      title = stringResource(R.string.delete_all_title),
      text = stringResource(R.string.delete_all_text),
      confirmLabel = stringResource(R.string.delete),
      onConfirm = {
        confirmDelete = false
        viewModel.deleteAll()
      },
      onDismiss = { confirmDelete = false },
    )
  }
  Scaffold(
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = { TopAppBar(title = { Text(stringResource(R.string.settings)) }, navigationIcon = { BackButton(onBack) }) },
  ) { padding ->
    SettingsContent(
      state = state,
      modifier = Modifier.padding(padding),
      onRetention = viewModel::setRetention,
      onAttachments = viewModel::setAttachmentsEnabled,
      onCap = viewModel::setAttachmentCapBytes,
      onExcluded = viewModel::setAttachmentExcluded,
      onOngoing = viewModel::setCaptureOngoing,
      // Turning the Lock on needs a successful authentication, so nobody can enable a Lock they cannot pass.
      onLock = { on ->
        when {
          !on -> viewModel.setLockEnabled(false)
          auth == null -> Unit
          !auth.canEnforce() -> scope.launch { snackbar.showSnackbar(noScreenLock) }
          else -> auth.authenticateToEnableLock()
        }
      },
      onGrace = viewModel::setLockGraceMinutes,
      onOpenIgnored = onOpenIgnored,
      onExport = { exporting = true },
      onDeleteAll = { confirmDelete = true },
      onPrivacyPolicy = { if (!context.openPrivacyPolicy()) scope.launch { snackbar.showSnackbar(noBrowser) } },
    )
  }
}

@Composable
fun SettingsContent(
  state: SettingsUiState,
  onRetention: (RetentionPeriod) -> Unit,
  onAttachments: (Boolean) -> Unit,
  onCap: (Long) -> Unit,
  onExcluded: (String, Boolean) -> Unit,
  onOngoing: (Boolean) -> Unit,
  onLock: (Boolean) -> Unit,
  onGrace: (Int) -> Unit,
  onOpenIgnored: () -> Unit,
  onExport: () -> Unit,
  onDeleteAll: () -> Unit,
  onPrivacyPolicy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier.verticalScroll(rememberScrollState())) {
    Header(R.string.settings_retention)
    ChoiceGroup(RetentionPeriod.entries, state.retention, onRetention) { stringResource(it.label()) }
    Header(R.string.settings_capture)
    SwitchRow(R.string.settings_capture_ongoing, state.captureOngoing, onOngoing)
    SwitchRow(R.string.settings_attachments, state.attachmentsEnabled, onAttachments)
    if (state.attachmentsEnabled) {
      ChoiceGroup(CAP_CHOICES_MB.map { it * MB }, state.attachmentCapBytes, onCap) { stringResource(R.string.settings_cap_mb, it / MB) }
      if (state.apps.isNotEmpty()) {
        Header(R.string.settings_attachments_excluded)
        state.apps.forEach { app ->
          Box(Modifier.padding(horizontal = 16.dp)) {
            CheckboxRow(app.packageName in state.excludedApps, app.appLabel) { onExcluded(app.packageName, it) }
          }
        }
      }
    }
    ListItem(
      modifier = Modifier.clickable(onClick = onOpenIgnored),
      headlineContent = { Text(stringResource(R.string.ignored_apps)) },
    )
    Header(R.string.settings_lock)
    SwitchRow(R.string.settings_lock_enable, state.lockEnabled, onLock)
    if (state.lockEnabled) {
      ChoiceGroup(CaptureSettings.LOCK_GRACE_MINUTES, state.lockGraceMinutes, onGrace) {
        if (it == 0) stringResource(R.string.settings_grace_immediately) else stringResource(R.string.settings_grace_minutes, it)
      }
    }
    state.storageBytes?.let { bytes ->
      Header(R.string.settings_storage)
      Text(
        stringResource(R.string.settings_storage_used, Formatter.formatFileSize(LocalContext.current, bytes)),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
      )
    }
    Header(R.string.export_title)
    ListItem(modifier = Modifier.clickable(onClick = onExport), headlineContent = { Text(stringResource(R.string.export_all)) })
    Header(R.string.privacy_policy)
    ListItem(modifier = Modifier.clickable(onClick = onPrivacyPolicy), headlineContent = { Text(stringResource(R.string.privacy_policy_open)) })
    Header(R.string.settings_danger)
    Button(
      onClick = onDeleteAll,
      modifier = Modifier.padding(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
    ) { Text(stringResource(R.string.delete_all)) }
  }
}

private fun RetentionPeriod.label() = when (this) {
  RetentionPeriod.Days7 -> R.string.retention_7
  RetentionPeriod.Days30 -> R.string.retention_30
  RetentionPeriod.Days90 -> R.string.retention_90
  RetentionPeriod.Never -> R.string.retention_never
}

@Composable
private fun Header(title: Int) {
  Text(
    stringResource(title),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp).semantics { heading() },
  )
}

@Composable
private fun SwitchRow(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(stringResource(label), modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = null)
  }
}

@Composable
private fun <T> ChoiceGroup(options: List<T>, selected: T, onSelect: (T) -> Unit, label: @Composable (T) -> String) {
  Column(Modifier.selectableGroup()) {
    options.forEach { option ->
      Row(
        Modifier.selectable(selected = option == selected, role = Role.RadioButton, onClick = { onSelect(option) })
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        RadioButton(selected = option == selected, onClick = null)
        Text(label(option))
      }
    }
  }
}
