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

/** Inserts a header before the first Entry of each local day; [entries] must already be sorted. */
fun groupByDay(entries: List<EntryEntity>, zone: ZoneId): List<TimelineItem> {
  val out = ArrayList<TimelineItem>(entries.size + 8)
  var current: LocalDate? = null
  for (entry in entries) {
    val day = Instant.ofEpochMilli(entry.postTime).atZone(zone).toLocalDate()
    if (day != current) {
      out += TimelineItem.Header(day, entry.postTime)
      current = day
    }
    out += TimelineItem.Row(entry)
  }
  return out
}

/** Power-of-two decode factor so that the longer side ends up at most [maxSide] pixels. */
fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
  var sample = 1
  while (maxOf(width, height) / (sample * 2) >= maxSide) sample *= 2
  return sample
}
