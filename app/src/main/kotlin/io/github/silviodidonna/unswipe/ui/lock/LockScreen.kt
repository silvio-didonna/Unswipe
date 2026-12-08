package io.github.silviodidonna.unswipe.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.silviodidonna.unswipe.R

/** True while the Lock covers the app. Windows of their own (dialogs, menus) must not show then. */
val LocalAppLocked = staticCompositionLocalOf { false }

/**
 * Keeps [content] composed while [locked] (so navigation and a pending file picker result survive), but hidden:
 * no drawing, no semantics, no focus, no IME, no touch, and no dialog or menu (see [LocalAppLocked]).
 */
@Composable
fun LockGate(locked: Boolean, onUnlock: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  val focus = LocalFocusManager.current
  val keyboard = LocalSoftwareKeyboardController.current
  LaunchedEffect(locked) {
    if (locked) {
      focus.clearFocus(force = true)
      keyboard?.hide()
    }
  }
  Box(modifier) {
    val hidden = if (locked) Modifier.alpha(0f).clearAndSetSemantics {}.focusProperties { canFocus = false } else Modifier
    CompositionLocalProvider(LocalAppLocked provides locked) { Box(Modifier.fillMaxSize().then(hidden)) { content() } }
    if (locked) LockScreen(onUnlock)
  }
}

/** Covers the app while the Lock is engaged. Opaque, and swallows touches meant for the hidden app. */
@Composable
fun LockScreen(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pointerInput(Unit) {}
      .safeDrawingPadding().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
    Text(stringResource(R.string.lock_locked), style = MaterialTheme.typography.bodyLarge)
    Button(onClick = onUnlock) { Text(stringResource(R.string.lock_unlock)) }
  }
}
