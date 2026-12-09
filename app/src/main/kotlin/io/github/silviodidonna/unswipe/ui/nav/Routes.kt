package io.github.silviodidonna.unswipe.ui.nav

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The timeline; with [packageName] it is the screen of one Source app. */
@Serializable data class TimelineRoute(val packageName: String? = null) : NavKey

@Serializable data object AppsRoute : NavKey

@Serializable data class DetailRoute(val id: Long, val query: String = "") : NavKey

@Serializable data object IgnoredRoute : NavKey

@Serializable data object SettingsRoute : NavKey

@Serializable data object KeepAliveRoute : NavKey
