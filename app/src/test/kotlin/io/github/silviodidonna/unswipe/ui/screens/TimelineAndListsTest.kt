package io.github.silviodidonna.unswipe.ui.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.data.IgnoredAppInfo
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.ui.apps.AppsContent
import io.github.silviodidonna.unswipe.ui.ignored.IgnoredContent
import io.github.silviodidonna.unswipe.ui.common.LETTER_AVATAR_TAG
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.timeline.TimelineContent
import io.github.silviodidonna.unswipe.ui.timeline.TimelineUiState
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimelineAndListsTest {
  @get:Rule val rule = createComposeRule()

  private val apps = listOf(AppSummary("com.example.chat", "Chat", 2, 2_000), AppSummary("com.example.mail", "Mail", 1, 1_000))
  private val items = listOf(
    TimelineItem.Header(LocalDate.of(2026, 1, 2), 1_000),
    TimelineItem.Row(entry(key = "a", title = "Lunch?", text = "Noon at the usual place", time = 1_000).copy(id = 7)),
  )

  private fun timeline(
    state: TimelineUiState,
    list: List<TimelineItem> = emptyList(),
    loading: Boolean = false,
    onOpenEntry: (Long, String) -> Unit = { _, _ -> },
    onSwipedOnly: (Boolean) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onExport: () -> Unit = {},
    onToggle: (String) -> Unit = {},
    onClear: () -> Unit = {},
    onQuery: (String) -> Unit = {},
  ) = rule.setContent {
    TestTheme {
      TimelineContent(
        state = state, items = pagingItems(list, loading), snackbar = SnackbarHostState(), onQueryChange = onQuery, onSwipedOnlyChange = onSwipedOnly, onAppToggled = onToggle, onAppFilterCleared = onClear,
        onOpenEntry = onOpenEntry, onOpenApps = {}, onOpenSettings = {}, onBack = onBack, onExport = onExport,
        onIgnore = {}, onDelete = {},
      )
    }
  }

  @Test fun emptyTimelineShowsHint() {
    timeline(TimelineUiState())
    rule.onNodeWithText(str(R.string.timeline_empty)).assertExists()
    rule.onNodeWithText(str(R.string.search_empty)).assertDoesNotExist()
  }

  @Test fun loadingTimelineHidesEmptyState() {
    timeline(TimelineUiState(), loading = true)
    rule.onNodeWithText(str(R.string.timeline_empty)).assertDoesNotExist()
    rule.onNodeWithText(str(R.string.search_empty)).assertDoesNotExist()
  }

  // The splash gate opens when refresh is no longer Loading, so before the first page it must be Loading.
  @Test fun beforeTheFirstPageRefreshIsLoadingAndNoEmptyStateShows() {
    var refresh: LoadState? = null
    rule.setContent {
      TestTheme {
        val items = remember { flow<PagingData<TimelineItem>> { awaitCancellation() } }.collectAsLazyPagingItems()
        refresh = items.loadState.refresh
        TimelineContent(
          state = TimelineUiState(), items = items, snackbar = SnackbarHostState(), onQueryChange = {}, onSwipedOnlyChange = {}, onAppToggled = {}, onAppFilterCleared = {},
          onOpenEntry = { _, _ -> }, onOpenApps = {}, onOpenSettings = {}, onBack = null, onExport = {}, onIgnore = {}, onDelete = {},
        )
      }
    }
    assertTrue(refresh is LoadState.Loading)
    rule.onNodeWithText(str(R.string.timeline_empty)).assertDoesNotExist()
  }

  @Test fun changingTheAppFilterScrollsBackToTheTop() {
    val many = (0 until 60).map { TimelineItem.Row(entry(key = "k$it", title = "Entry $it", time = 1_000L + it).copy(id = it.toLong())) }
    var state by mutableStateOf(TimelineUiState())
    rule.setContent {
      TestTheme {
        TimelineContent(
          state = state, items = pagingItems(many), snackbar = SnackbarHostState(), onQueryChange = {}, onSwipedOnlyChange = {}, onAppToggled = {}, onAppFilterCleared = {},
          onOpenEntry = { _, _ -> }, onOpenApps = {}, onOpenSettings = {}, onBack = null, onExport = {}, onIgnore = {}, onDelete = {},
        )
      }
    }
    rule.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
    rule.onNodeWithText("Entry 0").assertDoesNotExist()
    state = TimelineUiState(packages = setOf("com.example.chat"))
    rule.waitForIdle()
    rule.onNodeWithText("Entry 0").assertIsDisplayed()
  }

  @Test fun emptySearchResultSaysNothingMatches() {
    timeline(TimelineUiState(query = "zzz"))
    rule.onNodeWithText(str(R.string.search_empty)).assertExists()
    rule.onNodeWithText(str(R.string.timeline_empty)).assertDoesNotExist()
  }

  @Test fun rowOpensItsEntry() {
    var opened: Long? = null
    timeline(TimelineUiState(), items, onOpenEntry = { id, _ -> opened = id })
    rule.onNodeWithText("Lunch?").performClick()
    assertEquals(7L, opened)
  }

  @Test fun swipedFilterReflectsAndTogglesState() {
    var requested: Boolean? = null
    timeline(TimelineUiState(), items, onSwipedOnly = { requested = it })
    rule.onNodeWithText(str(R.string.filter_swiped)).assertIsNotSelected().performClick()
    assertEquals(true, requested)
  }

  @Test fun swipedFilterShowsSelectedWhenActive() {
    timeline(TimelineUiState(swipedOnly = true), items)
    rule.onNodeWithText(str(R.string.filter_swiped)).assertIsSelected()
  }

  @Test fun appMenuOnlyInsideOneAppAndBackOnlyWhenGiven() {
    timeline(TimelineUiState(), items)
    rule.onNodeWithContentDescription(str(R.string.more_options)).assertDoesNotExist()
    rule.onNodeWithContentDescription(str(R.string.back)).assertDoesNotExist()
  }

  @Test fun appTimelineHasMenuAndBack() {
    var exported = false
    var back = false
    timeline(TimelineUiState(packages = setOf("com.example.chat"), apps = apps), items, onBack = { back = true }, onExport = { exported = true })
    rule.onNodeWithContentDescription(str(R.string.back)).performClick()
    rule.onNodeWithContentDescription(str(R.string.more_options)).performClick()
    rule.onNodeWithText(str(R.string.export_app)).performClick()
    assertTrue(back && exported)
  }

  @Test fun selectedAppsShowAsRemovableChipsAndAppsChipOpensTheSheet() {
    val toggled = mutableListOf<String>()
    timeline(TimelineUiState(packages = setOf("com.example.chat", "com.example.mail"), apps = apps), items, onToggle = { toggled += it })
    rule.onNodeWithText(str(R.string.filter_app)).assertIsSelected()
    rule.onNodeWithText("Chat").assertIsSelected()
    rule.onNode(hasContentDescription(str(R.string.filter_remove_app, "Mail")), useUnmergedTree = true).assertExists()
    rule.onNodeWithText("Mail").performClick()
    assertEquals(listOf("com.example.mail"), toggled)
  }

  @Test fun searchBarReportsTypedTextClearsAndSubmitsWithTheSearchImeAction() {
    val queries = mutableListOf<String>()
    timeline(TimelineUiState(), items, onQuery = { queries += it })
    val field = rule.onNode(hasSetTextAction())
    field.performTextInput("lunch")
    rule.waitForIdle()
    assertEquals("lunch", queries.last())
    field.performImeAction()
    rule.onNodeWithContentDescription(str(R.string.clear_search)).performClick()
    rule.waitForIdle()
    assertEquals("", queries.last())
    rule.onNodeWithContentDescription(str(R.string.clear_search)).assertDoesNotExist()
  }

  @Test fun appsChipComesBeforeTheSelectedAppChips() {
    timeline(TimelineUiState(packages = setOf("com.example.chat", "com.example.mail"), apps = apps), items)
    val appsLeft = rule.onNodeWithText(str(R.string.filter_app)).fetchSemanticsNode().boundsInRoot.left
    assertTrue(appsLeft < rule.onNodeWithText("Chat").fetchSemanticsNode().boundsInRoot.left)
    assertTrue(appsLeft < rule.onNodeWithText("Mail").fetchSemanticsNode().boundsInRoot.left)
  }

  @Test fun noAppChipsOnAnAppScreen() {
    timeline(TimelineUiState(packages = setOf("com.example.chat"), apps = apps), items, onBack = {})
    rule.onNodeWithText(str(R.string.filter_app)).assertDoesNotExist()
  }

  @Test fun sheetListsAppsAsCheckboxesAndClears() {
    val toggled = mutableListOf<String>()
    var cleared = false
    timeline(TimelineUiState(packages = setOf("com.example.mail"), apps = apps), items, onToggle = { toggled += it }, onClear = { cleared = true })
    rule.onNodeWithText(str(R.string.filter_app)).performClick()
    rule.onNodeWithText(str(R.string.filter_apps_title)).assertExists()
    rule.onNode(isToggleable() and hasText("Mail", substring = true)).assertIsOn()
    rule.onNode(isToggleable() and hasText("Chat", substring = true)).assertIsOff().performClick()
    assertEquals(listOf("com.example.chat"), toggled)
    rule.onNodeWithText(str(R.string.filter_apps_clear)).performClick()
    assertTrue(cleared)
  }

  @Test fun clearIsDisabledWithoutSelection() {
    timeline(TimelineUiState(apps = apps), items)
    rule.onNodeWithText(str(R.string.filter_app)).performClick()
    rule.onNodeWithText(str(R.string.filter_apps_clear)).assertIsNotEnabled()
  }

  @Test fun filteredTimelineOfSeveralAppsOffersOnlyExport() {
    var exported = false
    timeline(TimelineUiState(packages = setOf("com.example.chat", "com.example.mail"), apps = apps), items, onExport = { exported = true })
    rule.onNodeWithContentDescription(str(R.string.more_options)).performClick()
    rule.onNodeWithText(str(R.string.ignore_app)).assertDoesNotExist()
    rule.onNodeWithText(str(R.string.delete_app_history)).assertDoesNotExist()
    rule.onNodeWithText(str(R.string.export_filtered)).performClick()
    assertTrue(exported)
  }

  @Test fun appsListShowsCountsAndDeletesOrOpens() {
    var opened: String? = null
    var deleted: String? = null
    rule.setContent {
      TestTheme { AppsContent(apps, SnackbarHostState(), onOpenApp = { opened = it }, onBack = {}, onDelete = { deleted = it }) }
    }
    rule.onNodeWithText("2 notifications").assertExists()
    rule.onNodeWithText("1 notification").assertExists()
    rule.onNodeWithText("Mail").performClick()
    rule.onNode(hasContentDescription(str(R.string.delete_app_cd, "Chat"))).performClick()
    assertEquals("com.example.mail", opened)
    assertEquals("com.example.chat", deleted)
  }

  @Test fun rowsWithoutAnInstalledAppShowALetterAvatar() {
    timeline(TimelineUiState(), items)
    rule.onNodeWithTag(LETTER_AVATAR_TAG, useUnmergedTree = true).assertExists()
  }

  @Test fun appsAndIgnoredListsHideTheEmptyStateUntilLoaded() {
    rule.setContent {
      TestTheme {
        AppsContent(null, SnackbarHostState(), {}, {}, {})
        IgnoredContent(null, {}, {})
      }
    }
    rule.onNodeWithText(str(R.string.timeline_empty)).assertDoesNotExist()
    rule.onNodeWithText(str(R.string.ignored_empty)).assertDoesNotExist()
  }

  @Test fun appsListEmptyState() {
    rule.setContent { TestTheme { AppsContent(emptyList(), SnackbarHostState(), {}, {}, {}) } }
    rule.onNodeWithText(str(R.string.timeline_empty)).assertExists()
  }

  @Test fun ignoredListUnignoresAndFallsBackToPackageName() {
    var unignored: String? = null
    rule.setContent {
      TestTheme {
        IgnoredContent(listOf(IgnoredAppInfo("com.example.old", null, 3), IgnoredAppInfo("com.example.chat", "Chat", 0)), { unignored = it }, {})
      }
    }
    rule.onNodeWithText("com.example.old").assertExists()
    rule.onNodeWithText("Chat").assertExists()
    rule.onAllNodesWithText(str(R.string.unignore))[0].performClick()
    assertEquals("com.example.old", unignored)
  }

  @Test fun ignoredListEmptyState() {
    rule.setContent { TestTheme { IgnoredContent(emptyList(), {}, {}) } }
    rule.onNodeWithText(str(R.string.ignored_empty)).assertExists()
  }
}
