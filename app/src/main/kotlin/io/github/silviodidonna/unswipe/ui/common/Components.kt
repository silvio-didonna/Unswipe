package io.github.silviodidonna.unswipe.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.lock.LocalAppLocked

@Composable
fun BackButton(onBack: () -> Unit) {
  IconButton(onClick = onBack) {
    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
  }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
  Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text(text) }
}

@Composable
fun ConfirmDialog(
  title: String,
  text: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  extra: (@Composable () -> Unit)? = null,
) {
  if (LocalAppLocked.current) return
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text)
        extra?.invoke()
      }
    },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
  )
}

@Composable
fun CheckboxRow(checked: Boolean, label: String, onChange: (Boolean) -> Unit) {
  Row(
    Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange).padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(checked = checked, onCheckedChange = null)
    Text(label, modifier = Modifier.padding(start = 12.dp))
  }
}

/** Confirm dialog to ignore an app, with the "also delete its history" choice (DECISIONS #23). */
@Composable
fun IgnoreAppDialog(appLabel: String, onConfirm: (deleteHistory: Boolean) -> Unit, onDismiss: () -> Unit) {
  var deleteHistory by rememberSaveable { mutableStateOf(false) }
  ConfirmDialog(
    title = stringResource(R.string.ignore_title, appLabel),
    text = stringResource(R.string.ignore_text),
    confirmLabel = stringResource(R.string.ignore_confirm),
    onConfirm = { onConfirm(deleteHistory) },
    onDismiss = onDismiss,
  ) { CheckboxRow(deleteHistory, stringResource(R.string.ignore_delete_history)) { deleteHistory = it } }
}

/** Shows [message] in [host] once and reports it through [onShown]. */
@Composable
fun MessageEffect(message: UiMessage?, host: SnackbarHostState, onShown: () -> Unit) {
  if (message == null) return
  val text = when (message) {
    is UiMessage.ExportDone -> pluralStringResource(R.plurals.export_done, message.count, message.count)
    UiMessage.ExportFailed -> stringResource(R.string.export_failed)
    UiMessage.AppIgnored -> stringResource(R.string.app_ignored)
    UiMessage.DataDeleted -> stringResource(R.string.data_deleted)
  }
  LaunchedEffect(message) {
    host.showSnackbar(text)
    onShown()
  }
}
