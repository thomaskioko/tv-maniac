package com.thomaskioko.tvmaniac.ui.upnext.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextEpisodeUiModel
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextSortOrder
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal class UpNextStatePreviewParameterProvider : PreviewParameterProvider<UpNextState> {
    override val values: Sequence<UpNextState> = sequenceOf(
        UpNextState(
            isLoading = true,
            episodes = persistentListOf(),
        ),
        UpNextState(
            isLoading = false,
            episodes = persistentListOf(),
        ),
        UpNextState(
            isLoading = false,
            sortOption = UpNextSortOrder.LAST_WATCHED,
            episodes = previewEpisodes().filter { it.watchedCount > 0 }.toImmutableList(),
            startWatching = previewEpisodes().filter { it.watchedCount == 0L }.toImmutableList(),
        ),
        UpNextState(
            isLoading = false,
            sortOption = UpNextSortOrder.AIR_DATE,
            episodes = previewEpisodes(),
        ),
        UpNextState(
            isLoading = true,
            sortOption = UpNextSortOrder.LAST_WATCHED,
            episodes = previewEpisodes(),
        ),
    )
}

private fun previewEpisodes() = listOf(
    UpNextEpisodeUiModel(
        showId = 1,
        showName = "Breaking Bad",
        showStatus = "Ended",
        showYear = "2008",
        episodeId = 101,
        episodeName = "Ozymandias",
        seasonId = 10,
        seasonNumber = 5,
        episodeNumber = 14,
        runtime = 47,
        overview = "Everyone copes with radically changed circumstances.",
        firstAired = null,
        seasonCount = 5,
        episodeCount = 62,
        watchedCount = 55,
        totalCount = 62,
        formattedEpisodeNumber = "S05E14",
        remainingEpisodes = 7,
        formattedRuntime = "47m",
        imageUrl = null,
    ),
    UpNextEpisodeUiModel(
        showId = 2,
        showName = "Game of Thrones",
        showStatus = "Ended",
        showYear = "2011",
        episodeId = 201,
        episodeName = "The Rains of Castamere",
        seasonId = 20,
        seasonNumber = 3,
        episodeNumber = 9,
        runtime = 52,
        overview = "Robb and Catelyn receive an important dinner invitation.",
        firstAired = null,
        seasonCount = 8,
        episodeCount = 73,
        watchedCount = 20,
        totalCount = 73,
        formattedEpisodeNumber = "S03E09",
        remainingEpisodes = 53,
        formattedRuntime = "52m",
        imageUrl = null,
    ),
    UpNextEpisodeUiModel(
        showId = 3,
        showName = "Stranger Things",
        showStatus = "Returning Series",
        showYear = "2016",
        episodeId = 301,
        episodeName = "Chapter One: The Vanishing of Will Byers",
        seasonId = 30,
        seasonNumber = 1,
        episodeNumber = 1,
        runtime = 50,
        overview = "On his way home from a friend's house, young Will sees something terrifying.",
        firstAired = null,
        seasonCount = 4,
        episodeCount = 34,
        watchedCount = 0,
        totalCount = 34,
        formattedEpisodeNumber = "S01E01",
        remainingEpisodes = 34,
        formattedRuntime = "50m",
        imageUrl = null,
    ),
    UpNextEpisodeUiModel(
        showId = 4,
        showName = "House of the Dragon",
        imageUrl = null,
        showStatus = "Returning Series",
        showYear = "2022",
        episodeId = 401,
        episodeName = "The Heirs of the Dragon",
        seasonId = 40,
        seasonNumber = 2,
        episodeNumber = 5,
        runtime = 67,
        overview = null,
        firstAired = null,
        seasonCount = 2,
        episodeCount = 18,
        watchedCount = 12,
        totalCount = 18,
        formattedEpisodeNumber = "S02E05",
        remainingEpisodes = 6,
        formattedRuntime = "67m",
    ),
).toImmutableList()
