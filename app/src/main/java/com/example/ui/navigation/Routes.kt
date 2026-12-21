package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object SearchRoute

@Serializable
data object CollectionRoute

@Serializable
data object StatsRoute

@Serializable
data object SettingsRoute

@Serializable
data object AppearanceStudioRoute

@Serializable
data object ProfileRoute

@Serializable
data object AdminConsoleRoute

@Serializable
data class EconomyHubRoute(val initialTab: String = "OVERVIEW")

@Serializable
data class PublicProfileRoute(val userId: String)

@Serializable
data class AnimeDetailRoute(val slug: String)

@Serializable
data class PlayerRoute(
    val slug: String,
    val episodeNumber: Int,
    val animeTitle: String,
    val posterUrl: String,
    val categoryId: Int = 1,
)
