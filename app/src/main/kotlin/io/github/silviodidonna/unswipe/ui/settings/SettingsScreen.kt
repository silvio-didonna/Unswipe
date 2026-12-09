package io.github.silviodidonna.unswipe.ui.settings

import io.github.silviodidonna.unswipe.ui.common.transparentListItemColors
import io.github.silviodidonna.unswipe.ui.common.MaxContentWidth
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.silviodidonna.unswipe.ui.common.LargeBar
import io.github.silviodidonna.unswipe.ui.common.SectionCard
import io.github.silviodidonna.unswipe.ui.lock.LocalAppLocked
import androidx.compose.ui.platform.LocalContext
import io.github.silviodidonna.unswipe.ui.common.CheckboxRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.data.capture.CaptureSettings
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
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
fun SettingsScreen(onOpenIgnored: () -> Unit, onOpenKeepAlive: () -> Unit, onBack: () -> Unit) {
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
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = { LargeBar(stringResource(R.string.settings), scrollBehavior, onBack = onBack) },
  ) { padding ->
    SettingsContent(
      state = state,
      contentPadding = padding,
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
      onStaleHours = viewModel::setStaleHours,
      onOpenKeepAlive = onOpenKeepAlive,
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
  onStaleHours: (Int) -> Unit = {},
  onOpenKeepAlive: () -> Unit = {},
  contentPadding: PaddingValues = PaddingValues(),
) {
  // The insets go inside the scroll area, so the first and last card can scroll past the system bars.
  Column(
    modifier.fillMaxSize().verticalScroll(rememberScrollState()).consumeWindowInsets(contentPadding).padding(contentPadding),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(Modifier.widthIn(max = MaxContentWidth).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
      SectionCard(stringResource(R.string.settings_retention)) {
        ChoiceDropdown(RetentionPeriod.entries, state.retention, onRetention, title = stringResource(R.string.settings_retention), showTitle = false) {
          stringResource(it.label())
        }
      }
      SectionCard(stringResource(R.string.settings_capture)) {
        SwitchRow(R.string.settings_capture_ongoing, state.captureOngoing, onOngoing)
        SwitchRow(R.string.settings_attachments, state.attachmentsEnabled, onAttachments)
        if (state.attachmentsEnabled) {
          ListItem(
            colors = transparentListItemColors(),
            headlineContent = { Text(stringResource(R.string.settings_cap_mb, state.attachmentCapBytes / MB)) },
            supportingContent = {
              ChoiceSegments(CAP_CHOICES_MB.map { it * MB }, state.attachmentCapBytes, onCap) {
                if (it >= MB * 1024) stringResource(R.string.settings_cap_short_gb, it / (MB * 1024)) else stringResource(R.string.settings_cap_short_mb, it / MB)
              }
            },
          )
        }
      }
      if (state.attachmentsEnabled && state.apps.isNotEmpty()) {
        SectionCard(stringResource(R.string.settings_attachments_excluded)) {
          state.apps.forEach { app ->
            Box(Modifier.padding(horizontal = 16.dp)) {
              CheckboxRow(app.packageName in state.excludedApps, app.appLabel) { onExcluded(app.packageName, it) }
            }
          }
        }
      }
      SectionCard(stringResource(R.string.ignored_apps)) {
        ListItem(
          modifier = Modifier.clickable(onClick = onOpenIgnored),
          colors = transparentListItemColors(),
          headlineContent = { Text(stringResource(R.string.ignored_apps)) },
          trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        )
      }
      SectionCard(stringResource(R.string.settings_lock)) {
        SwitchRow(R.string.settings_lock_enable, state.lockEnabled, onLock)
        if (state.lockEnabled) {
          ChoiceDropdown(CaptureSettings.LOCK_GRACE_MINUTES, state.lockGraceMinutes, onGrace, title = stringResource(R.string.settings_lock), showTitle = false) {
            if (it == 0) stringResource(R.string.settings_grace_immediately) else stringResource(R.string.settings_grace_minutes, it)
          }
        }
      }
      SectionCard(stringResource(R.string.keepalive_title)) {
        ListItem(
          modifier = Modifier.clickable(onClick = onOpenKeepAlive),
          colors = transparentListItemColors(),
          headlineContent = { Text(stringResource(R.string.settings_keepalive_open)) },
          trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        )
        ChoiceDropdown(CaptureSettings.STALE_HOURS, state.staleHours, onStaleHours, title = stringResource(R.string.settings_stale_title)) {
          pluralStringResource(R.plurals.settings_stale_hours, it, it)
        }
      }
      state.storageBytes?.let { bytes ->
        SectionCard(stringResource(R.string.settings_storage)) {
          ListItem(
            colors = transparentListItemColors(),
            headlineContent = { Text(stringResource(R.string.settings_storage_used, Formatter.formatFileSize(LocalContext.current, bytes))) },
          )
        }
      }
      SectionCard(stringResource(R.string.export_title)) {
        ListItem(
          modifier = Modifier.clickable(onClick = onExport),
          colors = transparentListItemColors(),
          headlineContent = { Text(stringResource(R.string.export_all)) },
          leadingContent = { Icon(Icons.Filled.Share, contentDescription = null) },
        )
      }
      SectionCard(stringResource(R.string.settings_privacy)) {
        for (text in listOf(R.string.settings_privacy_no_internet, R.string.settings_privacy_on_device, R.string.settings_privacy_no_analytics)) {
          ListItem(colors = transparentListItemColors(), headlineContent = { Text(stringResource(text)) })
        }
        ListItem(
          modifier = Modifier.clickable(onClick = onPrivacyPolicy),
          colors = transparentListItemColors(),
          headlineContent = { Text(stringResource(R.string.privacy_policy_open)) },
          leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
        )
      }
      SectionCard(stringResource(R.string.settings_danger)) {
        Button(
          onClick = onDeleteAll,
          modifier = Modifier.padding(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
        ) { Text(stringResource(R.string.delete_all)) }
      }
    }
  }
}

private fun RetentionPeriod.label() = when (this) {
  RetentionPeriod.Days7 -> R.string.retention_7
  RetentionPeriod.Days30 -> R.string.retention_30
  RetentionPeriod.Days90 -> R.string.retention_90
  RetentionPeriod.Never -> R.string.retention_never
}

@Composable
private fun SwitchRow(label: Int, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
  ListItem(
    modifier = modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
    colors = transparentListItemColors(),
    headlineContent = { Text(stringResource(label)) },
    trailingContent = { Switch(checked = checked, onCheckedChange = null) },
  )
}

/** A row showing the current choice (and [title] above it, unless [showTitle] is false) that opens a menu with all [options]. [title] is also the click label for screen readers. */
@Composable
private fun <T> ChoiceDropdown(
  options: List<T>,
  selected: T,
  onSelect: (T) -> Unit,
  title: String,
  modifier: Modifier = Modifier,
  showTitle: Boolean = true,
  label: @Composable (T) -> String,
) {
  var open by remember { mutableStateOf(false) }
  Box(modifier) {
    ListItem(
      modifier = Modifier.clickable(role = Role.DropdownList, onClickLabel = title) { open = true },
      colors = transparentListItemColors(),
      headlineContent = { Text(label(selected)) },
      overlineContent = if (showTitle) ({ Text(title) }) else null,
      trailingContent = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
    )
    DropdownMenu(expanded = open && !LocalAppLocked.current, onDismissRequest = { open = false }) {
      options.forEach { option ->
        DropdownMenuItem(text = { Text(label(option)) }, onClick = { open = false; onSelect(option) })
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceSegments(options: List<T>, selected: T, onSelect: (T) -> Unit, label: @Composable (T) -> String) {
  SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
    options.forEachIndexed { index, option ->
      SegmentedButton(
        selected = option == selected,
        onClick = { onSelect(option) },
        modifier = Modifier.heightIn(min = 48.dp),
        shape = SegmentedButtonDefaults.itemShape(index, options.size),
        icon = {},
      ) { Text(label(option), maxLines = 1) }
    }
  }
}
