package io.github.silviodidonna.unswipe.ui.common

import java.io.IOException
import java.io.OutputStream
import io.github.silviodidonna.unswipe.data.export.EntryExporter
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** One-off result shown in a snackbar. Kept in the UI state until [shown] so a rotation cannot lose it. */
sealed interface UiMessage {
  data class ExportDone(val count: Int) : UiMessage

  data object ExportFailed : UiMessage

  data object AppIgnored : UiMessage

  data object DataDeleted : UiMessage
}

/**
 * Runs an Export into the stream from [open] (the Storage Access Framework document). Never logs content.
 * On failure or cancellation the half-written document is removed through [discard] (best effort).
 */
suspend fun EntryExporter.exportTo(
  format: ExportFormat,
  packageName: String?,
  discard: () -> Unit = {},
  open: () -> OutputStream?,
): UiMessage = try {
  val out = withContext(Dispatchers.IO) { open() } ?: throw IOException("No output stream")
  out.use { UiMessage.ExportDone(export(format, packageName, it)) }
} catch (e: CancellationException) {
  // Cancelled mid-export (ViewModel cleared, app locked): the partial document must not stay.
  withContext(NonCancellable + Dispatchers.IO) { runCatching(discard) }
  throw e
} catch (_: Exception) {
  withContext(NonCancellable + Dispatchers.IO) { runCatching(discard) }
  UiMessage.ExportFailed
}
