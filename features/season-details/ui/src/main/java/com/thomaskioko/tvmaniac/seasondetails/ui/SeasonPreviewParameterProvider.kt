package com.thomaskioko.tvmaniac.seasondetails.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.tooling.preview.PreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.seasondetails.presenter.SeasonDetailsModel
import com.thomaskioko.tvmaniac.seasondetails.presenter.model.Cast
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
    loadError = "Couldn't load the season. You're offline.",
)

internal val seasonDetailsUnaired = seasonDetailsLoaded.copy(
    seasonName = "Season 04",
    seasonOverview = "",
    watchProgress = 0f,
    episodeCount = 0,
    isUnaired = true,
    seasonImages = persistentListOf(),
    episodeDetailsList = persistentListOf(),
)

internal val seasonDetailsWithCast = seasonDetailsLoaded.copy(
    expandEpisodeItems = true,
    seasonCast = persistentListOf(
        Cast(
            id = 1L,
            name = "Tom Hiddleston",
            characterName = "Loki",
            episodeCount = "6 Episodes",
        ),
        Cast(
            id = 2L,
            name = "Sophia Di Martino",
            characterName = "Sylvie",
            episodeCount = "4 Episodes",
        ),
        Cast(
            id = 3L,
            name = "Owen Wilson",
            characterName = "Mobius M. Mobius",
        ),
    ),
)

internal class TintedPreviewWrapperProvider : PreviewWrapperProvider {
    @Composable
    override fun Wrap(content: @Composable () -> Unit) {
        TvManiacPreviewWrapperProvider().Wrap {
            val colorScheme = MaterialTheme.colorScheme
            MaterialTheme(colorScheme = colorScheme.copy(background = colorScheme.secondaryContainer), content = content)
        }
    }
}

internal class SeasonPreviewParameterProvider : PreviewParameterProvider<SeasonDetailsModel> {
    override val values: Sequence<SeasonDetailsModel>
        get() {
            return sequenceOf(
                seasonDetailsLoaded,
                seasonDetailsRated,
                seasonDetailsEpisodesError,
                seasonDetailsUnaired,
                seasonDetailsWithCast,
                seasonDetailsLoaded.copy(message = UiMessage("Couldn't load the season. TMDB no longer has this item.")),
            )
        }
}
