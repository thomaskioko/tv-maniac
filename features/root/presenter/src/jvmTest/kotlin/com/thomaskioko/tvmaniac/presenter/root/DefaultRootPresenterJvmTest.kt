package com.thomaskioko.tvmaniac.presenter.root

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.oauth.api.AuthStateHolder
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.testing.di.TestGraph
import com.thomaskioko.tvmaniac.traktauth.testing.FakeTraktAuthRepository
import dev.zacsweers.metro.createGraphFactory

internal class DefaultRootPresenterJvmTest : DefaultRootPresenterTest() {
    private val testComponent: TestGraph by lazy {
        createGraphFactory<TestGraph.Factory>().create()
    }

    override val rootPresenterFactory: RootPresenter.Factory
        get() = testComponent.rootPresenterFactory

    override val datastoreRepository: DatastoreRepository
        get() = testComponent.datastoreRepository

    override val navigator: Navigator
        get() = testComponent.navigator

    override val syncObserver: SyncObserver
        get() = testComponent.syncObserver

    override val internetConnectionChecker: FakeInternetConnectionChecker
        get() = testComponent.fakeInternetConnectionChecker

    override val authStateHolder: AuthStateHolder
        get() = testComponent.authStateHolder

    override val fakeTraktAuthRepository: FakeTraktAuthRepository
        get() = testComponent.fakeTraktAuthRepository

    override val database: TvManiacDatabase
        get() = testComponent.database
}
