package com.thomaskioko.tvmaniac.testing.di

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.appconfig.AppMetadata
import com.thomaskioko.tvmaniac.appconfig.DefaultWhatsNewConfig
import com.thomaskioko.tvmaniac.appconfig.Platform
import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import com.thomaskioko.tvmaniac.core.base.ComputationCoroutineScope
import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.core.base.IsDebugBuild
import com.thomaskioko.tvmaniac.core.base.MainCoroutineScope
import com.thomaskioko.tvmaniac.core.base.SimklApi
import com.thomaskioko.tvmaniac.core.base.TmdbApi
import com.thomaskioko.tvmaniac.core.base.TraktApi
import com.thomaskioko.tvmaniac.core.base.di.BaseBindingContainer
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.CrashReporter
import com.thomaskioko.tvmaniac.discover.nav.DiscoverRoot
import com.thomaskioko.tvmaniac.domain.episode.PendingUploadsWorker
import com.thomaskioko.tvmaniac.domain.library.LibrarySyncWorker
import com.thomaskioko.tvmaniac.domain.notifications.EpisodeNotificationWorker
import com.thomaskioko.tvmaniac.home.nav.HomeTabsFactory
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsRoot
import com.thomaskioko.tvmaniac.navigation.BaseRouteSerializer
import com.thomaskioko.tvmaniac.navigation.DefaultBaseRouteSerializer
import com.thomaskioko.tvmaniac.navigation.DefaultNavRootSerializer
import com.thomaskioko.tvmaniac.navigation.DefaultNavRouteSerializer
import com.thomaskioko.tvmaniac.navigation.DefaultNavigator
import com.thomaskioko.tvmaniac.navigation.NavDestination
import com.thomaskioko.tvmaniac.navigation.NavRoot
import com.thomaskioko.tvmaniac.navigation.NavRootBinding
import com.thomaskioko.tvmaniac.navigation.NavRootSerializer
import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.NavRouteBinding
import com.thomaskioko.tvmaniac.navigation.NavRouteSerializer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.OverlayRoute
import com.thomaskioko.tvmaniac.navigation.RootChild
import com.thomaskioko.tvmaniac.navigation.ScreenDestination
import com.thomaskioko.tvmaniac.onboarding.nav.OnboardingFactory
import com.thomaskioko.tvmaniac.onboarding.presenter.di.OnboardingChildGraph
import com.thomaskioko.tvmaniac.presenter.home.di.HomeChildGraph
import com.thomaskioko.tvmaniac.presenter.root.DefaultRootPresenter
import com.thomaskioko.tvmaniac.presenter.root.RootPresenter
import com.thomaskioko.tvmaniac.profile.nav.ProfileRoot
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.traktauth.implementation.TokenRefreshWorker
import com.thomaskioko.tvmaniac.util.api.AppUtils
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ElementsIntoSet
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.Serializable

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [
        BaseBindingContainer::class,
        DefaultWhatsNewConfig::class,
        EpisodeNotificationWorker::class,
        LibrarySyncWorker::class,
        PendingUploadsWorker::class,
        TokenRefreshWorker::class,
    ],
)
public object FakeAppBindingContainer {

    @Serializable
    private data object FakeRoute : NavRoute

    @Provides
    @SingleIn(AppScope::class)
    public fun provideAppCoroutineDispatchers(): AppCoroutineDispatchers = AppCoroutineDispatchers(
        io = Dispatchers.Main.immediate,
        computation = Dispatchers.Main.immediate,
        databaseWrite = Dispatchers.Main.immediate,
        databaseRead = Dispatchers.Main.immediate,
        main = Dispatchers.Main.immediate,
    )

    @Provides
    @IoCoroutineScope
    @SingleIn(AppScope::class)
    public fun provideIoCoroutineScope(dispatchers: AppCoroutineDispatchers): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatchers.io)

    @Provides
    @MainCoroutineScope
    @SingleIn(AppScope::class)
    public fun provideMainCoroutineScope(dispatchers: AppCoroutineDispatchers): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatchers.main)

    @Provides
    @ComputationCoroutineScope
    @SingleIn(AppScope::class)
    public fun provideComputationCoroutineScope(dispatchers: AppCoroutineDispatchers): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatchers.computation)

    @Provides
    public fun provideCoroutineScope(@MainCoroutineScope scope: CoroutineScope): CoroutineScope =
        scope

    @Provides
    @SingleIn(AppScope::class)
    public fun provideAppMetadata(): AppMetadata =
        AppMetadata(
            versionName = "0.0.1",
            versionCode = 1,
            packageName = "com.thomaskioko.tvmaniac.test",
            platform = Platform.ANDROID,
        )

    @Provides
    @SingleIn(AppScope::class)
    public fun provideFakeWhatsNewConfig(): FakeWhatsNewConfig = FakeWhatsNewConfig()

    @Provides
    public fun provideWhatsNewConfig(fake: FakeWhatsNewConfig): WhatsNewConfig = fake

    @Provides
    @IsDebugBuild
    public fun provideIsDebugBuild(): Boolean = true

    @Provides
    @SingleIn(AppScope::class)
    @SimklApi
    public fun provideSimklHttpClientEngine(): io.ktor.client.engine.HttpClientEngine =
        MockEngine { request -> MockEngineHandler.handler.handle(this, request) }

    @Provides
    @SingleIn(AppScope::class)
    @TmdbApi
    public fun provideTmdbHttpClientEngine(): io.ktor.client.engine.HttpClientEngine =
        MockEngine { request -> MockEngineHandler.handler.handle(this, request) }

    @Provides
    @SingleIn(AppScope::class)
    @TraktApi
    public fun provideTraktHttpClientEngine(): io.ktor.client.engine.HttpClientEngine =
        MockEngine { request -> MockEngineHandler.handler.handle(this, request) }

    @Provides
    public fun provideAppUtils(): AppUtils = object : AppUtils {
        override fun isYoutubePlayerInstalled(): Flow<Boolean> =
            flowOf(false)
    }

    @Provides
    @ElementsIntoSet
    @SingleIn(AppScope::class)
    public fun provideNavDestinations(): Set<NavDestination<*>> = setOf(
        NavDestination.Screen(
            routeClass = NavRoute::class,
        ) { _: NavRoute, _: ComponentContext -> object : RootChild {} },
        NavDestination.Overlay(
            routeClass = OverlayRoute::class,
        ) { _: NavRoute, _: ComponentContext -> ScreenDestination(Unit) },
        NavDestination.TabRoot(
            routeClass = DiscoverRoot::class,
        ) { _: DiscoverRoot, _: ComponentContext -> object : RootChild {} },
        NavDestination.TabRoot(
            routeClass = ProfileRoot::class,
        ) { _: ProfileRoot, _: ComponentContext -> object : RootChild {} },
        NavDestination.TabRoot(
            routeClass = ProgressRoot::class,
        ) { _: ProgressRoot, _: ComponentContext -> object : RootChild {} },
        NavDestination.TabRoot(
            routeClass = MyShowsRoot::class,
        ) { _: MyShowsRoot, _: ComponentContext -> object : RootChild {} },
    )

    @Provides
    @ElementsIntoSet
    @SingleIn(AppScope::class)
    public fun provideNavRouteBindings(): Set<NavRouteBinding<*>> = setOf(
        NavRouteBinding(FakeRoute::class, FakeRoute.serializer()),
    )

    @Provides
    @SingleIn(AppScope::class)
    public fun provideNavRouteSerializer(
        bindings: Set<NavRouteBinding<*>>,
    ): NavRouteSerializer = DefaultNavRouteSerializer(bindings)

    @Provides
    @ElementsIntoSet
    @SingleIn(AppScope::class)
    public fun provideNavRoots(): Set<NavRoot> = setOf(
        DiscoverRoot,
        ProfileRoot,
        ProgressRoot,
        MyShowsRoot,
    )

    @Provides
    @ElementsIntoSet
    @SingleIn(AppScope::class)
    public fun provideNavRootBindings(): Set<NavRootBinding<*>> = setOf(
        NavRootBinding(
            DiscoverRoot::class,
            DiscoverRoot.serializer(),
        ),
        NavRootBinding(
            ProfileRoot::class,
            ProfileRoot.serializer(),
        ),
        NavRootBinding(
            ProgressRoot::class,
            ProgressRoot.serializer(),
        ),
        NavRootBinding(
            MyShowsRoot::class,
            MyShowsRoot.serializer(),
        ),
    )

    @Provides
    @SingleIn(AppScope::class)
    public fun provideNavRootSerializer(
        bindings: Set<NavRootBinding<*>>,
    ): NavRootSerializer = DefaultNavRootSerializer(bindings)

    @Provides
    @SingleIn(AppScope::class)
    public fun provideBaseRouteSerializer(
        routeBindings: Set<NavRouteBinding<*>>,
        rootBindings: Set<NavRootBinding<*>>,
        navRoots: Set<NavRoot>,
    ): BaseRouteSerializer = DefaultBaseRouteSerializer(routeBindings, rootBindings, navRoots)

    @Provides
    @SingleIn(AppScope::class)
    public fun provideRootNavigator(
        navRouteSerializer: NavRouteSerializer,
        navRootSerializer: NavRootSerializer,
        baseRouteSerializer: BaseRouteSerializer,
        navRoots: Set<NavRoot>,
        crashReporter: CrashReporter,
    ): Navigator = DefaultNavigator(
        navRouteSerializer = navRouteSerializer,
        navRootSerializer = navRootSerializer,
        baseRouteSerializer = baseRouteSerializer,
        navRoots = navRoots,
        crashReporter = crashReporter,
    )

    @Provides
    public fun provideHomeTabsFactory(
        graphFactory: HomeChildGraph.Factory,
    ): HomeTabsFactory = HomeTabsFactory { componentContext ->
        graphFactory.createHomeGraph(componentContext).homePresenter
    }

    @Provides
    public fun provideOnboardingFactory(
        activityGraphFactory: TestActivityGraph.Factory,
    ): OnboardingFactory = OnboardingFactory { componentContext ->
        val graphFactory = activityGraphFactory.createGraph(componentContext) as OnboardingChildGraph.Factory
        graphFactory.createOnboardingGraph(componentContext).onboardingPresenter
    }

    @Provides
    public fun provideRootPresenterFactory(
        factory: DefaultRootPresenter.Factory,
    ): RootPresenter.Factory = object : RootPresenter.Factory {
        override fun invoke(
            componentContext: ComponentContext,
        ): RootPresenter = factory.create(componentContext)
    }
}
