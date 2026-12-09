package io.github.silviodidonna.unswipe.ui.timeline

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.silviodidonna.unswipe.ui.common.AppIcon
import io.github.silviodidonna.unswipe.ui.common.LargeBar
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.lock.LocalAppLocked
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.ui.common.ConfirmDialog
import io.github.silviodidonna.unswipe.ui.common.EmptyState
import io.github.silviodidonna.unswipe.ui.common.ExportDialog
import io.github.silviodidonna.unswipe.ui.common.IgnoreAppDialog
import io.github.silviodidonna.unswipe.ui.common.MessageEffect
import io.github.silviodidonna.unswipe.ui.common.highlightRanges
import io.github.silviodidonna.unswipe.ui.common.highlighted
import io.github.silviodidonna.unswipe.ui.common.searchTerms
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.common.rememberExportLauncher
import io.github.silviodidonna.unswipe.ui.nav.TimelineRoute
import io.github.silviodidonna.unswipe.ui.recording.KeepAliveCard
import io.github.silviodidonna.unswipe.ui.recording.KeepAliveHint
import java.text.DateFormat
import java.util.Date

@Composable
fun TimelineScreen(
  route: TimelineRoute,
  onOpenEntry: (Long, String) -> Unit,
  onOpenApps: () -> Unit,
  onOpenSettings: () -> Unit,
  onBack: (() -> Unit)?,
  hint: KeepAliveHint,
  onOpenHint: () -> Unit,
  onDismissHint: () -> Unit,
) {
  val viewModel = hiltViewModel<TimelineViewModel, TimelineViewModel.Factory>(creationCallback = { it.create(route) })
  val state by viewModel.state.collectAsStateWithLifecycle()
  val items = viewModel.items.collectAsLazyPagingItems()
  val firstPageLoaded = items.loadState.refresh !is LoadState.Loading
  LaunchedEffect(firstPageLoaded) { if (firstPageLoaded) viewModel.onFirstPageLoaded() }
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
    items = items,
    snackbar = snackbar,
    onQueryChange = viewModel::onQueryChange,
    onSwipedOnlyChange = viewModel::onSwipedOnlyChange,
    onAppToggled = viewModel::onAppToggled,
    onAppFilterCleared = viewModel::onAppFilterCleared,
    onOpenEntry = onOpenEntry,
    onOpenApps = onOpenApps,
    onOpenSettings = onOpenSettings,
    onBack = onBack,
    onExport = { exporting = true },
    onIgnore = { confirm = AppAction.Ignore },
    onDelete = { confirm = AppAction.Delete },
    hint = hint,
    onOpenHint = onOpenHint,
    onDismissHint = onDismissHint,
  )
}

private enum class AppAction { Ignore, Delete }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineContent(
  state: TimelineUiState,
  items: LazyPagingItems<TimelineItem>,
  snackbar: SnackbarHostState,
  onQueryChange: (String) -> Unit,
  onSwipedOnlyChange: (Boolean) -> Unit,
  onAppToggled: (String) -> Unit,
  onAppFilterCleared: () -> Unit,
  onOpenEntry: (Long, String) -> Unit,
  onOpenApps: () -> Unit,
  onOpenSettings: () -> Unit,
  onBack: (() -> Unit)?,
  onExport: () -> Unit,
  onIgnore: () -> Unit,
  onDelete: () -> Unit,
  hint: KeepAliveHint = KeepAliveHint.None,
  onOpenHint: () -> Unit = {},
  onDismissHint: () -> Unit = {},
) {
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      LargeBar(
        title = state.appLabel ?: stringResource(R.string.app_name),
        scrollBehavior = scrollBehavior,
        onBack = onBack,
        actions = {
          IconButton(onClick = onOpenApps) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = stringResource(R.string.by_app))
          }
          IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
          }
          if (state.packages.isNotEmpty()) AppMenu(single = state.singlePackage != null, onExport, onIgnore, onDelete)
        },
      )
    },
  ) { padding ->
    EntryList(
      state = state,
      items = items,
      padding = padding,
      onQueryChange = onQueryChange,
      onSwipedOnlyChange = onSwipedOnlyChange,
      onAppToggled = onAppToggled,
      onAppFilterCleared = onAppFilterCleared,
      appPicker = onBack == null,
      onOpenEntry = onOpenEntry,
      hint = hint,
      onOpenHint = onOpenHint,
      onDismissHint = onDismissHint,
    )
  }
}

@Composable
private fun AppMenu(single: Boolean, onExport: () -> Unit, onIgnore: () -> Unit, onDelete: () -> Unit) {
  var open by remember { mutableStateOf(false) }
  IconButton(onClick = { open = true }) {
    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
  }
  DropdownMenu(expanded = open && !LocalAppLocked.current, onDismissRequest = { open = false }) {
    DropdownMenuItem(text = { Text(stringResource(if (single) R.string.export_app else R.string.export_filtered)) }, onClick = { open = false; onExport() })
    if (single) {
      DropdownMenuItem(text = { Text(stringResource(R.string.ignore_app)) }, onClick = { open = false; onIgnore() })
      DropdownMenuItem(text = { Text(stringResource(R.string.delete_app_history)) }, onClick = { open = false; onDelete() })
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
  val text: TextFieldState = rememberTextFieldState(query)
  val latest by rememberUpdatedState(onQueryChange)
  LaunchedEffect(text) { snapshotFlow { text.text.toString() }.collect { latest(it) } }
  val focus = LocalFocusManager.current
  // Material search bar kept collapsed: the results are the timeline below, not a separate search view.
  SearchBar(
    inputField = {
      SearchBarDefaults.InputField(
        state = text,
        onSearch = { focus.clearFocus() },
        expanded = false,
        onExpandedChange = {},
        placeholder = { Text(stringResource(R.string.search)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (text.text.isNotEmpty()) {
            IconButton(onClick = { text.clearText() }) {
              Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.clear_search))
            }
          }
        },
      )
    },
    expanded = false,
    onExpandedChange = {},
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    windowInsets = WindowInsets(0),
    content = {},
  )
}

@Composable
private fun FilterRow(
  state: TimelineUiState,
  onSwipedOnlyChange: (Boolean) -> Unit,
  onAppToggled: (String) -> Unit,
  onAppFilterCleared: () -> Unit,
  appPicker: Boolean,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = state.swipedOnly,
      onClick = { onSwipedOnlyChange(!state.swipedOnly) },
      label = { Text(stringResource(R.string.filter_swiped)) },
      leadingIcon = if (state.swipedOnly) ({ Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }) else null,
    )
    if (appPicker && state.apps.isNotEmpty()) {
      var picking by rememberSaveable { mutableStateOf(false) }
      AppFilterChips(state, onAppToggled, onOpenPicker = { picking = true })
      if (picking && !LocalAppLocked.current) {
        AppFilterSheet(state.apps, state.packages, onAppToggled, onAppFilterCleared, onDismiss = { picking = false })
      }
    }
  }
}

@Composable
private fun EntryList(
  state: TimelineUiState,
  items: LazyPagingItems<TimelineItem>,
  padding: PaddingValues,
  onQueryChange: (String) -> Unit,
  onSwipedOnlyChange: (Boolean) -> Unit,
  onAppToggled: (String) -> Unit,
  onAppFilterCleared: () -> Unit,
  appPicker: Boolean,
  onOpenEntry: (Long, String) -> Unit,
  hint: KeepAliveHint,
  onOpenHint: () -> Unit,
  onDismissHint: () -> Unit,
) {
  val listState = rememberLazyListState()
  // A new filter or query is a new list: start at its top (not on first composition, which may restore the scroll position).
  var filterSeen by remember { mutableStateOf(false) }
  LaunchedEffect(state.query, state.packages) {
    if (filterSeen) listState.scrollToItem(0) else filterSeen = true
  }
  val context = LocalContext.current
  val timeFormat = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
  // The search field and filters are pinned above the list, so scrolling never disposes them (focus, IME and query survive).
  // Top and side insets pad the column; the bottom inset is list content padding so rows scroll under the navigation bar.
  val direction = LocalLayoutDirection.current
  val sides = PaddingValues(top = padding.calculateTopPadding(), start = padding.calculateStartPadding(direction), end = padding.calculateEndPadding(direction))
  Column(Modifier.fillMaxSize().padding(sides).consumeWindowInsets(padding).imePadding()) {
    SearchField(state.query, onQueryChange)
    FilterRow(state, onSwipedOnlyChange, onAppToggled, onAppFilterCleared, appPicker)
    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(bottom = padding.calculateBottomPadding()),
    ) {
      if (hint != KeepAliveHint.None) {
        item(key = "keepalive", contentType = "keepalive") { KeepAliveCard(hint, onOpenHint, onDismissHint) }
      }
      if (items.loadState.refresh is LoadState.NotLoading && items.itemCount == 0) {
        item(key = "empty", contentType = "empty") {
          val searching = state.query.isNotBlank()
          EmptyState(
            text = stringResource(if (searching) R.string.search_empty else R.string.timeline_empty),
            icon = if (searching) Icons.Filled.Search else Icons.Filled.Notifications,
            modifier = Modifier.fillParentMaxHeight(0.6f),
          )
        }
      }
      items(items.itemCount, key = items.itemKey { it.key }, contentType = items.itemContentType { it::class }) { index ->
        when (val item = items[index]) {
          is TimelineItem.Header -> Text(
            DateUtils.formatDateTime(context, item.millis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_YEAR),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp).semantics { heading() },
          )
          is TimelineItem.Row -> EntryRow(item.entry, timeFormat.format(Date(item.entry.postTime)), state.query, onOpenEntry)
          null -> Unit // placeholders are disabled, so items inside the list are never null
        }
      }
    }
  }
}

@Composable
private fun EntryRow(entry: EntryEntity, time: String, query: String, onOpen: (Long, String) -> Unit, modifier: Modifier = Modifier) {
  val terms = remember(query) { searchTerms(query) }
  val marker = MaterialTheme.colorScheme.tertiaryContainer
  val onMarker = MaterialTheme.colorScheme.onTertiaryContainer
  // While searching, show the text that holds the word (the Entry may match through its long text).
  val body = listOfNotNull(entry.text, entry.bigText).let { texts -> texts.firstOrNull { highlightRanges(it, terms).isNotEmpty() } ?: texts.firstOrNull() }
  ListItem(
    modifier = modifier.padding(horizontal = 16.dp, vertical = 1.dp).clip(MaterialTheme.shapes.medium).clickable { onOpen(entry.id, query) },
    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    leadingContent = { AppIcon(entry.packageName, entry.appLabel) },
    overlineContent = {
      val deleted = if (entry.messageDeletedTime != null) " · " + stringResource(R.string.deleted_by_sender) else ""
      Text("${entry.appLabel} · $time$deleted", maxLines = 2, overflow = TextOverflow.Ellipsis)
    },
    headlineContent = { Text(highlighted(entry.title ?: entry.text.orEmpty(), terms, marker, onMarker), maxLines = 1, overflow = TextOverflow.Ellipsis) },
    supportingContent = body?.takeIf { entry.title != null }?.let { text ->
      { Text(highlighted(text, terms, marker, onMarker), maxLines = 2, overflow = TextOverflow.Ellipsis) }
    },
  )
}
