package io.github.silviodidonna.unswipe.ui.ignored

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.common.BackButton
import io.github.silviodidonna.unswipe.ui.common.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IgnoredScreen(onBack: () -> Unit) {
  val viewModel = hiltViewModel<IgnoredViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  val apps = state.apps
  Scaffold(
    topBar = { TopAppBar(title = { Text(stringResource(R.string.ignored_apps)) }, navigationIcon = { BackButton(onBack) }) },
  ) { padding ->
    when {
      apps == null -> Unit
      apps.isEmpty() -> EmptyState(stringResource(R.string.ignored_empty), Modifier.padding(padding))
      else -> LazyColumn(Modifier.padding(padding)) {
        items(apps, key = { it.packageName }) { app ->
          ListItem(
            headlineContent = { Text(app.appLabel ?: app.packageName) },
            supportingContent = { Text(pluralStringResource(R.plurals.entry_count, app.count, app.count)) },
            trailingContent = {
              TextButton(onClick = { viewModel.unignore(app.packageName) }) { Text(stringResource(R.string.unignore)) }
            },
          )
        }
      }
    }
  }
}
