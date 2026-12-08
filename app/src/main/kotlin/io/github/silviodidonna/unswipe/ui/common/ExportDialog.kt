package io.github.silviodidonna.unswipe.ui.common

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import java.io.OutputStream

/**
 * Warning dialog followed by the system file picker (Storage Access Framework, no storage permission).
 * Shown while [visible]; [onExport] gets the format and a way to open the chosen document.
 */
@Composable
fun ExportDialog(visible: Boolean, onDismiss: () -> Unit, onExport: (ExportFormat, () -> OutputStream?) -> Unit) {
  if (!visible) return
  val resolver = LocalContext.current.contentResolver
  var pending by rememberSaveable { mutableStateOf(ExportFormat.Json.name) }
  val result = { uri: Uri? ->
    if (uri != null) onExport(ExportFormat.valueOf(pending)) { resolver.openOutputStream(uri) }
  }
  val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json"), result)
  val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv"), result)
  fun start(format: ExportFormat) {
    pending = format.name
    onDismiss()
    if (format == ExportFormat.Json) json.launch("unswipe-export.json") else csv.launch("unswipe-export.csv")
  }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.export_title)) },
    text = { Text(stringResource(R.string.export_warning)) },
    confirmButton = {
      Row {
        TextButton(onClick = { start(ExportFormat.Csv) }) { Text(stringResource(R.string.export_csv)) }
        TextButton(onClick = { start(ExportFormat.Json) }) { Text(stringResource(R.string.export_json)) }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
  )
}
