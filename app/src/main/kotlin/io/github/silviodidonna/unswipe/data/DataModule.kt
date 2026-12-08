package io.github.silviodidonna.unswipe.data

import android.content.Context
import androidx.room.Room
import io.github.silviodidonna.unswipe.data.db.EntryDao
import io.github.silviodidonna.unswipe.data.db.IgnoredAppDao
import io.github.silviodidonna.unswipe.data.db.UnswipeDatabase
import io.github.silviodidonna.unswipe.data.retention.PrefsRetentionStore
import io.github.silviodidonna.unswipe.data.retention.RetentionStore
import io.github.silviodidonna.unswipe.data.security.DatabasePassphrase
import io.github.silviodidonna.unswipe.data.security.KeystoreKeyWrapper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.time.Clock
import javax.inject.Singleton
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
  @Provides
  @Singleton
  fun database(@ApplicationContext context: Context): UnswipeDatabase {
    System.loadLibrary("sqlcipher")
    // noBackupFilesDir: the wrapped passphrase is also excluded from backups.
    val passphrase = DatabasePassphrase(KeystoreKeyWrapper(), File(context.noBackupFilesDir, "db.key")).get()
    return Room.databaseBuilder(context, UnswipeDatabase::class.java, "unswipe.db")
      .openHelperFactory(SupportOpenHelperFactory(passphrase))
      .build()
  }

  @Provides fun entryDao(db: UnswipeDatabase): EntryDao = db.entryDao()

  @Provides fun ignoredAppDao(db: UnswipeDatabase): IgnoredAppDao = db.ignoredAppDao()

  @Provides fun clock(): Clock = Clock.systemUTC()

  @Provides
  @Singleton
  fun retentionStore(@ApplicationContext context: Context): RetentionStore = PrefsRetentionStore(context)
}
