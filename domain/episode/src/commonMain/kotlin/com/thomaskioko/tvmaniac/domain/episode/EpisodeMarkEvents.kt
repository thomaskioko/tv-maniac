package com.thomaskioko.tvmaniac.domain.episode

import kotlinx.coroutines.flow.SharedFlow

public sealed interface EpisodeMarkEvent {
    public val showId: Long
    public val episodeId: Long

    public data class Marked(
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

    public fun emit(event: EpisodeMarkEvent)
}

internal suspend fun EpisodeMarkEvents.trackMark(showId: Long, episodeId: Long, save: suspend () -> Unit) {
    emit(EpisodeMarkEvent.Marked(showId = showId, episodeId = episodeId))
    var isSaved = false
    try {
        save()
        isSaved = true
    } finally {
        if (!isSaved) emit(EpisodeMarkEvent.Failed(showId = showId, episodeId = episodeId))
    }
}
