package com.thomaskioko.tvmaniac.testing.di

import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.core.base.MainCoroutineScope
import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.tasks.api.WorkerFactory
import com.thomaskioko.tvmaniac.data.user.api.UserRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.lists.api.ListRepository
import com.thomaskioko.tvmaniac.locale.api.LocaleProvider
import com.thomaskioko.tvmaniac.navigation.NavDestination
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.oauth.api.AuthStateHolder
import com.thomaskioko.tvmaniac.oauth.api.OAuthLauncher
import com.thomaskioko.tvmaniac.oauth.api.OAuthRepository
import com.thomaskioko.tvmaniac.presenter.home.di.HomeChildGraph
import com.thomaskioko.tvmaniac.presenter.root.RootPresenter
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionManager
import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.api.TraktActivityRepository
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.testing.fixture.FakeLiquidGlassAvailability
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import kotlinx.coroutines.CoroutineScope

@DependencyGraph(AppScope::class)
public interface TestGraph {
    public val datastoreRepository: DatastoreRepository
    public val oAuthLauncher: OAuthLauncher
    public val localeProvider: LocaleProvider
    public val listRepository: ListRepository
    public val activitySyncRepository: ActivitySyncRepository
    public val traktActivityRepository: TraktActivityRepository
    public val userRepository: UserRepository
    public val authStateHolder: AuthStateHolder
    public val navigator: Navigator
    public val rootPresenterFactory: RootPresenter.Factory
    public val navDestinations: Set<NavDestination<*>>
    public val homeChildGraphFactory: HomeChildGraph.Factory
    public val testActivityGraphFactory: TestActivityGraph.Factory
    public val syncObserver: SyncObserver
    public val workerFactory: WorkerFactory
    public val featureFlags: Set<FeatureFlag<Boolean>>
    public val subscriptionManager: SubscriptionManager
    public val fakeInternetConnectionChecker: FakeInternetConnectionChecker
    public val oAuthRepository: OAuthRepository
    public val fakeTraktAuthRepository: FakeTraktAuthRepository
    public val fakeLiquidGlassAvailability: FakeLiquidGlassAvailability

    @IoCoroutineScope
    public val ioCoroutineScope: CoroutineScope

    @MainCoroutineScope
    public val mainCoroutineScope: CoroutineScope

    @DependencyGraph.Factory
    public fun interface Factory {
        public fun create(): TestGraph
    }
}
