package io.github.silviodidonna.unswipe.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.DataEraser
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.export.EntryExporter
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import io.github.silviodidonna.unswipe.ui.StartupGate
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.common.UiMessage
import io.github.silviodidonna.unswipe.ui.common.exportTo
import io.github.silviodidonna.unswipe.ui.common.daySeparator
import io.github.silviodidonna.unswipe.ui.nav.TimelineRoute
import java.io.OutputStream
import java.time.ZoneId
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class TimelineUiState(
  val query: String = "",
  val swipedOnly: Boolean = false,
  /** Selected Source apps; empty means all apps. */
  val packages: Set<String> = emptySet(),
  val apps: List<AppSummary> = emptyList(),
  val message: UiMessage? = null,
) {
  /** The one selected app, or null when none or several are selected. */
  val singlePackage: String? get() = packages.singleOrNull()

  /** The label of the single selected app (its package name when it has no stored Entries). */
  val appLabel: String? get() = singlePackage?.let { labelOf(it) }

  fun labelOf(pkg: String): String = apps.firstOrNull { it.packageName == pkg }?.appLabel ?: pkg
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
  private val packages = MutableStateFlow(setOfNotNull(route.packageName))
  private val message = MutableStateFlow<UiMessage?>(null)
  private val scoped = route.packageName != null
  private val _back = Channel<Unit>(Channel.BUFFERED)

  /** One-shot: the screen should pop back. */
  val back: Flow<Unit> = _back.receiveAsFlow()

  /** Pages of the timeline with a day header before the first Entry of each local day; survives configuration changes. */
  val items: Flow<PagingData<TimelineItem>> = combine(
    query.debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MILLIS }.distinctUntilChanged(),
    swipedOnly,
    packages,
  ) { q, swiped, pkgs -> Triple(q, swiped, pkgs) }
    .flatMapLatest { (q, swiped, pkgs) -> repository.entries(q, pkgs, swiped) }
    .map { page ->
      page.map<EntryEntity, TimelineItem.Row> { TimelineItem.Row(it) }
        .insertSeparators<TimelineItem.Row, TimelineItem> { before, after -> daySeparator(before, after, ZoneId.systemDefault()) }
    }
    .cachedIn(viewModelScope)

  val state: StateFlow<TimelineUiState> = combine(query, swipedOnly, packages, repository.observeAppSummaries(), message) { q, swiped, pkgs, apps, msg ->
    TimelineUiState(q, swiped, pkgs, apps, msg)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimelineUiState(packages = packages.value))

  /** The screen has its first page (or knows there is none): lets the splash screen go. App screens do not hold it. */
  fun onFirstPageLoaded() {
    if (!scoped) startupGate.markReady()
  }

  fun onQueryChange(value: String) {
    if (value == query.value) return // the field re-reports its initial text on every entry
    query.value = value
  }

  fun onSwipedOnlyChange(value: Boolean) {
    swipedOnly.value = value
  }

  /** Adds [pkg] to the selected apps, or removes it when it is selected. */
  fun onAppToggled(pkg: String) {
    packages.update { if (pkg in it) it - pkg else it + pkg }
  }

  /** Back to all apps. */
  fun onAppFilterCleared() {
    packages.value = emptySet()
  }

  fun deleteApp() {
    val pkg = packages.value.singleOrNull() ?: return
    viewModelScope.launch {
      eraser.deleteApp(pkg)
      leaveApp(pkg)
    }
  }

  /** The app's history is gone: an app-scoped screen closes, the all-apps screen drops the app from its filter. */
  private suspend fun leaveApp(pkg: String) {
    if (scoped) _back.send(Unit) else packages.update { it - pkg }
  }

  fun ignoreApp(deleteHistory: Boolean) {
    val pkg = packages.value.singleOrNull() ?: return
    viewModelScope.launch {
      eraser.ignoreApp(pkg, deleteHistory)
      if (deleteHistory) leaveApp(pkg)
      message.value = UiMessage.AppIgnored
    }
  }

  fun export(format: ExportFormat, discard: () -> Unit = {}, open: () -> OutputStream?) {
    viewModelScope.launch { message.value = exporter.exportTo(format, packages.value, discard, open) }
  }

  fun messageShown() {
    message.value = null
  }

  companion object {
    const val SEARCH_DEBOUNCE_MILLIS = 300L
  }
}
