package io.github.silviodidonna.unswipe.ui.ignored

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.silviodidonna.unswipe.ui.common.AppIcon
import io.github.silviodidonna.unswipe.ui.common.LargeBar
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.data.IgnoredAppInfo
import io.github.silviodidonna.unswipe.ui.common.EmptyState

@Composable
fun IgnoredScreen(onBack: () -> Unit) {
  val viewModel = hiltViewModel<IgnoredViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  IgnoredContent(state.apps, onUnignore = viewModel::unignore, onBack = onBack)
}

/** [apps] is null until loaded. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IgnoredContent(apps: List<IgnoredAppInfo>?, onUnignore: (String) -> Unit, onBack: () -> Unit) {
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = { LargeBar(stringResource(R.string.ignored_apps), scrollBehavior, onBack = onBack) },
  ) { padding ->
    when {
      apps == null -> Unit
      apps.isEmpty() -> EmptyState(stringResource(R.string.ignored_empty), Icons.Filled.Notifications, Modifier.padding(padding))
      else -> LazyColumn(Modifier.consumeWindowInsets(padding), contentPadding = padding) {
        items(apps, key = { it.packageName }) { app ->
          ListItem(
            leadingContent = { AppIcon(app.packageName, app.appLabel ?: app.packageName) },
            headlineContent = { Text(app.appLabel ?: app.packageName, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            supportingContent = { Text(pluralStringResource(R.plurals.entry_count, app.count, app.count)) },
            trailingContent = {
              TextButton(onClick = { onUnignore(app.packageName) }) { Text(stringResource(R.string.unignore)) }
            },
          )
        }
      }
    }
  }
}
