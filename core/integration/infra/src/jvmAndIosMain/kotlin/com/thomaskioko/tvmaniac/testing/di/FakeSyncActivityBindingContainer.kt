package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.api.TraktActivityRepository
import com.thomaskioko.tvmaniac.syncactivity.implementation.DefaultActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.implementation.DefaultTraktActivityRepository
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeTraktActivityRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [DefaultActivitySyncRepository::class, DefaultTraktActivityRepository::class],
)
public object FakeSyncActivityBindingContainer {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideFakeActivitySyncRepository(): FakeActivitySyncRepository = FakeActivitySyncRepository()

    @Provides
    public fun provideActivitySyncRepository(fake: FakeActivitySyncRepository): ActivitySyncRepository = fake

    @Provides
    @SingleIn(AppScope::class)
    public fun provideFakeTraktActivityRepository(): FakeTraktActivityRepository = FakeTraktActivityRepository()

    @Provides
    public fun provideTraktActivityRepository(fake: FakeTraktActivityRepository): TraktActivityRepository = fake
}
