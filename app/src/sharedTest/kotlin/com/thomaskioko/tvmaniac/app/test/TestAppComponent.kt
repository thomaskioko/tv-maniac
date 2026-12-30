package com.thomaskioko.tvmaniac.app.test

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.thomaskioko.tvmaniac.core.base.AppInitializers
import com.thomaskioko.tvmaniac.core.base.AppPreferencesDataStore
import com.thomaskioko.tvmaniac.core.base.IsDebugBuild
import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.featureflags.testing.FakeFeatureFlagsRemoteConfig
import com.thomaskioko.tvmaniac.oauth.api.AuthStateHolder
import com.thomaskioko.tvmaniac.oauth.testing.FakeOAuthLauncher
import com.thomaskioko.tvmaniac.testing.di.FakeWhatsNewConfig
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph(AppScope::class)
interface TestAppComponent {

    val traktAuthRepository: FakeTraktAuthRepository
    val oAuthLauncher: FakeOAuthLauncher
    val authStateHolder: AuthStateHolder
    val featureFlagsRemoteConfig: FakeFeatureFlagsRemoteConfig
    val dateTimeProvider: DateTimeProvider
    val logger: Logger
    val internetConnectionChecker: FakeInternetConnectionChecker
    val fakeWhatsNewConfig: FakeWhatsNewConfig
    val initializers: AppInitializers

    @AppPreferencesDataStore
    val dataStore: DataStore<Preferences>

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides application: Application,
            @Provides @IsDebugBuild isDebug: Boolean,
        ): TestAppComponent
    }
}
