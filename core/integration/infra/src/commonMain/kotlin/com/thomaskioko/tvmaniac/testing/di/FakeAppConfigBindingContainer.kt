package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.appconfig.DefaultSimklConfig
import com.thomaskioko.tvmaniac.appconfig.DefaultTmdbConfig
import com.thomaskioko.tvmaniac.appconfig.DefaultTraktConfig
import com.thomaskioko.tvmaniac.appconfig.DefaultWhatsNewConfig
import com.thomaskioko.tvmaniac.appconfig.SimklConfig
import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import com.thomaskioko.tvmaniac.tmdb.api.TmdbConfig
import com.thomaskioko.tvmaniac.trakt.api.TraktConfig
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [
        DefaultTmdbConfig::class,
        DefaultTraktConfig::class,
        DefaultSimklConfig::class,
        DefaultWhatsNewConfig::class,
    ],
)
public object FakeAppConfigBindingContainer {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideTmdbConfig(): TmdbConfig = object : TmdbConfig {
        override val accessToken: String = "fake-tmdb-access-token"
    }

    @Provides
    @SingleIn(AppScope::class)
    public fun provideTraktConfig(): TraktConfig = object : TraktConfig {
        override val clientId: String = "fake-trakt-client-id"
        override val clientSecret: String = "fake-trakt-client-secret"
        override val redirectUri: String = "tvmaniac://auth/trakt"
    }

    @Provides
    @SingleIn(AppScope::class)
    public fun provideSimklConfig(): SimklConfig = object : SimklConfig {
        override val clientId: String = "fake-simkl-client-id"
        override val clientSecret: String = "fake-simkl-client-secret"
        override val redirectUri: String = "tvmaniac://auth/simkl"
    }

    @Provides
    @SingleIn(AppScope::class)
    public fun provideFakeWhatsNewConfig(): FakeWhatsNewConfig = FakeWhatsNewConfig()

    @Provides
    public fun provideWhatsNewConfig(fake: FakeWhatsNewConfig): WhatsNewConfig = fake
}
