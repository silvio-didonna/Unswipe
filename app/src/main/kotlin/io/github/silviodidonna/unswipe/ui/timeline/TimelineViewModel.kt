package io.github.silviodidonna.unswipe.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.DataEraser
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.export.EntryExporter
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import io.github.silviodidonna.unswipe.ui.StartupGate
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.common.UiMessage
import io.github.silviodidonna.unswipe.ui.common.exportTo
import io.github.silviodidonna.unswipe.ui.common.groupByDay
import io.github.silviodidonna.unswipe.ui.nav.TimelineRoute
import java.io.OutputStream
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TimelineUiState(
  val query: String = "",
  val swipedOnly: Boolean = false,
  val packageName: String? = null,
  val apps: List<AppSummary> = emptyList(),
  val items: List<TimelineItem> = emptyList(),
  val hasMore: Boolean = false,
  val message: UiMessage? = null,
  /** False until the first page has arrived: the screen shows nothing instead of the empty state. */
  val loaded: Boolean = false,
) {
  val appLabel: String? get() = packageName?.let { pkg -> apps.firstOrNull { it.packageName == pkg }?.appLabel ?: pkg }
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel(assistedFactory = TimelineViewModel.Factory::class)
class TimelineViewModel @AssistedInject constructor(
  @Assisted route: TimelineRoute,
  private val repository: NotificationRepository,
  private val eraser: DataEraser,
  private val exporter: EntryExporter,
  private val startupGate: StartupGate,
) : ViewModel() {
  @AssistedFactory
  interface Factory {
    fun create(route: TimelineRoute): TimelineViewModel
  }

  private val query = MutableStateFlow("")
  private val swipedOnly = MutableStateFlow(false)
  private val packageName = MutableStateFlow(route.packageName)
  private val limit = MutableStateFlow(NotificationRepository.PAGE_SIZE)
  private val message = MutableStateFlow<UiMessage?>(null)
  private val scoped = route.packageName != null
  private val _back = Channel<Unit>(Channel.BUFFERED)

  /** One-shot: the screen should pop back. */
  val back: Flow<Unit> = _back.receiveAsFlow()

  private data class Params(val query: String, val swipedOnly: Boolean, val packageName: String?, val limit: Int)

  private val entries = combine(
    query.debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MILLIS }.distinctUntilChanged(),
    swipedOnly,
    packageName,
    limit,
  ) { q, swiped, pkg, max -> Params(q, swiped, pkg, max) }
    .flatMapLatest { repository.search(it.query, it.packageName, it.swipedOnly, it.limit) }

  /** Grouping runs here; tests swap in a test dispatcher. */
  internal var groupingDispatcher: CoroutineDispatcher = Dispatchers.Default

  val state: StateFlow<TimelineUiState> = combine(
    combine(query, swipedOnly, packageName) { q, s, p -> Triple(q, s, p) },
    entries,
    repository.observeAppSummaries(),
    combine(limit, message) { l, m -> l to m },
  ) { (q, swiped, pkg), list, apps, (max, msg) ->
    TimelineUiState(q, swiped, pkg, apps, emptyList(), list.size >= max, msg, loaded = true) to list
  }.map { (s, list) -> s.copy(items = withContext(groupingDispatcher) { groupByDay(list, ZoneId.systemDefault()) }) }
    .onEach { if (!scoped) startupGate.markReady() }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimelineUiState(packageName = route.packageName))

  fun onQueryChange(value: String) {
    if (value == query.value) return // the field re-reports its initial text on every entry
    query.value = value
    limit.value = NotificationRepository.PAGE_SIZE
  }

  fun onSwipedOnlyChange(value: Boolean) {
    swipedOnly.value = value
    limit.value = NotificationRepository.PAGE_SIZE
  }

  fun onAppFilter(pkg: String?) {
    packageName.value = pkg
    limit.value = NotificationRepository.PAGE_SIZE
  }

  /** Called when the list reaches its end. */
  fun loadMore() {
    if (state.value.hasMore) limit.value += NotificationRepository.PAGE_SIZE
  }

  fun deleteApp() {
    val pkg = packageName.value ?: return
    viewModelScope.launch {
      eraser.deleteApp(pkg)
      leaveApp()
    }
  }

  /** The app's history is gone: an app-scoped screen closes, the all-apps screen drops its filter. */
  private suspend fun leaveApp() {
    if (scoped) _back.send(Unit) else packageName.value = null
  }

  fun ignoreApp(deleteHistory: Boolean) {
    val pkg = packageName.value ?: return
    viewModelScope.launch {
      eraser.ignoreApp(pkg, deleteHistory)
      if (deleteHistory) leaveApp()
      message.value = UiMessage.AppIgnored
    }
  }

  fun export(format: ExportFormat, discard: () -> Unit = {}, open: () -> OutputStream?) {
    viewModelScope.launch { message.value = exporter.exportTo(format, packageName.value, discard, open) }
  }

  fun messageShown() {
    message.value = null
  }

  companion object {
    const val SEARCH_DEBOUNCE_MILLIS = 300L
  }
}
