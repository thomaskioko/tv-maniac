package com.thomaskioko.tvmaniac.discover.presenter

import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverShow
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingShow
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal fun List<ShowEntity>?.toShowList(): ImmutableList<DiscoverShow> =
    this?.map {
        DiscoverShow(
            showId = it.showId,
            tmdbId = it.tmdbId,
            title = it.title,
            posterImageUrl = it.posterPath,
            inLibrary = it.inLibrary,
            overView = it.overview,
        )
    }
        ?.toImmutableList()
        ?: persistentListOf()

internal fun List<StartWatchingShow>.toStartWatchingShowList(): ImmutableList<DiscoverShow> =
    map {
        DiscoverShow(
            showId = it.showId,
            tmdbId = it.tmdbId,
            title = it.title,
            posterImageUrl = it.posterPath,
            inLibrary = it.inLibrary,
        )
    }
        .toImmutableList()

// Bazel POC, Phase 4 scenario: a private change in a leaf Kotlin module.
@Suppress("unused")
private fun phase4Marker(): Int = 1
