package io.github.silviodidonna.unswipe.data

import android.content.Context
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.silviodidonna.unswipe.data.db.EntryDao
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.db.FtsQuery
import io.github.silviodidonna.unswipe.data.db.UnswipeDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Real Room queries (platform SQLite under Robolectric, not SQLCipher: the SQL and paging are the same). */
@RunWith(AndroidJUnit4::class)
class EntryPagingRoomTest {
  private lateinit var db: UnswipeDatabase
  private lateinit var dao: EntryDao
  private val config = PagingConfig(pageSize = 50, enablePlaceholders = false)

  @Before fun open() {
    db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), UnswipeDatabase::class.java)
      .allowMainThreadQueries().build()
    dao = db.entryDao()
  }

  @After fun close() = db.close()

  private suspend fun seed(count: Int) {
    for (i in 1..count) dao.insertWithMessages(entry("k$i", text = if (i % 1_000 == 0) "needle $i" else "hello", pkg = if (i % 2 == 0) "even" else "odd", time = i.toLong()), emptyList())
  }

  private fun pager(source: PagingSource<Int, EntryEntity>) = TestPager(config, source)

  @Test fun severalThousandRowsLoadOnePageAtATimeNewestFirst() = runBlocking {
    seed(5_000)
    val pager = pager(dao.pagedEntries(true, emptyList(), false))
    val first = pager.refresh() as PagingSource.LoadResult.Page
    assertEquals(config.initialLoadSize, first.data.size) // 150 of 5000, not everything
    assertEquals("k5000", first.data.first().notificationKey)
    val second = pager.append() as PagingSource.LoadResult.Page
    assertEquals(50, second.data.size)
    assertEquals("k${5_000 - 150}", second.data.first().notificationKey) // continues without gap or overlap
    assertEquals(200, pager.getPages().sumOf { it.data.size })
  }

  @Test fun appFilterAndEndOfData() = runBlocking {
    seed(120)
    val pager = pager(dao.pagedEntries(false, listOf("even"), false))
    val page = pager.refresh() as PagingSource.LoadResult.Page
    assertEquals(60, page.data.size)
    assertTrue(page.data.all { it.packageName == "even" })
    assertEquals(null, page.nextKey)
  }

  @Test fun severalAppsInOneQueryAndEmptyListWithAllAppsOn() = runBlocking {
    seed(30)
    dao.insertWithMessages(entry("x", pkg = "third", time = 99), emptyList())
    val two = pager(dao.pagedEntries(false, listOf("even", "third"), false)).refresh() as PagingSource.LoadResult.Page
    assertEquals(16, two.data.size)
    assertTrue(two.data.all { it.packageName != "odd" })
    assertEquals("x", two.data.first().notificationKey)
    assertEquals(31, (pager(dao.pagedEntries(true, emptyList(), false)).refresh() as PagingSource.LoadResult.Page).data.size)
    assertTrue((pager(dao.pagedEntries(false, emptyList(), false)).refresh() as PagingSource.LoadResult.Page).data.isEmpty())
  }

  @Test fun searchAndExportRespectTheAppSelection() = runBlocking {
    seed(5_000)
    val hits = pager(dao.search(FtsQuery.build("needle")!!, false, listOf("odd"), false)).refresh() as PagingSource.LoadResult.Page
    assertTrue(hits.data.isEmpty()) // every needle row has an even index
    val exported = dao.entriesAfter(false, listOf("even"), 0, 10)
    assertEquals(listOf("k2", "k4", "k6", "k8", "k10", "k12", "k14", "k16", "k18", "k20"), exported.map { it.notificationKey })
  }

  @Test fun searchIsPagedAndKeepsTheOrder() = runBlocking {
    seed(5_000)
    val page = pager(dao.search(FtsQuery.build("needle")!!, true, emptyList(), false)).refresh() as PagingSource.LoadResult.Page
    assertEquals(listOf("k5000", "k4000", "k3000", "k2000", "k1000"), page.data.map { it.notificationKey })
    assertFalse(page.data.isEmpty())
  }
}
