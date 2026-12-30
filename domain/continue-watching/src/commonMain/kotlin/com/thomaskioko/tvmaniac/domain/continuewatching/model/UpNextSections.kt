package com.thomaskioko.tvmaniac.domain.continuewatching.model

public data class UpNextSections(
    val watchNext: List<UpNextEpisodeInfo>,
    val stale: List<UpNextEpisodeInfo>,
    val query: String = "",
) {
    public fun filterByQuery(query: String): UpNextSections {
        if (query.isBlank()) return this
        return copy(
            watchNext = watchNext.filter { it.showName.contains(query, ignoreCase = true) },
            stale = stale.filter { it.showName.contains(query, ignoreCase = true) },
            query = query,
        )
    }
}

public data class UpNextEpisodeInfo(
    val showId: Long,
    val showName: String,
    val showPoster: String?,
    val showYear: String?,
    val episodeId: Long,
    val episodeTitle: String,
    val episodeNumberFormatted: String,
    val seasonId: Long,
    val seasonNumber: Long,
    val episodeNumber: Long,
    val formattedRuntime: String?,
    val stillImage: String?,
    val overview: String,
    val firstAired: Long?,
    val remainingEpisodes: Int,
    val watchedCount: Long,
    val totalCount: Long,
    val lastWatchedAt: Long?,
    val badge: EpisodeBadge = EpisodeBadge.NONE,
)
