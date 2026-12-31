package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.CrashlyticsConfiguration
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.featureflags.RemoteConfigBridge
import com.thomaskioko.tvmaniac.navigation.NavDestination
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.oauth.api.AuthStateHolder
import com.thomaskioko.tvmaniac.oauth.api.OAuthLauncher
import com.thomaskioko.tvmaniac.presenter.home.di.HomeChildGraph
import com.thomaskioko.tvmaniac.presenter.root.RootPresenter
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionManager
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph(AppScope::class)
public interface TestGraph {
    public val datastoreRepository: DatastoreRepository
    public val oAuthLauncher: OAuthLauncher
    public val authStateHolder: AuthStateHolder
    public val navigator: Navigator
    public val database: TvManiacDatabase
    public val rootPresenterFactory: RootPresenter.Factory
    public val navDestinations: Set<NavDestination<*>>
    public val homeChildGraphFactory: HomeChildGraph.Factory
    public val testActivityGraphFactory: TestActivityGraph.Factory
    public val syncObserver: SyncObserver
    public val featureFlags: Set<FeatureFlag<Boolean>>
    public val subscriptionManager: SubscriptionManager
    public val fakeInternetConnectionChecker: FakeInternetConnectionChecker
    public val fakeTraktAuthRepository: FakeTraktAuthRepository
    public val fakeWhatsNewConfig: FakeWhatsNewConfig

    @DependencyGraph.Factory
    public fun interface Factory {
        public fun create(
            @Provides remoteConfigBridge: RemoteConfigBridge,
            @Provides crashlyticsConfiguration: CrashlyticsConfiguration,
        ): TestGraph
    }
}
