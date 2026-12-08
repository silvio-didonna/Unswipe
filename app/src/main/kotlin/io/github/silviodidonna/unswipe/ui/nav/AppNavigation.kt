package io.github.silviodidonna.unswipe.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.silviodidonna.unswipe.ui.apps.AppsScreen
import io.github.silviodidonna.unswipe.ui.detail.DetailScreen
import io.github.silviodidonna.unswipe.ui.ignored.IgnoredScreen
import io.github.silviodidonna.unswipe.ui.settings.SettingsScreen
import io.github.silviodidonna.unswipe.ui.timeline.TimelineScreen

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
          onOpenEntry = { backStack.add(DetailRoute(it)) },
          onOpenApps = { backStack.add(AppsRoute) },
          onOpenSettings = { backStack.add(SettingsRoute) },
          onBack = if (route.packageName != null) back else null,
        )
      }
      entry<AppsRoute> { AppsScreen(onOpenApp = { backStack.add(TimelineRoute(it)) }, onBack = back) }
      entry<DetailRoute> { DetailScreen(it, onBack = back) }
      entry<SettingsRoute> { SettingsScreen(onOpenIgnored = { backStack.add(IgnoredRoute) }, onBack = back) }
      entry<IgnoredRoute> { IgnoredScreen(onBack = back) }
    },
  )
}
