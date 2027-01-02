package com.thomaskioko.tvmaniac.discover.presenter

import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverShow
import com.thomaskioko.tvmaniac.domain.episode.roundedScore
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
            score = it.voteAverage?.let(::roundedScore),
            overView = it.overview,
            logoImageUrl = it.logoPath,
            headerImageUrl = it.headerImagePath,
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
            score = it.voteAverage?.let(::roundedScore),
        )
    }
        .toImmutableList()
