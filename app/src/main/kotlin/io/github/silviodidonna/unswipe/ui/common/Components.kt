package io.github.silviodidonna.unswipe.ui.common

import androidx.compose.foundation.layout.Arrangement
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.lock.LocalAppLocked

@Composable
fun BackButton(onBack: () -> Unit) {
  IconButton(onClick = onBack) {
    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
  }
}

@Composable
fun EmptyState(text: String, icon: ImageVector, modifier: Modifier = Modifier) {
  Column(
    modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
  }
}

/** Collapsing large app bar; the caller applies `Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)` to its Scaffold. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LargeBar(
  title: String,
  scrollBehavior: TopAppBarScrollBehavior,
  modifier: Modifier = Modifier,
  onBack: (() -> Unit)? = null,
  actions: @Composable RowScope.() -> Unit = {},
) {
  LargeTopAppBar(
    modifier = modifier,
    title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    navigationIcon = { if (onBack != null) BackButton(onBack) },
    actions = actions,
    scrollBehavior = scrollBehavior,
  )
}

/** Widest column of content on large screens (Detail, Settings, onboarding). */
val MaxContentWidth = 640.dp

@Composable
fun transparentListItemColors() = ListItemDefaults.colors(containerColor = Color.Transparent)

/** A titled group of rows on a tonal surface. */
@Composable
fun SectionCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
  Column(modifier.fillMaxWidth()) {
    Text(
      title,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
    )
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
      Column(Modifier.fillMaxWidth(), content = content)
    }
  }
}

/** Test tag of the letter avatar, which is hidden from TalkBack because the row already names the app. */
const val LETTER_AVATAR_TAG = "letter_avatar"

private val iconCache = LruCache<String, ImageBitmap>(64)

/** The launcher icon of [packageName] (visible through the `<queries>` launcher intent), or a letter avatar of [label] when unavailable. */
@Composable
fun AppIcon(packageName: String, label: String, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val sizePx = with(LocalDensity.current) { 40.dp.roundToPx() }
  val icon by produceState(iconCache["$packageName@$sizePx"], packageName, sizePx) {
    if (value == null) {
      value = withContext(Dispatchers.IO) {
        try {
          context.packageManager.getApplicationIcon(packageName).toBitmap(sizePx, sizePx).asImageBitmap()
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          null
        }
      }?.also { iconCache.put("$packageName@$sizePx", it) }
    }
  }
  val bitmap = icon
  if (bitmap != null) {
    Image(bitmap, contentDescription = null, modifier = modifier.size(40.dp).clip(CircleShape))
  } else {
    Box(modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape).clearAndSetSemantics { testTag = LETTER_AVATAR_TAG }, contentAlignment = Alignment.Center) {
      Text(
        label.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  }
}

@Composable
fun ConfirmDialog(
  title: String,
  text: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  extra: (@Composable () -> Unit)? = null,
) {
  if (LocalAppLocked.current) return
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text)
        extra?.invoke()
      }
    },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
  )
}

@Composable
fun CheckboxRow(checked: Boolean, label: String, onChange: (Boolean) -> Unit) {
  Row(
    Modifier.heightIn(min = 48.dp).toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(checked = checked, onCheckedChange = null)
    Text(label, modifier = Modifier.padding(start = 12.dp))
  }
}

/** Confirm dialog to ignore an app, with the "also delete its history" choice (DECISIONS #23). */
@Composable
fun IgnoreAppDialog(appLabel: String, onConfirm: (deleteHistory: Boolean) -> Unit, onDismiss: () -> Unit) {
  var deleteHistory by rememberSaveable { mutableStateOf(false) }
  ConfirmDialog(
    title = stringResource(R.string.ignore_title, appLabel),
    text = stringResource(R.string.ignore_text),
    confirmLabel = stringResource(R.string.ignore_confirm),
    onConfirm = { onConfirm(deleteHistory) },
    onDismiss = onDismiss,
  ) { CheckboxRow(deleteHistory, stringResource(R.string.ignore_delete_history)) { deleteHistory = it } }
}

/** Shows [message] in [host] once and reports it through [onShown]. */
@Composable
fun MessageEffect(message: UiMessage?, host: SnackbarHostState, onShown: () -> Unit) {
  if (message == null) return
  val text = when (message) {
    is UiMessage.ExportDone -> pluralStringResource(R.plurals.export_done, message.count, message.count)
    UiMessage.ExportFailed -> stringResource(R.string.export_failed)
    UiMessage.AppIgnored -> stringResource(R.string.app_ignored)
    UiMessage.DataDeleted -> stringResource(R.string.data_deleted)
  }
  LaunchedEffect(message) {
    host.showSnackbar(text)
    onShown()
  }
}
