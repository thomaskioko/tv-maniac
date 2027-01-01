package com.thomaskioko.tvmaniac.showdetails.ui

import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.presenter.showdetails.ShowDetailsState
import com.thomaskioko.tvmaniac.presenter.showdetails.cast.ShowDetailsCastState
import com.thomaskioko.tvmaniac.presenter.showdetails.header.ShowDetailsHeaderState
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastTab
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewDepartmentModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CrewMemberModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadge
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ProviderModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.SeasonModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.TrailerModel
import com.thomaskioko.tvmaniac.presenter.showdetails.providers.ShowDetailsProvidersState
import com.thomaskioko.tvmaniac.presenter.showdetails.recommended.ShowDetailsRecommendedState
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesState
import com.thomaskioko.tvmaniac.presenter.showdetails.similar.ShowDetailsSimilarState
import com.thomaskioko.tvmaniac.presenter.showdetails.trailers.ShowDetailsTrailersState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

internal val previewHeaderState = ShowDetailsHeaderState(
    tmdbId = 84958,
    title = "Loki",
    overview = "After stealing the Tesseract during the events of \"Avengers: Endgame,\" an alternate " +
        "version of Loki is brought to the mysterious Time Variance Authority, a bureaucratic organization " +
        "that exists outside of time and space and monitors the timeline.",
    language = "en",
    posterImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
    backdropImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
    year = "2024",
    status = "Returning Series",
    votes = 4958,
    rating = 8.1,
    communityRating = 8.4,
    communityVotes = 4958,
    isInLibrary = true,
    genres = persistentListOf("Horror", "Action"),
    listActionLabel = "Add To List",
)

internal val previewHeaderStateRated = previewHeaderState.copy(userRating = 9)

internal val previewHeaderStateMarkShowWatched = previewHeaderState.copy(
    showMoreSheet = true,
    canMarkShowWatched = true,
    unwatchedEpisodeCount = 8,
    markShowWatchedLabel = "Mark show as watched",
)

internal val previewHeaderStateMarkShowWatchedConfirm = previewHeaderState.copy(
    showMarkShowWatchedConfirmation = true,
    canMarkShowWatched = true,
    unwatchedEpisodeCount = 8,
    markShowWatchedTitle = "Mark show as watched?",
    markShowWatchedMessage = "This will mark 8 episodes as watched.",
)

internal val previewHeaderStateInList = previewHeaderState.copy(
    isInList = true,
    listActionLabel = "In List",
)

internal val previewSeasonsEpisodesState = ShowDetailsSeasonsEpisodesState(
    seasonsList = persistentListOf(
        SeasonModel(
            seasonId = 114355L,
            tvShowId = 84958L,
            name = "Season 1",
            seasonNumber = 1L,
        ),
    ),
    numberOfSeasons = 1,
    watchedEpisodesCount = 0,
    totalEpisodesCount = 6,
    watchProgress = 0f,
    selectedSeasonIndex = -1,
    continueTrackingEpisodes = persistentListOf(
        ContinueTrackingEpisodeModel(
            episodeId = 121L,
            seasonId = 1L,
            showId = 1L,
            episodeNumber = 1,
            seasonNumber = 2,
            episodeNumberFormatted = "S01 | E01",
            episodeTitle = "Season Premiere",
            imageUrl = null,
            isWatched = false,
            daysUntilAir = null,
            hasAired = true,
            badge = EpisodeCardBadge(EpisodeCardBadgeType.UP_NEXT, "Up Next"),
            airDate = "Jun 9, 2021",
            overview = "Loki lands in the Time Variance Authority and has to answer for stealing the Tesseract.",
            runtime = "51m",
            rating = 8.1,
        ),
        ContinueTrackingEpisodeModel(
            episodeId = 122L,
            seasonId = 1L,
            showId = 1L,
            episodeNumber = 2,
            seasonNumber = 2,
            episodeNumberFormatted = "S01 | E02",
            episodeTitle = "The Aftermath",
            imageUrl = null,
            isWatched = false,
            daysUntilAir = null,
            hasAired = true,
            airDate = "Jun 16, 2021",
            overview = "A new variant leaves the agents looking for help from the one who knows him best.",
            runtime = "54m",
            rating = 7.9,
        ),
    ),
    continueTrackingScrollIndex = 0,
    updatingEpisodeIds = persistentSetOf(),
    cardStyleLabel = "Toggle list style",
)

internal val previewCastState = ShowDetailsCastState(
    title = "Cast & crew",
    castLabel = "Cast",
    crewLabel = "Crew",
    listStyleLabel = "Toggle list style",
    seeAllLabel = "See all",
    castsList = persistentListOf(
        CastModel(
            id = 1L,
            name = "Tom Hiddleston",
            profileUrl = null,
            characterName = "Loki",
            episodeCount = "12 Episodes",
        ),
        CastModel(
            id = 2L,
            name = "Sophia Di Martino",
            profileUrl = null,
            characterName = "Sylvie",
        ),
        CastModel(
            id = 3L,
            name = "Owen Wilson",
            profileUrl = null,
            characterName = "",
        ),
    ),
    crew = persistentListOf(
        CrewDepartmentModel(
            title = "Directing",
            members = persistentListOf(
                CrewMemberModel(id = 4L, name = "Kate Herron", profileUrl = null, job = "Director"),
            ),
        ),
        CrewDepartmentModel(
            title = "Writing",
            members = persistentListOf(
                CrewMemberModel(id = 5L, name = "Michael Waldron", profileUrl = null, job = "Writer"),
                CrewMemberModel(id = 6L, name = "Eric Martin", profileUrl = null, job = "Story Editor"),
            ),
        ),
        CrewDepartmentModel(
            title = "Production",
            members = persistentListOf(
                CrewMemberModel(id = 7L, name = "Kevin Feige", profileUrl = null, job = "Executive Producer"),
            ),
        ),
    ),
)

internal val previewCastListState = previewCastState.copy(isListStyle = true)

internal val previewCrewState = previewCastState.copy(selectedTab = CastTab.CREW)

internal val previewNoCastState = previewCastState.copy(castsList = persistentListOf())

internal val previewNoCrewState = previewCastState.copy(crew = persistentListOf())

internal val previewNoCastAndNoCrewState = previewNoCastState.copy(crew = persistentListOf())

internal val previewProvidersState = ShowDetailsProvidersState(
    providers = persistentListOf(
        ProviderModel(
            id = 1L,
            logoUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
            name = "Netflix",
            offerLabel = "Stream",
        ),
        ProviderModel(
            id = 300L,
            logoUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
            name = "Pluto TV",
            offerLabel = "Free or With Ads",
        ),
        ProviderModel(
            id = 582L,
            logoUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
            name = "Paramount+ Amazon Channel with Showtime",
            offerLabel = "Stream",
        ),
    ),
)

internal val previewTrailersState = ShowDetailsTrailersState(
    title = "Trailers",
    trailersList = persistentListOf(
        TrailerModel(
            showId = 1232L,
            key = "1",
            name = "Official Trailer",
            youtubeThumbnailUrl = "",
        ),
    ),
    hasWebViewInstalled = false,
)

internal val previewSimilarState = ShowDetailsSimilarState(
    similarShows = persistentListOf(
        ShowModel(
            showId = 1232L,
            title = "Loki",
            posterImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
            backdropImageUrl = null,
            isInLibrary = false,
        ),
    ),
)

internal val previewRecommendedState = ShowDetailsRecommendedState(
    recommendedShows = persistentListOf(
        ShowModel(
            showId = 1233L,
            title = "Ozark",
            posterImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
            backdropImageUrl = null,
            isInLibrary = false,
        ),
    ),
)

internal val previewHostState = ShowDetailsState()

internal val previewHostStateWithMessage = ShowDetailsState(
    message = UiMessage(message = "Couldn't load show details. Can't reach TMDB. Check your connection and try again."),
)
