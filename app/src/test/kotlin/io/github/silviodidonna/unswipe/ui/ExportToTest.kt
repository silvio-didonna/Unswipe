package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import io.github.silviodidonna.unswipe.ui.common.UiMessage
import io.github.silviodidonna.unswipe.ui.common.exportTo
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class ExportToTest {
  private val fx = UiFixture().apply { seeded = listOf(entry("a")) }

  @After fun tearDown() = fx.close()

  private class Failing(private val error: Exception) : OutputStream() {
    override fun write(b: Int) = throw error
  }

  @Test fun successKeepsTheDocument() = runTest {
    var discarded = 0
    val result = fx.exporter.exportTo(ExportFormat.Csv, emptySet(), { discarded++ }) { ByteArrayOutputStream() }
    assertEquals(UiMessage.ExportDone(1), result)
    assertEquals(0, discarded)
  }

  @Test fun anyWriteFailureReportsFailedAndDiscardsTheDocument() = runTest {
    for (error in listOf(IOException("full"), IllegalStateException("provider"), SecurityException("revoked"))) {
      var discarded = 0
      val result = fx.exporter.exportTo(ExportFormat.Json, emptySet(), { discarded++ }) { Failing(error) }
      assertEquals(UiMessage.ExportFailed, result)
      assertEquals(1, discarded)
    }
  }

  @Test fun cancellationDiscardsTheDocumentAndRethrows() = runTest {
    var discarded = 0
    try {
      fx.exporter.exportTo(ExportFormat.Csv, emptySet(), { discarded++ }) { Failing(CancellationException("cleared")) }
      fail("expected cancellation")
    } catch (_: CancellationException) {
      assertEquals(1, discarded)
    }
  }

  @Test fun missingStreamAndFailingDiscardStillReportFailed() = runTest {
    val result = fx.exporter.exportTo(ExportFormat.Csv, emptySet(), { throw IOException("gone") }) { null }
    assertEquals(UiMessage.ExportFailed, result)
  }
}
