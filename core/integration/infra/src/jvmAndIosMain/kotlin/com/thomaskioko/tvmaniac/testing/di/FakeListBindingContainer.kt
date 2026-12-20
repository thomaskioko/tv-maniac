package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.lists.api.ListRepository
import com.thomaskioko.tvmaniac.lists.implementation.DefaultListRepository
import com.thomaskioko.tvmaniac.lists.testing.FakeListRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [DefaultListRepository::class],
)
public object FakeListBindingContainer {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideFakeListRepository(): FakeListRepository = FakeListRepository()

    @Provides
    public fun provideListRepository(fake: FakeListRepository): ListRepository = fake
}
