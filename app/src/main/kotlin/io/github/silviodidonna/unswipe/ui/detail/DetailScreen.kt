package io.github.silviodidonna.unswipe.ui.detail

import io.github.silviodidonna.unswipe.ui.common.MaxContentWidth
import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import io.github.silviodidonna.unswipe.ui.common.AppIcon
import io.github.silviodidonna.unswipe.ui.common.SectionCard
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.lock.LocalAppLocked
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import io.github.silviodidonna.unswipe.ui.common.formatDuration
import io.github.silviodidonna.unswipe.ui.common.BackButton
import io.github.silviodidonna.unswipe.ui.common.ConfirmDialog
import io.github.silviodidonna.unswipe.ui.common.IgnoreAppDialog
import io.github.silviodidonna.unswipe.ui.common.MessageEffect
import io.github.silviodidonna.unswipe.ui.common.highlighted
import io.github.silviodidonna.unswipe.ui.common.searchTerms
import io.github.silviodidonna.unswipe.ui.nav.DetailRoute

private enum class DetailDialog { DeleteEntry, DeleteApp, Ignore }

@Composable
fun DetailScreen(route: DetailRoute, onBack: () -> Unit, onAppDeleted: (String) -> Unit) {
  val viewModel = hiltViewModel<DetailViewModel, DetailViewModel.Factory>(creationCallback = { it.create(route) })
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  MessageEffect(state.message, snackbar, viewModel::messageShown)
  val entry = state.entry
  LaunchedEffect(state.loaded, entry == null) { if (state.loaded && entry == null) state.deletedApp?.let(onAppDeleted) ?: onBack() }
  if (entry == null) return
  val context = LocalContext.current
  // Resolvable through the <queries> launcher intent; null when the app is gone or has no launcher.
  val launchIntent = remember(entry.packageName) { context.launchIntentOf(entry.packageName) }
  var dialog by rememberSaveable { mutableStateOf<DetailDialog?>(null) }
  when (dialog) {
    DetailDialog.DeleteEntry -> ConfirmDialog(
      title = stringResource(R.string.delete_entry_title),
      text = stringResource(R.string.delete_entry_text),
      confirmLabel = stringResource(R.string.delete),
      onConfirm = {
        dialog = null
        viewModel.deleteEntry()
      },
      onDismiss = { dialog = null },
    )
    DetailDialog.DeleteApp -> ConfirmDialog(
      title = stringResource(R.string.delete_app_title, entry.appLabel),
      text = stringResource(R.string.delete_app_text),
      confirmLabel = stringResource(R.string.delete),
      onConfirm = {
        dialog = null
        viewModel.deleteApp()
      },
      onDismiss = { dialog = null },
    )
    DetailDialog.Ignore -> IgnoreAppDialog(
      appLabel = entry.appLabel,
      onConfirm = {
        dialog = null
        viewModel.ignoreApp(it)
      },
      onDismiss = { dialog = null },
    )
    null -> Unit
  }
  DetailContent(
    state = state,
    entry = entry,
    query = route.query,
    snackbar = snackbar,
    loadImage = viewModel::loadImage,
    onOpenApp = launchIntent?.let { intent -> { context.startActivity(intent) } },
    onBack = onBack,
    onDelete = { dialog = DetailDialog.DeleteEntry },
    onIgnore = { dialog = DetailDialog.Ignore },
    onDeleteApp = { dialog = DetailDialog.DeleteApp },
  )
}

private fun Context.launchIntentOf(packageName: String): Intent? =
  packageManager.getLaunchIntentForPackage(packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailContent(
  state: DetailUiState,
  entry: EntryEntity,
  snackbar: SnackbarHostState,
  loadImage: suspend (String) -> ImageBitmap?,
  onOpenApp: (() -> Unit)?,
  onBack: () -> Unit,
  onDelete: () -> Unit,
  onIgnore: () -> Unit,
  onDeleteApp: () -> Unit,
  query: String = "",
) {
  val terms = remember(query) { searchTerms(query) }
  val marker = MaterialTheme.colorScheme.tertiaryContainer
  val onMarker = MaterialTheme.colorScheme.onTertiaryContainer
  Scaffold(
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        title = { Text(entry.appLabel) },
        navigationIcon = { BackButton(onBack) },
        actions = {
          IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_entry_title))
          }
          var open by remember { mutableStateOf(false) }
          Box {
            IconButton(onClick = { open = true }) {
              Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
            }
            DropdownMenu(expanded = open && !LocalAppLocked.current, onDismissRequest = { open = false }) {
              DropdownMenuItem(text = { Text(stringResource(R.string.ignore_app)) }, onClick = { open = false; onIgnore() })
              DropdownMenuItem(text = { Text(stringResource(R.string.delete_app_history)) }, onClick = { open = false; onDeleteApp() })
            }
          }
        },
      )
    },
  ) { padding ->
    Column(
      Modifier.fillMaxSize().verticalScroll(rememberScrollState()).consumeWindowInsets(padding).padding(padding),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(Modifier.widthIn(max = MaxContentWidth).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val context = LocalContext.current
        fun time(millis: Long) = DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_YEAR)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          AppIcon(entry.packageName, entry.appLabel)
          Text(stringResource(R.string.detail_posted, time(entry.postTime)), style = MaterialTheme.typography.labelLarge)
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
          Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            entry.title?.let { Text(highlighted(it, terms, marker, onMarker), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() }) }
            (entry.bigText ?: entry.text)?.let { Text(highlighted(it, terms, marker, onMarker), style = MaterialTheme.typography.bodyLarge) }
          }
        }
        if (state.messages.isNotEmpty()) {
          Section(R.string.detail_messages) {
            state.messages.forEach { m ->
              Text("${m.sender ?: stringResource(R.string.detail_unknown_sender)} · ${time(m.time)}", style = MaterialTheme.typography.labelMedium)
              Text(highlighted(m.text, terms, marker, onMarker))
              m.deletedTime?.let { Text(stringResource(R.string.deleted_by_sender) + " · " + time(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error) }
            }
          }
        }
        if (entry.actionLabels.isNotEmpty()) {
          Section(R.string.detail_actions) { Text(entry.actionLabels.joinToString(" · ")) }
        }
        val removal = entry.removalTime
        Text(
          if (removal == null) stringResource(R.string.detail_not_removed)
          else stringResource(
            R.string.detail_removed, time(removal), stringResource(entry.removalReason.label()), formatDuration(removal - entry.postTime),
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (state.attachments.isNotEmpty()) {
          Section(R.string.detail_attachments) {
            state.attachments.forEachIndexed { index, a -> AttachmentImage(a.fileName, index + 1, loadImage) }
          }
        }
        if (onOpenApp != null) FilledTonalButton(onClick = onOpenApp) { Text(stringResource(R.string.open_app, entry.appLabel)) }
      }
    }
  }
}

private fun RemovalReason?.label() = when (this) {
  RemovalReason.Swiped -> R.string.reason_swiped
  RemovalReason.Cancelled -> R.string.reason_cancelled
  RemovalReason.Cleared -> R.string.reason_cleared
  null -> R.string.reason_unknown
}

@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
  SectionCard(stringResource(title)) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
  }
}

@Composable
private fun AttachmentImage(fileName: String, number: Int, load: suspend (String) -> ImageBitmap?) {
  val bitmap by produceState<ImageBitmap?>(null, fileName) { value = load(fileName) }
  val description = stringResource(R.string.attachment_description, number)
  val image = bitmap
  if (image != null) {
    Image(image, contentDescription = description, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp))
  } else {
    Text(stringResource(R.string.attachment_unavailable), style = MaterialTheme.typography.bodySmall)
  }
}
