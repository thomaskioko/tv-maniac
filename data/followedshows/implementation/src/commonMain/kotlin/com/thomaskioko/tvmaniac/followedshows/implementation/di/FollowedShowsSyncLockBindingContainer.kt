package com.thomaskioko.tvmaniac.followedshows.implementation.di

import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsSyncLock
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.sync.Mutex

@BindingContainer
@ContributesTo(AppScope::class)
public object FollowedShowsSyncLockBindingContainer {

    @Provides
    @FollowedShowsSyncLock
    @SingleIn(AppScope::class)
    public fun provideFollowedShowsSyncLock(): Mutex = Mutex()
}
