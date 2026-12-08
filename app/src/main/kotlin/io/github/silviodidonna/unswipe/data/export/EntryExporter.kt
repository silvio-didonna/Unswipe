package io.github.silviodidonna.unswipe.data.export

import io.github.silviodidonna.unswipe.data.EntryWithDetails
import io.github.silviodidonna.unswipe.data.NotificationRepository
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class ExportFormat { Json, Csv }

/**
 * Writes an Export: unencrypted text only (DECISIONS #14, #22). Attachments are listed by
 * file name but their images are not included.
 */
class EntryExporter(private val repository: NotificationRepository, private val io: CoroutineDispatcher) {
  @Inject constructor(repository: NotificationRepository) : this(repository, Dispatchers.IO)

  /**
   * Streams all Entries (or only those of [packages], when not empty) to [out], oldest first, [BATCH_SIZE] at a time.
   * Flushes but does not close [out]. Returns the number of Entries written.
   */
  suspend fun export(format: ExportFormat, packages: Set<String>, out: OutputStream): Int = withContext(io) {
    val writer = out.bufferedWriter(Charsets.UTF_8)
    var count = 0
    var afterId = 0L
    when (format) {
      ExportFormat.Json -> writer.write("{\"version\":$FORMAT_VERSION,\"entries\":[")
      ExportFormat.Csv -> writer.write(CSV_HEADER.joinToString(",") + "\r\n")
    }
    while (true) {
      val batch = repository.entriesForExport(packages, afterId, BATCH_SIZE)
      if (batch.isEmpty()) break
      for (item in batch) {
        when (format) {
          ExportFormat.Json -> {
            if (count > 0) writer.write(",")
            writer.write(JSON.encodeToString(item.toExported()))
          }
          ExportFormat.Csv -> writer.write(csvRow(item))
        }
        count++
      }
      afterId = batch.last().entry.id
    }
    if (format == ExportFormat.Json) writer.write("]}")
    writer.flush()
    count
  }

  companion object {
    const val BATCH_SIZE = 200
    private const val FORMAT_VERSION = 1
    private val JSON = Json { encodeDefaults = true }

    val CSV_HEADER = listOf(
      "id", "packageName", "appLabel", "title", "text", "bigText", "postTime", "removalTime",
      "removalReason", "channelId", "category", "actionLabels", "messages", "attachments",
    )

    /** RFC 4180 quoting, plus a leading apostrophe on cells a spreadsheet would run as a formula. */
    internal fun csvCell(value: String?): String {
      if (value.isNullOrEmpty()) return ""
      val safe = if (value[0] in FORMULA_STARTS) "'$value" else value
      return if (safe.any { it == '"' || it == ',' || it == '\n' || it == '\r' }) "\"${safe.replace("\"", "\"\"")}\"" else safe
    }

    private const val FORMULA_STARTS = "=+-@\t\r"

    private fun csvRow(item: EntryWithDetails): String {
      val e = item.entry
      val cells = listOf(
        e.id.toString(), csvCell(e.packageName), csvCell(e.appLabel), csvCell(e.title), csvCell(e.text),
        csvCell(e.bigText), e.postTime.toString(), e.removalTime?.toString().orEmpty(),
        e.removalReason?.name.orEmpty(), csvCell(e.channelId), csvCell(e.category),
        csvCell(e.actionLabels.joinToString("\n")),
        csvCell(item.messages.joinToString("\n") { "${it.sender.orEmpty()}: ${it.text}" }),
        csvCell(item.attachments.joinToString("\n") { it.fileName }),
      )
      return cells.joinToString(",") + "\r\n"
    }
  }
}

@Serializable
private data class ExportedMessage(val sender: String?, val time: Long, val text: String)

@Serializable
private data class ExportedAttachment(val fileName: String, val messageIndex: Int?)

@Serializable
private data class ExportedEntry(
  val id: Long,
  val packageName: String,
  val appLabel: String,
  val title: String?,
  val text: String?,
  val bigText: String?,
  val postTime: Long,
  val channelId: String?,
  val category: String?,
  val actionLabels: List<String>,
  val removalTime: Long?,
  val removalReason: String?,
  val messages: List<ExportedMessage>,
  val attachments: List<ExportedAttachment>,
)

private fun EntryWithDetails.toExported() = ExportedEntry(
  id = entry.id, packageName = entry.packageName, appLabel = entry.appLabel, title = entry.title,
  text = entry.text, bigText = entry.bigText, postTime = entry.postTime, channelId = entry.channelId,
  category = entry.category, actionLabels = entry.actionLabels, removalTime = entry.removalTime,
  removalReason = entry.removalReason?.name,
  messages = messages.map { ExportedMessage(it.sender, it.time, it.text) },
  attachments = attachments.map { a -> ExportedAttachment(a.fileName, a.messageId?.let { id -> messages.indexOfFirst { it.id == id }.takeIf { it >= 0 } }) },
)
