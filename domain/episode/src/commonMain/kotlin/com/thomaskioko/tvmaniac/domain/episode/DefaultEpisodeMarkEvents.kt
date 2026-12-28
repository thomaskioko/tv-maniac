package com.thomaskioko.tvmaniac.domain.episode

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

private const val BUFFER_CAPACITY = 16

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultEpisodeMarkEvents : EpisodeMarkEvents {
    private val mutableEvents = MutableSharedFlow<EpisodeMarkEvent>(
        extraBufferCapacity = BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    override val events: SharedFlow<EpisodeMarkEvent> = mutableEvents.asSharedFlow()

    override fun emit(event: EpisodeMarkEvent) {
        mutableEvents.tryEmit(event)
    }
}
