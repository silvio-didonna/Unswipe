package io.github.silviodidonna.unswipe.ui.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.ui.common.AppIcon

/**
 * The app filter as chips: one removable input chip per selected app (Material 3: input chips show user selections),
 * then a filter chip that opens the picker. Chips go in a scrolling Row of the caller.
 */
@Composable
fun AppFilterChips(state: TimelineUiState, onToggle: (String) -> Unit, onOpenPicker: () -> Unit) {
  state.packages.forEach { pkg ->
    val label = state.labelOf(pkg)
    InputChip(
      selected = true,
      onClick = { onToggle(pkg) },
      label = { Text(label) },
      trailingIcon = {
        // Announced as part of the chip ("Chat, Remove Chat from the filter, selected"); the whole chip is the 48 dp target.
        Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.filter_remove_app, label), modifier = Modifier.size(InputChipDefaults.IconSize))
      },
    )
  }
  FilterChip(
    selected = state.packages.isNotEmpty(),
    onClick = onOpenPicker,
    label = { Text(stringResource(R.string.filter_app)) },
  )
}

/**
 * Multi-select list of [apps] in a modal bottom sheet (Material 3: many options do not fit in a menu).
 * Each row is one checkbox target of at least 56 dp; [onClear] goes back to all apps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppFilterSheet(
  apps: List<AppSummary>,
  selected: Set<String>,
  onToggle: (String) -> Unit,
  onClear: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text(stringResource(R.string.filter_apps_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
      TextButton(onClick = onClear, enabled = selected.isNotEmpty()) { Text(stringResource(R.string.filter_apps_clear)) }
    }
    LazyColumn {
      items(apps, key = { it.packageName }) { app ->
        val checked = app.packageName in selected
        ListItem(
          modifier = Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle(app.packageName) }),
          colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          leadingContent = { AppIcon(app.packageName, app.appLabel) },
          headlineContent = { Text(app.appLabel) },
          supportingContent = { Text(pluralStringResource(R.plurals.entry_count, app.count, app.count)) },
          trailingContent = { Checkbox(checked = checked, onCheckedChange = null) },
        )
      }
    }
  }
}
