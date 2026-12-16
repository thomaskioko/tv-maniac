package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.locale.api.LocaleProvider
import com.thomaskioko.tvmaniac.locale.implementation.DefaultLocaleProvider
import com.thomaskioko.tvmaniac.locale.testing.FakeLocaleProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [DefaultLocaleProvider::class],
)
public object FakeLocaleBindingContainer {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideFakeLocaleProvider(): FakeLocaleProvider = FakeLocaleProvider()

    @Provides
    public fun provideLocaleProvider(fake: FakeLocaleProvider): LocaleProvider = fake
}
