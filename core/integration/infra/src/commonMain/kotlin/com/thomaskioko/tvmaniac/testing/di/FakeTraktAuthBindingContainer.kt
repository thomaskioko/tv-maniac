package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.oauth.api.OAuthRepository
import com.thomaskioko.tvmaniac.traktauth.implementation.TraktOAuthRepository
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [TraktOAuthRepository::class],
)
public object FakeTraktAuthBindingContainer {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideFakeTraktAuthRepository(): FakeTraktAuthRepository = FakeTraktAuthRepository()

    @Provides
    public fun provideOAuthRepository(fake: FakeTraktAuthRepository): OAuthRepository = fake
}
