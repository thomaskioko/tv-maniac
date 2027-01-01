package com.thomaskioko.tvmaniac.episodedetails.presenter

import com.thomaskioko.tvmaniac.core.view.UiMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class EpisodeDetailsState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val message: UiMessage? = null,
    val loadError: String? = null,
    val showName: String = "",
    val selectedEpisodeId: Long = 0,
    val episodes: ImmutableList<EpisodePageModel> = persistentListOf(),
    val episode: EpisodeInfoModel? = null,
    val watchHistory: ImmutableList<WatchModel> = persistentListOf(),
    val canWatchAgain: Boolean = false,
    val cast: ImmutableList<EpisodeCreditModel> = persistentListOf(),
    val crew: ImmutableList<EpisodeCreditModel> = persistentListOf(),
    val seasonLink: String = "",
    val adjacentSeason: AdjacentSeasonModel? = null,
    val picker: EpisodePickerState? = null,
    val removeWatchConfirmation: RemoveWatchConfirmation? = null,
    val labels: EpisodeDetailsLabels = EpisodeDetailsLabels(),
)

public data class EpisodePageModel(
    val id: Long,
    val imageUrl: String?,
    val info: EpisodeInfoModel? = null,
)

public data class EpisodeInfoModel(
    val code: String,
    val title: String,
    val rating: Double?,
    val votes: String?,
    val airDate: String?,
    val runtime: String?,
    val overview: String?,
    val isWatched: Boolean,
    val toggleLabel: String,
    val userRating: Int?,
    val isUpdating: Boolean,
)

public data class WatchModel(
    val id: String,
    val label: String,
    val date: String,
    val canChangeDate: Boolean,
)

public data class EpisodeCreditModel(
    val id: Long,
    val name: String,
    val role: String,
    val profileUrl: String?,
)

public data class AdjacentSeasonModel(
    val label: String,
    val episodeId: Long,
)

public data class EpisodePickerState(
    val seasons: ImmutableList<PickerSeasonModel>,
    val isChoosingSeason: Boolean,
    val style: EpisodePickerStyle,
    val episodes: ImmutableList<PickerEpisodeModel>,
    val isLoading: Boolean,
    val error: String?,
)

public data class PickerSeasonModel(
    val seasonNumber: Long,
    val title: String,
    val episodeCount: String,
    val isSelected: Boolean,
)

public data class PickerEpisodeModel(
    val id: Long,
    val number: Long,
    val label: String,
    val title: String,
    val imageUrl: String?,
    val isCurrent: Boolean,
)

public enum class EpisodePickerStyle {
    NUMBERS,
    IMAGES,
}

public data class RemoveWatchConfirmation(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val dismissLabel: String,
)

public data class EpisodeDetailsLabels(
    val back: String = "",
    val refreshing: String = "",
    val rate: String = "",
    val watchHistory: String = "",
    val watchAgain: String = "",
    val changeDate: String = "",
    val removeFromHistory: String = "",
    val more: String = "",
    val about: String = "",
    val cast: String = "",
    val crew: String = "",
    val retry: String = "",
    val previousEpisode: String = "",
    val nextEpisode: String = "",
    val goToEpisode: String = "",
    val chooseSeason: String = "",
    val numbers: String = "",
    val images: String = "",
    val close: String = "",
    val seasonUnaired: String = "",
    val watched: String = "",
)
