package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.episodedetails.presenter.AdjacentSeasonModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeCreditModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsLabels
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeInfoModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePageModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePickerState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePickerStyle
import com.thomaskioko.tvmaniac.episodedetails.presenter.PickerEpisodeModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.PickerSeasonModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.WatchModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal val previewLabels = EpisodeDetailsLabels(
    back = "Navigate back",
    refreshing = "Refreshing",
    rate = "Rate",
    watchHistory = "Watch history",
    watchAgain = "Watch again",
    changeDate = "Change date",
    removeFromHistory = "Remove from history",
    more = "More",
    about = "About this episode",
    cast = "Cast",
    crew = "Crew",
    retry = "Retry",
    previousEpisode = "Previous episode",
    nextEpisode = "Next episode",
    goToEpisode = "Go to episode",
    chooseSeason = "Choose season",
    numbers = "Numbers",
    images = "Images",
    close = "Dismiss",
    seasonUnaired = "This season hasn't aired yet. Episodes will appear here once they're announced.",
    watched = "Watched",
)

internal val previewPages = persistentListOf(
    EpisodePageModel(id = 1, imageUrl = "/first.jpg"),
    EpisodePageModel(id = 2, imageUrl = "/second.jpg"),
    EpisodePageModel(id = 3, imageUrl = "/third.jpg"),
)

internal val previewEpisode = EpisodeInfoModel(
    code = "S02E02",
    title = "Watch It All Burn",
    rating = 9.0,
    votes = "37780 votes",
    airDate = "Nov 9, 2024",
    runtime = "40 minutes",
    overview = "With Piltover ready for war, the Undercity weighs its options. " +
        "Jinx lies low and plots her next move. A pivotal conversation takes place.",
    isWatched = false,
    userRating = null,
    toggleLabel = "Mark watched",
    isUpdating = false,
)

internal val previewState = EpisodeDetailsState(
    isLoading = false,
    showName = "Arcane",
    selectedEpisodeId = 2,
    episodes = previewPages,
    episode = previewEpisode,
    cast = persistentListOf(
        EpisodeCreditModel(id = 10, name = "Hailee Steinfeld", role = "Vi", profileUrl = null),
        EpisodeCreditModel(id = 11, name = "Ella Purnell", role = "Jinx", profileUrl = null),
        EpisodeCreditModel(id = 12, name = "Katie Leung", role = "Caitlyn", profileUrl = null),
        EpisodeCreditModel(id = 13, name = "Harry Lloyd", role = "Viktor", profileUrl = null),
    ),
    crew = persistentListOf(
        EpisodeCreditModel(id = 20, name = "Arnaud Delord", role = "Director", profileUrl = null),
        EpisodeCreditModel(id = 21, name = "Pascal Charrue", role = "Director", profileUrl = null),
        EpisodeCreditModel(id = 22, name = "Amanda Overton", role = "Writer", profileUrl = null),
        EpisodeCreditModel(id = 21, name = "Pascal Charrue", role = "Writer", profileUrl = null),
    ),
    seasonLink = "Season 2 episodes",
    labels = previewLabels,
)

internal val previewWatchedState = previewState.copy(
    episode = previewEpisode.copy(isWatched = true, userRating = 8, toggleLabel = "Mark unwatched"),
    watchHistory = persistentListOf(
        WatchModel(id = "rewatch-2", label = "Watched again", date = "Dec 2, 2025 at 8:15 PM", canChangeDate = false),
        WatchModel(id = "first", label = "First watch", date = "Nov 16, 2025 at 9:00 PM", canChangeDate = false),
    ),
    canWatchAgain = true,
)

internal val previewNoCreditsState = previewState.copy(
    episodes = persistentListOf(
        EpisodePageModel(id = 1, imageUrl = null),
        EpisodePageModel(id = 2, imageUrl = null),
        EpisodePageModel(id = 3, imageUrl = null),
    ),
    episode = previewEpisode.copy(rating = null, votes = null, overview = null),
    cast = persistentListOf(),
    crew = persistentListOf(),
)

internal val previewLastEpisodeState = previewState.copy(
    selectedEpisodeId = 3,
    episode = previewEpisode.copy(code = "S02E03", title = "Finally Got the Name Right"),
    adjacentSeason = AdjacentSeasonModel(label = "Next season", episodeId = 4),
)

internal val previewLoadingState = EpisodeDetailsState(selectedEpisodeId = 2, showName = "Arcane", labels = previewLabels)

internal val previewErrorState = EpisodeDetailsState(
    isLoading = false,
    loadError = "Something went wrong. Please try again.",
    selectedEpisodeId = 2,
    labels = previewLabels,
)

internal val previewInlineErrorState = previewState.copy(loadError = "Something went wrong. Please try again.")

internal val previewErrorWithoutEpisodeState = previewInlineErrorState.copy(
    episode = null,
    cast = persistentListOf(),
    crew = persistentListOf(),
)

internal val previewErrorWithoutPagesState = previewInlineErrorState.copy(
    episodes = persistentListOf(),
    seasonLink = "",
)

internal val previewRefreshingState = previewState.copy(isRefreshing = true)

internal val previewSavingState = previewState.copy(episode = previewEpisode.copy(isUpdating = true))

internal fun previewPickerEpisodes(count: Int, current: Int): ImmutableList<PickerEpisodeModel> = (1..count)
    .map { number ->
        PickerEpisodeModel(
            id = number.toLong(),
            number = number.toLong(),
            label = "Episode $number",
            title = "Title $number",
            imageUrl = "/$number.jpg",
            isCurrent = number == current,
        )
    }
    .toImmutableList()

internal val previewPicker = EpisodePickerState(
    seasons = persistentListOf(
        PickerSeasonModel(seasonNumber = 0, title = "Specials", episodeCount = "24 Episodes", isSelected = false),
        PickerSeasonModel(seasonNumber = 1, title = "Season 1", episodeCount = "9 Episodes", isSelected = false),
        PickerSeasonModel(seasonNumber = 2, title = "Season 2", episodeCount = "9 Episodes", isSelected = true),
    ),
    isChoosingSeason = false,
    style = EpisodePickerStyle.NUMBERS,
    episodes = previewPickerEpisodes(count = 9, current = 2),
    isLoading = false,
    error = null,
)

internal val previewImagesPicker = previewPicker.copy(style = EpisodePickerStyle.IMAGES)

internal val previewSeasonListPicker = previewPicker.copy(isChoosingSeason = true)

internal val previewOtherSeasonPicker = previewPicker.copy(
    seasons = previewPicker.seasons.map { it.copy(isSelected = it.seasonNumber == 1L) }.toImmutableList(),
    episodes = previewPickerEpisodes(count = 9, current = 0),
)

internal val previewLoadingPicker = previewPicker.copy(episodes = persistentListOf(), isLoading = true)

internal val previewErrorPicker = previewPicker.copy(episodes = persistentListOf(), error = "Something went wrong. Please try again.")

internal val previewUnairedPicker = previewPicker.copy(episodes = persistentListOf())

internal class EpisodePickerPreviewParameterProvider : PreviewParameterProvider<EpisodePickerState> {
    override val values: Sequence<EpisodePickerState>
        get() = sequenceOf(
            previewPicker,
            previewImagesPicker,
            previewSeasonListPicker,
            previewLoadingPicker,
            previewErrorPicker,
            previewUnairedPicker,
        )
}

internal class EpisodeDetailsPreviewParameterProvider : PreviewParameterProvider<EpisodeDetailsState> {
    override val values: Sequence<EpisodeDetailsState>
        get() = sequenceOf(
            previewState,
            previewWatchedState,
            previewNoCreditsState,
            previewLastEpisodeState,
            previewLoadingState,
            previewErrorState,
            previewInlineErrorState,
            previewErrorWithoutEpisodeState,
            previewErrorWithoutPagesState,
            previewSavingState,
            previewRefreshingState,
        )
}
