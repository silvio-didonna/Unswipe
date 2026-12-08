package io.github.silviodidonna.unswipe.ui.timeline

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.lock.LocalAppLocked
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.ui.common.BackButton
import io.github.silviodidonna.unswipe.ui.common.ConfirmDialog
import io.github.silviodidonna.unswipe.ui.common.EmptyState
import io.github.silviodidonna.unswipe.ui.common.ExportDialog
import io.github.silviodidonna.unswipe.ui.common.IgnoreAppDialog
import io.github.silviodidonna.unswipe.ui.common.MessageEffect
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.common.rememberExportLauncher
import io.github.silviodidonna.unswipe.ui.nav.TimelineRoute
import java.text.DateFormat
import java.util.Date

@Composable
fun TimelineScreen(
  route: TimelineRoute,
  onOpenEntry: (Long) -> Unit,
  onOpenApps: () -> Unit,
  onOpenSettings: () -> Unit,
  onBack: (() -> Unit)?,
) {
  val viewModel = hiltViewModel<TimelineViewModel, TimelineViewModel.Factory>(creationCallback = { it.create(route) })
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  MessageEffect(state.message, snackbar, viewModel::messageShown)
  val latestBack by rememberUpdatedState(onBack)
  LaunchedEffect(viewModel) { viewModel.back.collect { latestBack?.invoke() } }
  var exporting by rememberSaveable { mutableStateOf(false) }
  var confirm by rememberSaveable { mutableStateOf<AppAction?>(null) }
  val startExport = rememberExportLauncher(viewModel::export)
  ExportDialog(
    exporting,
    onDismiss = { exporting = false },
    onChoose = {
      exporting = false
      startExport(it)
    },
  )
  when (confirm) {
    AppAction.Ignore -> IgnoreAppDialog(
      appLabel = state.appLabel.orEmpty(),
      onConfirm = { deleteHistory ->
        confirm = null
        viewModel.ignoreApp(deleteHistory)
      },
      onDismiss = { confirm = null },
    )
    AppAction.Delete -> ConfirmDialog(
      title = stringResource(R.string.delete_app_title, state.appLabel.orEmpty()),
      text = stringResource(R.string.delete_app_text),
      confirmLabel = stringResource(R.string.delete),
      onConfirm = {
        confirm = null
        viewModel.deleteApp()
      },
      onDismiss = { confirm = null },
    )
    null -> Unit
  }
  TimelineContent(
    state = state,
    snackbar = snackbar,
    onQueryChange = viewModel::onQueryChange,
    onSwipedOnlyChange = viewModel::onSwipedOnlyChange,
    onAppFilter = viewModel::onAppFilter,
    onLoadMore = viewModel::loadMore,
    onOpenEntry = onOpenEntry,
    onOpenApps = onOpenApps,
    onOpenSettings = onOpenSettings,
    onBack = onBack,
    onExport = { exporting = true },
    onIgnore = { confirm = AppAction.Ignore },
    onDelete = { confirm = AppAction.Delete },
  )
}

private enum class AppAction { Ignore, Delete }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineContent(
  state: TimelineUiState,
  snackbar: SnackbarHostState,
  onQueryChange: (String) -> Unit,
  onSwipedOnlyChange: (Boolean) -> Unit,
  onAppFilter: (String?) -> Unit,
  onLoadMore: () -> Unit,
  onOpenEntry: (Long) -> Unit,
  onOpenApps: () -> Unit,
  onOpenSettings: () -> Unit,
  onBack: (() -> Unit)?,
  onExport: () -> Unit,
  onIgnore: () -> Unit,
  onDelete: () -> Unit,
) {
  Scaffold(
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        title = { Text(state.appLabel ?: stringResource(R.string.app_name), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = { if (onBack != null) BackButton(onBack) },
        actions = {
          IconButton(onClick = onOpenApps) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = stringResource(R.string.by_app))
          }
          IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
          }
          if (state.packageName != null) AppMenu(onExport, onIgnore, onDelete)
        },
      )
    },
  ) { padding ->
    Column(Modifier.padding(padding)) {
      SearchField(state.query, onQueryChange)
      FilterRow(state, onSwipedOnlyChange, onAppFilter, appPicker = onBack == null)
      if (state.items.isEmpty()) {
        EmptyState(stringResource(if (state.query.isBlank()) R.string.timeline_empty else R.string.search_empty))
      } else {
        EntryList(state.items, state.hasMore, onLoadMore, onOpenEntry)
      }
    }
  }
}

@Composable
private fun AppMenu(onExport: () -> Unit, onIgnore: () -> Unit, onDelete: () -> Unit) {
  var open by remember { mutableStateOf(false) }
  IconButton(onClick = { open = true }) {
    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
  }
  DropdownMenu(expanded = open && !LocalAppLocked.current, onDismissRequest = { open = false }) {
    DropdownMenuItem(text = { Text(stringResource(R.string.export_app)) }, onClick = { open = false; onExport() })
    DropdownMenuItem(text = { Text(stringResource(R.string.ignore_app)) }, onClick = { open = false; onIgnore() })
    DropdownMenuItem(text = { Text(stringResource(R.string.delete_app_history)) }, onClick = { open = false; onDelete() })
  }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
  val text: TextFieldState = rememberTextFieldState(query)
  val latest by rememberUpdatedState(onQueryChange)
  LaunchedEffect(text) { snapshotFlow { text.text.toString() }.collect { latest(it) } }
  OutlinedTextField(
    state = text,
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    label = { Text(stringResource(R.string.search)) },
    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
    trailingIcon = {
      if (text.text.isNotEmpty()) {
        IconButton(onClick = { text.clearText() }) {
          Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.clear_search))
        }
      }
    },
    lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
  )
}

@Composable
private fun FilterRow(
  state: TimelineUiState,
  onSwipedOnlyChange: (Boolean) -> Unit,
  onAppFilter: (String?) -> Unit,
  appPicker: Boolean,
) {
  Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
    FilterChip(
      selected = state.swipedOnly,
      onClick = { onSwipedOnlyChange(!state.swipedOnly) },
      label = { Text(stringResource(R.string.filter_swiped)) },
    )
    if (appPicker && state.apps.isNotEmpty()) {
      var open by remember { mutableStateOf(false) }
      androidx.compose.foundation.layout.Box {
        FilterChip(
          selected = state.packageName != null,
          onClick = { open = true },
          label = { Text(state.appLabel ?: stringResource(R.string.filter_app)) },
        )
        DropdownMenu(expanded = open && !LocalAppLocked.current, onDismissRequest = { open = false }) {
          DropdownMenuItem(text = { Text(stringResource(R.string.filter_all_apps)) }, onClick = { open = false; onAppFilter(null) })
          state.apps.forEach { app ->
            DropdownMenuItem(text = { Text(app.appLabel) }, onClick = { open = false; onAppFilter(app.packageName) })
          }
        }
      }
    }
  }
}

@Composable
private fun EntryList(items: List<TimelineItem>, hasMore: Boolean, onLoadMore: () -> Unit, onOpenEntry: (Long) -> Unit) {
  val listState = rememberLazyListState()
  val loadMore by rememberUpdatedState(onLoadMore)
  val more by rememberUpdatedState(hasMore)
  val size by rememberUpdatedState(items.size)
  LaunchedEffect(listState) {
    snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
      .collect { if (more && it >= size - LOAD_MORE_THRESHOLD) loadMore() }
  }
  val context = LocalContext.current
  val timeFormat = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
  LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
    items(items, key = { it.key }, contentType = { it::class }) { item ->
      when (item) {
        is TimelineItem.Header -> Text(
          DateUtils.formatDateTime(context, item.millis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_YEAR),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).semantics { heading() },
        )
        is TimelineItem.Row -> EntryRow(item.entry, timeFormat.format(Date(item.entry.postTime)), onOpenEntry)
      }
    }
  }
}

@Composable
private fun EntryRow(entry: EntryEntity, time: String, onOpen: (Long) -> Unit) {
  ListItem(
    modifier = Modifier.clickable { onOpen(entry.id) },
    overlineContent = { Text("${entry.appLabel} · $time", maxLines = 1, overflow = TextOverflow.Ellipsis) },
    headlineContent = { Text(entry.title ?: entry.text.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
    supportingContent = (entry.text ?: entry.bigText)?.takeIf { entry.title != null }?.let { body ->
      { Text(body, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    },
  )
}

private const val LOAD_MORE_THRESHOLD = 10
