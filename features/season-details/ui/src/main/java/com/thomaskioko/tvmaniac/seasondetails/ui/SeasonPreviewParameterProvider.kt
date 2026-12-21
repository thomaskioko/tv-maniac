package com.thomaskioko.tvmaniac.seasondetails.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.seasondetails.presenter.SeasonDetailsModel
import com.thomaskioko.tvmaniac.seasondetails.presenter.model.EpisodeDetailsModel
import com.thomaskioko.tvmaniac.seasondetails.presenter.model.SeasonImagesModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

internal val episodeDetailsModel = EpisodeDetailsModel(
    id = 2534997,
    episodeNumberTitle = "E01 • Glorious Purpose",
    overview = "After stealing the Tesseract in Avengers: Endgame, Loki lands before the Time Variance Authority.",
    voteCount = 42,
    runtime = 21,
    seasonId = 4654,
    imageUrl = "",
    episodeNumber = 1,
    episodeTitle = "Glorious Purpose",
    seasonEpisodeNumber = "S01 | E01",
    seasonNumber = 1,
    isWatched = false,
    daysUntilAir = null,
    hasAired = true,
    hasPreviousUnwatched = false,
)

internal val seasonDetailsLoaded = SeasonDetailsModel(
    seasonId = 1324,
    seasonName = "Specials",
    episodeCount = 8,
    watchProgress = 0.4f,
    imageUrl = null,
    episodeDetailsList = List(8) { index ->
        episodeDetailsModel.copy(
            id = episodeDetailsModel.id + index,
        )
    }.toPersistentList(),
    seasonImages = persistentListOf(
        SeasonImagesModel(
            id = 1L,
            imageUrl = null,
        ),
        SeasonImagesModel(
            id = 2L,
            imageUrl = null,
        ),
    ),
    seasonOverview = "After stealing the Tesseract in Avengers: Endgame, Loki lands before the " +
        "Time Variance Authority.",
    isSeasonWatched = false,
    seasonCast = persistentListOf(),
)

internal val seasonDetailsRated = seasonDetailsLoaded.copy(userRating = 8)

internal val seasonDetailsEpisodesError = seasonDetailsLoaded.copy(
    watchProgress = 0f,
    episodeDetailsList = persistentListOf(),
    message = UiMessage(
        message = "Couldn't load the season. You're offline.",
        sourceId = SeasonDetailsModel.LOAD_SEASON_SOURCE,
    ),
)

internal class SeasonPreviewParameterProvider : PreviewParameterProvider<SeasonDetailsModel> {
    override val values: Sequence<SeasonDetailsModel>
        get() {
            return sequenceOf(
                seasonDetailsLoaded,
                seasonDetailsRated,
                seasonDetailsEpisodesError,
                seasonDetailsLoaded.copy(message = UiMessage("Couldn't load the season. TMDB no longer has this item.")),
            )
        }
}
