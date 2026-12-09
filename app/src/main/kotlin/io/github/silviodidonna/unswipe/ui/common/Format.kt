package io.github.silviodidonna.unswipe.ui.common

import io.github.silviodidonna.unswipe.data.db.EntryEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A row of the timeline: a day header or an Entry. [key] is stable for LazyColumn. */
sealed interface TimelineItem {
  val key: String

  data class Header(val day: LocalDate, val millis: Long) : TimelineItem {
    override val key get() = "day-$day"
  }

  data class Row(val entry: EntryEntity) : TimelineItem {
    override val key get() = "entry-${entry.id}"
  }
}

/** The day header to put between two neighbouring [Row]s of a sorted timeline, or null when they share a local day. */
fun daySeparator(before: TimelineItem.Row?, after: TimelineItem.Row?, zone: ZoneId): TimelineItem.Header? {
  if (after == null) return null
  val day = Instant.ofEpochMilli(after.entry.postTime).atZone(zone).toLocalDate()
  val previous = before?.let { Instant.ofEpochMilli(it.entry.postTime).atZone(zone).toLocalDate() }
  return if (day != previous) TimelineItem.Header(day, after.entry.postTime) else null
}

/** Power-of-two decode factor so that the longer side ends up at most [maxSide] pixels. */
fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
  var sample = 1
  while (maxOf(width, height) / (sample * 2) >= maxSide) sample *= 2
  return sample
}

/** Compact span such as "23 s", "2 min 5 s" or "1 h 3 min"; negative spans count as zero. Same text in every language. */
fun formatDuration(millis: Long): String {
  val total = maxOf(millis, 0) / 1000
  val h = total / 3600
  val m = total % 3600 / 60
  val sec = total % 60
  return when {
    h > 0 -> "$h h $m min"
    m > 0 -> "$m min $sec s"
    else -> "$sec s"
  }
}
