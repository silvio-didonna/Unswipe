package io.github.silviodidonna.unswipe.ui.apps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.silviodidonna.unswipe.ui.common.AppIcon
import io.github.silviodidonna.unswipe.ui.common.LargeBar
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.ui.common.ConfirmDialog
import io.github.silviodidonna.unswipe.ui.common.EmptyState
import io.github.silviodidonna.unswipe.ui.common.MessageEffect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(onOpenApp: (String) -> Unit, onBack: () -> Unit) {
  val viewModel = hiltViewModel<AppsViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  MessageEffect(state.message, snackbar, viewModel::messageShown)
  var toDelete by rememberSaveable { mutableStateOf<String?>(null) }
  val apps = state.apps.orEmpty()
  toDelete?.let { pkg ->
    ConfirmDialog(
      title = stringResource(R.string.delete_app_title, apps.firstOrNull { it.packageName == pkg }?.appLabel ?: pkg),
      text = stringResource(R.string.delete_app_text),
      confirmLabel = stringResource(R.string.delete),
      onConfirm = {
        toDelete = null
        viewModel.deleteApp(pkg)
      },
      onDismiss = { toDelete = null },
    )
  }
  AppsContent(apps = state.apps, snackbar = snackbar, onOpenApp = onOpenApp, onBack = onBack, onDelete = { toDelete = it })
}

/** [apps] is null until loaded. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsContent(
  apps: List<AppSummary>?,
  snackbar: SnackbarHostState,
  onOpenApp: (String) -> Unit,
  onBack: () -> Unit,
  onDelete: (String) -> Unit,
) {
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = { LargeBar(stringResource(R.string.by_app), scrollBehavior, onBack = onBack) },
  ) { padding ->
    when {
      apps == null -> Unit
      apps.isEmpty() -> EmptyState(stringResource(R.string.timeline_empty), Icons.Filled.Notifications, Modifier.padding(padding))
      else -> LazyColumn(Modifier.consumeWindowInsets(padding), contentPadding = padding) {
        items(apps, key = { it.packageName }) { app -> AppRow(app, onOpenApp, onDelete = { onDelete(app.packageName) }) }
      }
    }
  }
}

@Composable
private fun AppRow(app: AppSummary, onOpen: (String) -> Unit, onDelete: () -> Unit) {
  ListItem(
    modifier = Modifier.clickable { onOpen(app.packageName) },
    leadingContent = { AppIcon(app.packageName, app.appLabel) },
    headlineContent = { Text(app.appLabel) },
    supportingContent = { Text(pluralStringResource(R.plurals.entry_count, app.count, app.count)) },
    trailingContent = {
      IconButton(onClick = onDelete) {
        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_app_cd, app.appLabel))
      }
    },
  )
}
