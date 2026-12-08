package io.github.silviodidonna.unswipe.ui.screens

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.test.core.app.ApplicationProvider

/** Resource text for assertions, so tests follow wording changes in strings.xml. */
fun str(@StringRes id: Int, vararg args: Any): String =
  ApplicationProvider.getApplicationContext<Context>().getString(id, *args)

/** Fixed colors: UnswipeTheme uses wallpaper-based dynamic colors, which are not reproducible in a screenshot. */
@Composable
fun TestTheme(dark: Boolean = false, content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme(), content = content)
}
