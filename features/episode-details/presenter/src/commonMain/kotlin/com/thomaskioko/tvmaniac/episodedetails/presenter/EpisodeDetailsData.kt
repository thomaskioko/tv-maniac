package com.thomaskioko.tvmaniac.episodedetails.presenter

import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.db.ShowSeasons
import com.thomaskioko.tvmaniac.domain.seasondetails.model.SeasonCast
import com.thomaskioko.tvmaniac.episodes.api.model.EpisodeWatch
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasondetails.api.model.EpisodeDetails

private const val PAGES_WITH_INFO = 3

internal data class EpisodeData(
    val episode: EpisodeById,
    val history: List<EpisodeWatch>,
    val credits: List<EpisodeCredit>,
    val userRating: Int?,
    val season: SeasonData,
) {
    public val isWatched: Boolean get() = episode.is_watched == 1L

    public fun adjacentSeason(): AdjacentSeason? {
        val index = season.episodes.indexOfFirst { it.id == episode.episode_id.id }
        if (index == -1) return null

        val next = season.showSeasons.firstOrNull { it.season_number > episode.season_number }
        val previous = season.showSeasons.lastOrNull { it.season_number < episode.season_number }

        return when {
            index == season.episodes.lastIndex && next != null -> AdjacentSeason(param = next.toParam(), isNext = true)
            index == 0 && previous != null -> AdjacentSeason(param = previous.toParam(), isNext = false)
            else -> null
        }
    }
}

internal data class SeasonData(
    val param: SeasonDetailsParam,
    val title: String,
    val episodes: List<EpisodeDetails>,
    val cast: List<SeasonCast>,
    val showSeasons: List<ShowSeasons>,
    val userRatings: Map<Long, Int?> = emptyMap(),
) {
    public fun episodesNear(episodeId: Long): List<EpisodeDetails> {
        val index = episodes.indexOfFirst { it.id == episodeId }
        if (index == -1) return emptyList()

        return episodes.subList((index - PAGES_WITH_INFO).coerceAtLeast(0), (index + PAGES_WITH_INFO + 1).coerceAtMost(episodes.size))
    }

    public fun hasEpisodesOf(season: SeasonDetailsParam): Boolean = season.seasonNumber == param.seasonNumber && episodes.isNotEmpty()

    public fun seasonParam(number: Long): SeasonDetailsParam? =
        if (number == param.seasonNumber) param else showSeasons.firstOrNull { it.season_number == number }?.toParam()
}

private fun ShowSeasons.toParam() = SeasonDetailsParam(showId = show_id.id, seasonId = season_id.id, seasonNumber = season_number)

internal data class AdjacentSeason(
    val param: SeasonDetailsParam,
    val isNext: Boolean,
)

internal data class AdjacentEpisode(
    val season: AdjacentSeason,
    val episodeId: Long,
)

internal data class SeasonError(
    val season: SeasonDetailsParam,
    val message: String,
)

internal data class EpisodeDetailsFlags(
    val failedEpisodeId: Long? = null,
    val seasonError: SeasonError? = null,
    val isRemoveRequested: Boolean = false,
)

internal data class PickerSelection(
    val season: SeasonDetailsParam? = null,
    val isChoosingSeason: Boolean = false,
    val style: EpisodePickerStyle = EpisodePickerStyle.NUMBERS,
)

internal data class PickerSeason(
    val param: SeasonDetailsParam,
    val episodes: List<EpisodeDetails>,
    val isLoading: Boolean,
    val error: String?,
)

internal data class PickerData(
    val selection: PickerSelection,
    val season: PickerSeason?,
)

internal data class EpisodeDetailsStatus(
    val message: UiMessage?,
    val flags: EpisodeDetailsFlags,
    val isLoading: Boolean,
    val isMultiplePlaysEnabled: Boolean,
    val updatingEpisodeIds: Set<Long>,
)

internal data class EpisodeDetailsSnapshot(
    val selectedEpisodeId: Long,
    val data: EpisodeData?,
    val adjacent: AdjacentEpisode?,
    val status: EpisodeDetailsStatus,
    val picker: PickerData,
)
