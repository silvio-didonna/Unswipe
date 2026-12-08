package io.github.silviodidonna.unswipe.data.export

import io.github.silviodidonna.unswipe.data.FakeEntryDao
import io.github.silviodidonna.unswipe.data.FakeIgnoredAppDao
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import io.github.silviodidonna.unswipe.data.entry
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryExporterTest {
  private val dao = FakeEntryDao()
  private val repo = NotificationRepository(dao, FakeIgnoredAppDao())
  private val exporter = EntryExporter(repo, Dispatchers.Unconfined)

  private suspend fun export(format: ExportFormat, pkgs: Set<String> = emptySet()) =
    ByteArrayOutputStream().also { assertTrue(exporter.export(format, pkgs, it) >= 0) }.toString(Charsets.UTF_8)

  @Test fun csvCellQuotesAndGuardsFormulas() {
    assertEquals("plain", EntryExporter.csvCell("plain"))
    assertEquals("", EntryExporter.csvCell(null))
    assertEquals("\"a,b\"", EntryExporter.csvCell("a,b"))
    assertEquals("\"say \"\"hi\"\"\"", EntryExporter.csvCell("say \"hi\""))
    assertEquals("\"l1\nl2\"", EntryExporter.csvCell("l1\nl2"))
    for (c in "=+-@") assertEquals("'${c}1", EntryExporter.csvCell("${c}1"))
    assertEquals("\"'=A,B\"", EntryExporter.csvCell("=A,B"))
  }

  @Test fun csvHasHeaderAndOneRowPerEntry() = runTest {
    repo.insert(entry(key = "a", text = "=cmd", time = 5))
    repo.insert(entry(key = "b", text = "multi\nline", time = 6))
    repo.recordRemoval("b", 7, RemovalReason.Swiped)
    val csv = export(ExportFormat.Csv)
    val lines = csv.split("\r\n")
    assertEquals(EntryExporter.CSV_HEADER.joinToString(","), lines[0])
    assertTrue(lines[1].startsWith("1,com.example.chat,Chat,Title,'=cmd,,5,,,"))
    assertTrue(csv.contains("\"multi\nline\""))
    assertTrue(csv.contains(",7,Swiped,"))
  }

  @Test fun jsonShapeWithMessagesAndAttachments() = runTest {
    val id = repo.insert(entry(key = "a", text = "he said \"hi\""), listOf(MessageEntity(entryId = 0, sender = "Ann", time = 4, text = "yo")))!!
    repo.addAttachment(id, "f.bin")
    val root = Json.parseToJsonElement(export(ExportFormat.Json)).jsonObject
    assertEquals("1", root["version"]!!.jsonPrimitive.content)
    val e = root["entries"]!!.jsonArray.single().jsonObject
    assertEquals("he said \"hi\"", e["text"]!!.jsonPrimitive.content)
    assertEquals(JsonNull, e["removalReason"])
    assertEquals(JsonNull, e["bigText"])
    assertEquals("Ann", e["messages"]!!.jsonArray.single().jsonObject["sender"]!!.jsonPrimitive.content)
    assertEquals("f.bin", e["attachments"]!!.jsonArray.single().jsonObject["fileName"]!!.jsonPrimitive.content)
  }

  @Test fun emptyHistoryIsValidJson() = runTest {
    assertEquals(JsonArray(emptyList()), Json.parseToJsonElement(export(ExportFormat.Json)).jsonObject["entries"])
  }

  @Test fun oneAppOnlyAndMoreThanOneBatch() = runTest {
    repeat(EntryExporter.BATCH_SIZE + 5) { repo.insert(entry(key = "k$it", pkg = "p1", text = "t$it")) }
    repo.insert(entry(key = "x", pkg = "p2"))
    val out = ByteArrayOutputStream()
    assertEquals(EntryExporter.BATCH_SIZE + 5, exporter.export(ExportFormat.Json, setOf("p1"), out))
    val entries = Json.parseToJsonElement(out.toString(Charsets.UTF_8)).jsonObject["entries"]!!.jsonArray
    assertEquals(EntryExporter.BATCH_SIZE + 5, entries.size)
    assertEquals(entries.size, entries.map { it.jsonObject["id"] }.toSet().size)
  }

  @Test fun exportRespectsASelectionOfSeveralApps() = runTest {
    repo.insert(entry(key = "a", pkg = "p1", label = "One"))
    repo.insert(entry(key = "b", pkg = "p2", label = "Two"))
    repo.insert(entry(key = "c", pkg = "p3", label = "Three"))
    val entries = Json.parseToJsonElement(export(ExportFormat.Json, setOf("p1", "p3"))).jsonObject["entries"]!!.jsonArray
    assertEquals(listOf("p1", "p3"), entries.map { it.jsonObject["packageName"]!!.jsonPrimitive.content })
  }
}
