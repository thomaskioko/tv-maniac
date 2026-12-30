package com.thomaskioko.tvmaniac.domain.episode

import kotlinx.coroutines.flow.SharedFlow

public sealed interface EpisodeMarkEvent {
    public val showId: Long
    public val episodeId: Long

    public data class Marked(
        override val showId: Long,
        override val episodeId: Long,
    ) : EpisodeMarkEvent

    public data class Saved(
        override val showId: Long,
        override val episodeId: Long,
    ) : EpisodeMarkEvent

    public data class Failed(
        override val showId: Long,
        override val episodeId: Long,
    ) : EpisodeMarkEvent
}

public interface EpisodeMarkEvents {
    public val events: SharedFlow<EpisodeMarkEvent>
    public val unstoredEpisodeIds: List<Long>

    public fun emit(event: EpisodeMarkEvent)
}

internal suspend fun EpisodeMarkEvents.trackMark(showId: Long, episodeId: Long, save: suspend (onStored: () -> Unit) -> Unit) {
    emit(EpisodeMarkEvent.Marked(showId = showId, episodeId = episodeId))
    var isSaved = false
    val onStored = {
        if (!isSaved) emit(EpisodeMarkEvent.Saved(showId = showId, episodeId = episodeId))
        isSaved = true
    }
    try {
        save(onStored)
    } finally {
        if (!isSaved) emit(EpisodeMarkEvent.Failed(showId = showId, episodeId = episodeId))
    }
}
