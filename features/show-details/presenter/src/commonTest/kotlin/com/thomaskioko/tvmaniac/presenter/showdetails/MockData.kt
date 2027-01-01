package com.thomaskioko.tvmaniac.presenter.showdetails

import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.RecommendedShows
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.db.ShowSeasons
import com.thomaskioko.tvmaniac.db.SimilarShows
import com.thomaskioko.tvmaniac.db.TvshowDetails
import com.thomaskioko.tvmaniac.db.WatchProvidersByShowId
import com.thomaskioko.tvmaniac.episodes.api.model.SeasonWatchProgress
import com.thomaskioko.tvmaniac.episodes.api.model.ShowWatchProgress
import com.thomaskioko.tvmaniac.seasondetails.api.model.ContinueTrackingResult
import com.thomaskioko.tvmaniac.seasondetails.api.model.EpisodeDetails
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

private fun LocalDate.toEpochMillis(): Long =
    atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

val similarShowList = listOf(
    SimilarShows(
        tmdb_id = Id(184958),
        name = "Loki",
        poster_path = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
        backdrop_path = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
        in_library = 0,
        show_id = Id(18495),
        trakt_id = Id(18495),
    ),
)

val recommendedShowList = listOf(
    RecommendedShows(
        name = "Loki",
        poster_path = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
        backdrop_path = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
        in_library = 0,
        show_id = Id(18495),
        parent_tmdb_id = Id(18495),
    ),
)

val seasons = listOf(
    ShowSeasons(
        season_id = Id(84958),
        show_id = Id(114355),
        season_title = "Season 1",
        season_number = 1,
        episode_count = 10,
    ),
)

val tvShowDetails = TvshowDetails(
    trakt_id = 84958L,
    tmdb_id = Id(84958),
    name = "Loki",
    overview = "After stealing the Tesseract in Avengers: Endgame, Loki lands before the Time Variance Authority.",
    language = "en",
    year = "2021-06-09",
    ratings = 8.0,
    status = "Ended",
    vote_count = 1,
    poster_path = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
    backdrop_path = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
    logo_path = null,
    textless_poster_path = null,
    artwork_checked = 0,
    genres = listOf("Action", "Adventure", "Sci-Fi"),
    season_numbers = "2",
    in_library = 0,
)

val showCast = listOf(
    ShowCast(
        cast_id = Id(1),
        trakt_id = Id(84958),
        show_id = Id(84958),
        name = "Tom Hiddleston",
        profile_path = "/profile.jpg",
        character_name = "Loki",
        episode_count = null,
    ),
)

val watchProviderList = listOf(
    WatchProvidersByShowId(
        provider_id = Id(184958),
        name = "Netflix",
        logo_path = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
        tmdb_id = Id(18495),
        show_id = Id(18495),
        offer_types = "STREAM",
    ),
)

val testEpisodeDetails = EpisodeDetails(
    id = 1001L,
    seasonId = 101L,
    name = "Pilot",
    seasonNumber = 1L,
    episodeNumber = 1L,
    runtime = 45L,
    overview = "The first episode",
    voteAverage = 8.5,
    voteCount = 100L,
    stillPath = "/episode1.jpg",
    firstAired = LocalDate(2023, 1, 1).toEpochMillis(),
    isWatched = false,
    daysUntilAir = null,
    hasAired = true,
)

val testContinueTrackingResult = ContinueTrackingResult(
    episodes = listOf(
        testEpisodeDetails,
        testEpisodeDetails.copy(id = 1002L, episodeNumber = 2L, name = "Episode 2"),
        testEpisodeDetails.copy(id = 1003L, episodeNumber = 3L, name = "Episode 3"),
    ).toImmutableList(),
    currentSeasonNumber = 1L,
    currentSeasonId = 101L,
)

val testShowWatchProgress = ShowWatchProgress(
    showId = 84958L,
    watchedCount = 5,
    totalCount = 10,
)

val testSeasonsWithProgress = listOf(
    ShowSeasons(
        season_id = Id(101),
        show_id = Id(84958),
        season_title = "Season 1",
        season_number = 1,
        episode_count = 10,
    ),
    ShowSeasons(
        season_id = Id(102),
        show_id = Id(84958),
        season_title = "Season 2",
        season_number = 2,
        episode_count = 10,
    ),
)

val testSeasonWatchProgress = listOf(
    SeasonWatchProgress(
        showId = 84958L,
        seasonNumber = 1L,
        watchedCount = 8,
        totalCount = 10,
    ),
    SeasonWatchProgress(
        showId = 84958L,
        seasonNumber = 2L,
        watchedCount = 3,
        totalCount = 12,
    ),
)

val testPartialSeasonProgress = listOf(
    SeasonWatchProgress(
        showId = 84958L,
        seasonNumber = 1L,
        watchedCount = 5,
        totalCount = 10,
    ),
)

val testCompletedSeasonProgress = listOf(
    SeasonWatchProgress(
        showId = 84958L,
        seasonNumber = 1L,
        watchedCount = 10,
        totalCount = 10,
    ),
)
