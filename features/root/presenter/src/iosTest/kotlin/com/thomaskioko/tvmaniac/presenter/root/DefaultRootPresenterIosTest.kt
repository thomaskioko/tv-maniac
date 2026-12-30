package com.thomaskioko.tvmaniac.presenter.root

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashlyticsConfiguration
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.featureflags.testing.FakeRemoteConfigBridge
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.oauth.api.AuthStateHolder
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.testing.di.TestGraph
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import dev.zacsweers.metro.createGraphFactory

internal class DefaultRootPresenterIosTest : DefaultRootPresenterTest() {
    private val testGraph: TestGraph by lazy {
        createGraphFactory<TestGraph.Factory>().create(
            remoteConfigBridge = FakeRemoteConfigBridge(),
            crashlyticsConfiguration = FakeCrashlyticsConfiguration(isConfigured = false),
        )
    }

    override val rootPresenterFactory: RootPresenter.Factory
        get() = testGraph.rootPresenterFactory

    override val datastoreRepository: DatastoreRepository
        get() = testGraph.datastoreRepository

    override val navigator: Navigator
        get() = testGraph.navigator

    override val syncObserver: SyncObserver
        get() = testGraph.syncObserver

    override val internetConnectionChecker: FakeInternetConnectionChecker
        get() = testGraph.fakeInternetConnectionChecker

    override val authStateHolder: AuthStateHolder
        get() = testGraph.authStateHolder

    override val fakeTraktAuthRepository: FakeTraktAuthRepository
        get() = testGraph.fakeTraktAuthRepository

    override val database: TvManiacDatabase
        get() = testGraph.database
}
