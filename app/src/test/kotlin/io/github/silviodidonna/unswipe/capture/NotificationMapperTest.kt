package io.github.silviodidonna.unswipe.capture

import android.service.notification.NotificationListenerService as L
import io.github.silviodidonna.unswipe.data.capture.NotificationMapper
import io.github.silviodidonna.unswipe.data.capture.RawMessage
import io.github.silviodidonna.unswipe.data.capture.removalReasonOf
import io.github.silviodidonna.unswipe.data.capture.scaledSize
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationMapperTest {
  private val mapper = NotificationMapper("io.github.silviodidonna.unswipe")

  @Test fun buildsEntryWithActionLabelsAndMessages() {
    val r = raw().copy(messages = listOf(RawMessage("Ann", 5, "hi")))
    val m = mapper.map(r, captureOngoing = false)!!
    assertEquals("Title", m.entry.title)
    assertEquals(listOf("Reply"), m.entry.actionLabels)
    assertEquals(listOf("Ann" to "hi"), m.messages.map { it.sender to it.text })
  }

  @Test fun ignoresOwnPackage() = assertNull(mapper.map(raw(pkg = "io.github.silviodidonna.unswipe"), false))

  @Test fun ignoresGroupSummary() = assertNull(mapper.map(raw(groupSummary = true), true))

  @Test fun ignoresProgressEvenWhenOngoingIsCaptured() = assertNull(mapper.map(raw(progressShown = true), true))

  @Test fun ignoresOngoingByDefault() = assertNull(mapper.map(raw(ongoing = true), false))

  @Test fun ignoresForegroundServiceByDefault() = assertNull(mapper.map(raw(foregroundService = true), false))

  @Test fun storesOngoingWhenSettingIsOn() {
    assertNotNull(mapper.map(raw(ongoing = true), true))
    assertNotNull(mapper.map(raw(foregroundService = true), true))
  }

  @Test fun storesSystemApps() = assertNotNull(mapper.map(raw(pkg = "com.android.systemui"), false))

  @Test fun removalReasons() {
    assertEquals(RemovalReason.Swiped, removalReasonOf(L.REASON_CANCEL))
    assertEquals(RemovalReason.Cleared, removalReasonOf(L.REASON_CANCEL_ALL))
    for (r in listOf(L.REASON_APP_CANCEL, L.REASON_APP_CANCEL_ALL, L.REASON_CLICK, L.REASON_TIMEOUT, 999)) {
      assertEquals(RemovalReason.Cancelled, removalReasonOf(r))
    }
  }

  @Test fun scaledSizeKeepsSmallImages() = assertEquals(800 to 600, scaledSize(800, 600))

  @Test fun scaledSizeShrinksLandscapeAndPortrait() {
    assertEquals(1080 to 540, scaledSize(2160, 1080))
    assertEquals(540 to 1080, scaledSize(1080, 2160))
  }

  @Test fun scaledSizeNeverReachesZero() = assertEquals(1080 to 1, scaledSize(100_000, 10))
}
