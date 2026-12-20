package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.data.user.api.UserRepository
import com.thomaskioko.tvmaniac.data.user.implementation.DefaultUserRepository
import com.thomaskioko.tvmaniac.data.user.testing.FakeUserRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [DefaultUserRepository::class],
)
public object FakeUserBindingContainer {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideFakeUserRepository(): FakeUserRepository = FakeUserRepository()

    @Provides
    public fun provideUserRepository(fake: FakeUserRepository): UserRepository = fake
}
