package io.github.silviodidonna.unswipe.ui.common

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.lock.LocalAppLocked
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import java.io.OutputStream

/**
 * System file picker (Storage Access Framework, no storage permission) for an export; returns the function that
 * opens it for a format. Call it unconditionally, outside the [ExportDialog]: the launchers must stay registered
 * after the dialog closes, or the picked document never reaches [onExport] (which gets the format, a way to
 * remove the document if the export fails, and a way to open it).
 */
@Composable
fun rememberExportLauncher(onExport: (ExportFormat, () -> Unit, () -> OutputStream?) -> Unit): (ExportFormat) -> Unit {
  val resolver = LocalContext.current.contentResolver
  var pending by rememberSaveable { mutableStateOf(ExportFormat.Json.name) }
  val export by rememberUpdatedState(onExport)
  val result = { uri: Uri? ->
    if (uri != null) {
      export(ExportFormat.valueOf(pending), { DocumentsContract.deleteDocument(resolver, uri) }) { resolver.openOutputStream(uri) }
    }
  }
  val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json"), result)
  val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv"), result)
  return { format ->
    pending = format.name
    if (format == ExportFormat.Json) json.launch("unswipe-export.json") else csv.launch("unswipe-export.csv")
  }
}

/** Warning and format choice shown before the file picker. Shown while [visible]; [onChoose] gets the chosen format. */
@Composable
fun ExportDialog(visible: Boolean, onDismiss: () -> Unit, onChoose: (ExportFormat) -> Unit) {
  if (!visible || LocalAppLocked.current) return
  var format by rememberSaveable { mutableStateOf(ExportFormat.Json.name) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.export_title)) },
    text = {
      Column(Modifier.selectableGroup()) {
        Text(stringResource(R.string.export_warning), modifier = Modifier.padding(bottom = 8.dp))
        for ((option, label) in listOf(ExportFormat.Csv to R.string.export_csv, ExportFormat.Json to R.string.export_json)) {
          Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = format == option.name, role = Role.RadioButton, onClick = { format = option.name }),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(selected = format == option.name, onClick = null)
            Text(stringResource(label), modifier = Modifier.padding(start = 12.dp))
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = { onChoose(ExportFormat.valueOf(format)) }) { Text(stringResource(R.string.export_title)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
  )
}
