package io.github.silviodidonna.unswipe.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.silviodidonna.unswipe.ui.apps.AppsScreen
import io.github.silviodidonna.unswipe.ui.detail.DetailScreen
import io.github.silviodidonna.unswipe.ui.ignored.IgnoredScreen
import io.github.silviodidonna.unswipe.ui.settings.SettingsScreen
import io.github.silviodidonna.unswipe.ui.timeline.TimelineScreen

/** Adds [key] unless it is already on top (double tap, equal route). */
internal fun MutableList<NavKey>.push(key: NavKey) {
  if (lastOrNull() != key) add(key)
}

/** Pops the Detail screen and the now-empty timeline of [packageName] below it. */
internal fun MutableList<NavKey>.popDeletedApp(packageName: String) {
  removeLastOrNull()
  if (lastOrNull() == TimelineRoute(packageName)) removeLastOrNull()
}

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
  val backStack = rememberNavBackStack(TimelineRoute())
  val back = { backStack.removeLastOrNull(); Unit }
  NavDisplay(
    backStack = backStack,
    modifier = modifier,
    onBack = back,
    // The ViewModel decorator scopes each ViewModel to its back stack entry.
    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
    entryProvider = entryProvider {
      entry<TimelineRoute> { route ->
        TimelineScreen(
          route = route,
          onOpenEntry = { backStack.push(DetailRoute(it)) },
          onOpenApps = { backStack.push(AppsRoute) },
          onOpenSettings = { backStack.push(SettingsRoute) },
          onBack = if (route.packageName != null) back else null,
        )
      }
      entry<AppsRoute> { AppsScreen(onOpenApp = { backStack.push(TimelineRoute(it)) }, onBack = back) }
      entry<DetailRoute> { DetailScreen(it, onBack = back, onAppDeleted = backStack::popDeletedApp) }
      entry<SettingsRoute> { SettingsScreen(onOpenIgnored = { backStack.push(IgnoredRoute) }, onBack = back) }
      entry<IgnoredRoute> { IgnoredScreen(onBack = back) }
    },
  )
}
