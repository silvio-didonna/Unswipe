package io.github.silviodidonna.unswipe.ui.screens

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import kotlinx.coroutines.flow.flowOf
import androidx.test.core.app.ApplicationProvider

/** Resource text for assertions, so tests follow wording changes in strings.xml. */
fun str(@StringRes id: Int, vararg args: Any): String =
  ApplicationProvider.getApplicationContext<Context>().getString(id, *args)

/** Fixed colors: UnswipeTheme uses wallpaper-based dynamic colors, which are not reproducible in a screenshot. */
@Composable
fun TestTheme(dark: Boolean = false, content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme(), content = content)
}

/** Static timeline pages for [io.github.silviodidonna.unswipe.ui.timeline.TimelineContent]; [loading] keeps the first refresh pending. */
@Composable
fun pagingItems(items: List<TimelineItem> = emptyList(), loading: Boolean = false): LazyPagingItems<TimelineItem> {
  val idle = LoadState.NotLoading(endOfPaginationReached = false)
  val states = LoadStates(refresh = if (loading) LoadState.Loading else idle, prepend = idle, append = idle)
  val flow = remember(items, loading) { flowOf(if (items.isEmpty()) PagingData.empty(states) else PagingData.from(items, states)) }
  return flow.collectAsLazyPagingItems()
}
