package io.github.silviodidonna.unswipe.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(
  entities = [
    EntryEntity::class, MessageEntity::class, AttachmentEntity::class, IgnoredAppEntity::class,
    EntryFts::class, MessageFts::class,
  ],
  version = 1,
  exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class UnswipeDatabase : RoomDatabase() {
  abstract fun entryDao(): EntryDao

  abstract fun ignoredAppDao(): IgnoredAppDao
}

class Converters {
  @TypeConverter fun fromLabels(labels: List<String>): String = labels.joinToString("") { it + SEPARATOR }

  @TypeConverter
  fun toLabels(value: String): List<String> = value.split(SEPARATOR).dropLast(1)

  private companion object {
    // Terminates every label (so [""] differs from []). ASCII unit separator: cannot appear in a button label in practice.
    const val SEPARATOR = "\u001F"
  }
}
