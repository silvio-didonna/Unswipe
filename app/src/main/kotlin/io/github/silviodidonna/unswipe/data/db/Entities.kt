package io.github.silviodidonna.unswipe.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

/** Why a notification left the screen (CONTEXT.md: Removal reason). */
enum class RemovalReason { Swiped, Cancelled, Cleared }

/** One stored version of a notification's content. */
@Entity(
  tableName = "entry",
  indices = [Index("packageName"), Index("notificationKey"), Index("postTime")],
)
data class EntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val packageName: String,
  val appLabel: String,
  val title: String?,
  val text: String?,
  val bigText: String?,
  val postTime: Long,
  val channelId: String?,
  val category: String?,
  val notificationKey: String,
  val actionLabels: List<String> = emptyList(),
  val removalTime: Long? = null,
  val removalReason: RemovalReason? = null,
  /** When the sender took one of this Entry's Messages out of the conversation (deleted or edited it); null if none. */
  val messageDeletedTime: Long? = null,
) {
  /** Content that decides whether an update is a new Entry; ignores id and removal. */
  fun sameContentAs(other: EntryEntity) =
    title == other.title && text == other.text && bigText == other.bigText &&
      actionLabels == other.actionLabels
}

/** One line of a conversation inside an Entry. */
@Entity(
  tableName = "message",
  foreignKeys = [ForeignKey(EntryEntity::class, ["id"], ["entryId"], onDelete = ForeignKey.CASCADE)],
  indices = [Index("entryId")],
)
data class MessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val entryId: Long,
  val sender: String?,
  val time: Long,
  val text: String,
  /** Set when a later update of the notification no longer lists this Message: the sender deleted or edited it. */
  val deletedTime: Long? = null,
) {
  /** Content that decides whether an update is a new Entry; ignores ids. */
  fun sameContentAs(other: MessageEntity) = sender == other.sender && time == other.time && text == other.text
}

/** Reference to an encrypted image file (ADR 0004); the file itself lives outside the database. */
@Entity(
  tableName = "attachment",
  foreignKeys = [ForeignKey(EntryEntity::class, ["id"], ["entryId"], onDelete = ForeignKey.CASCADE)],
  indices = [Index("entryId")],
)
data class AttachmentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val entryId: Long,
  /** Set when the image belongs to one Message rather than to the whole Entry. */
  val messageId: Long? = null,
  val fileName: String,
)

@Entity(tableName = "ignored_app")
data class IgnoredAppEntity(@PrimaryKey val packageName: String)

@Fts4(contentEntity = EntryEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "entry_fts")
data class EntryFts(val title: String?, val text: String?, val bigText: String?)

@Fts4(contentEntity = MessageEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "message_fts")
data class MessageFts(val text: String)
