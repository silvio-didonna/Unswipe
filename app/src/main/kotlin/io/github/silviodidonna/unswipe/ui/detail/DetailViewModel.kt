package io.github.silviodidonna.unswipe.ui.detail

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.DataEraser
import io.github.silviodidonna.unswipe.data.db.AttachmentEntity
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.ui.common.UiMessage
import io.github.silviodidonna.unswipe.ui.nav.DetailRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [loaded] with a null [entry] means the Entry is gone (deleted): the screen closes. */
data class DetailUiState(
  val loaded: Boolean = false,
  val entry: EntryEntity? = null,
  val messages: List<MessageEntity> = emptyList(),
  val attachments: List<AttachmentEntity> = emptyList(),
  val message: UiMessage? = null,
  /** Set once the app's history is being deleted: the screen closes past the app's own timeline. */
  val deletedApp: String? = null,
)

@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
class DetailViewModel @AssistedInject constructor(
  @Assisted private val route: DetailRoute,
  private val repository: NotificationRepository,
  private val eraser: DataEraser,
  private val images: AttachmentBitmapLoader,
) : ViewModel() {
  @AssistedFactory
  interface Factory {
    fun create(route: DetailRoute): DetailViewModel
  }

  private val message = MutableStateFlow<UiMessage?>(null)
  private val deletedApp = MutableStateFlow<String?>(null)

  val state: StateFlow<DetailUiState> = combine(
    repository.observeEntry(route.id),
    repository.observeMessages(route.id),
    repository.observeAttachments(route.id),
    message,
    deletedApp,
  ) { entry, messages, attachments, msg, deleted -> DetailUiState(true, entry, messages, attachments, msg, deleted) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

  suspend fun loadImage(fileName: String): ImageBitmap? = images.load(fileName)

  fun deleteEntry() {
    viewModelScope.launch { eraser.deleteEntry(route.id) }
  }

  fun deleteApp() {
    val pkg = state.value.entry?.packageName ?: return
    deletedApp.value = pkg // before the delete, so the screen sees it when the Entry disappears
    viewModelScope.launch { eraser.deleteApp(pkg) }
  }

  fun ignoreApp(deleteHistory: Boolean) {
    val pkg = state.value.entry?.packageName ?: return
    if (deleteHistory) deletedApp.value = pkg
    viewModelScope.launch {
      eraser.ignoreApp(pkg, deleteHistory)
      message.value = UiMessage.AppIgnored
    }
  }

  fun messageShown() {
    message.value = null
  }
}
