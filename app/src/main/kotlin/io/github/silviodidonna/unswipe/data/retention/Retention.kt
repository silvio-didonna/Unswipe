package io.github.silviodidonna.unswipe.data.retention

import io.github.silviodidonna.unswipe.data.NotificationRepository
import java.time.Clock
import javax.inject.Inject

enum class RetentionPeriod(val days: Int?) {
  Days7(7), Days30(30), Days90(90), Never(null);

  companion object {
    val Default = Days30
  }
}

/** Remembers when cleanup last ran. */
interface RetentionStore {
  var lastRunMillis: Long?
}

class RetentionCleaner @Inject constructor(
  private val repository: NotificationRepository,
  private val store: RetentionStore,
  private val clock: Clock,
) {
  /**
   * Deletes Entries older than [period], at most once per day. Returns the attachment
   * files to delete, empty when nothing ran. Call from the listener and on app start.
   */
  suspend fun runIfDue(period: RetentionPeriod): List<String> {
    val now = clock.millis()
    val last = store.lastRunMillis
    // A clock that moved backwards counts as due.
    if (last != null && now >= last && now - last < DAY_MILLIS) return emptyList()
    store.lastRunMillis = now
    val days = period.days ?: return emptyList()
    return repository.deleteOlderThan(now - days * DAY_MILLIS)
  }

  private companion object {
    const val DAY_MILLIS = 24L * 60 * 60 * 1000
  }
}
