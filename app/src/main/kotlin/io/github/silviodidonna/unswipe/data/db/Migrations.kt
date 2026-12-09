package io.github.silviodidonna.unswipe.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Messaging apps resend the whole conversation with every update, so version 1 stored the same Message in many Entries.
 * Keeps each Message in the first Entry that has it and deletes the later copies (same notification, sender, time and text) of an earlier Entry.
 * The FTS triggers Room created keep the search index in step.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL(
      """
      DELETE FROM message WHERE id IN (
        SELECT m.id FROM message m JOIN entry e ON e.id = m.entryId
        WHERE EXISTS (
          SELECT 1 FROM entry e2 JOIN message m2 ON m2.entryId = e2.id
          WHERE e2.notificationKey = e.notificationKey AND e2.id < e.id
            AND m2.sender IS m.sender AND m2.time = m.time AND m2.text = m.text
        )
      )
      """,
    )
  }
}

/** Adds the markers for Messages the sender took out of a conversation. */
val MIGRATION_2_3 = object : Migration(2, 3) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL("ALTER TABLE message ADD COLUMN deletedTime INTEGER")
    db.execSQL("ALTER TABLE entry ADD COLUMN messageDeletedTime INTEGER")
  }
}
