package com.thomaskioko.tvmaniac.episodetracking.testing

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.library.LibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvents
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingFactory
import com.thomaskioko.tvmaniac.episodetracking.presenter.EpisodeTrackingPresenter
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory

public fun testEpisodeTrackingFactory(
    navigator: Navigator,
    episodeRepository: EpisodeRepository,
    datastoreRepository: DatastoreRepository,
    ratingsRepository: RatingsRepository,
    subscriptionManager: SubscriptionManager,
    followedShowsRepository: FollowedShowsRepository,
    libraryRepository: LibraryRepository,
    appScopeLauncher: AppScopeLauncher,
    localizer: Localizer,
    errorToStringMapper: ErrorToStringMapper,
    logger: Logger,
    episodeMarkEvents: EpisodeMarkEvents = DefaultEpisodeMarkEvents(),
): EpisodeTrackingFactory = EpisodeTrackingFactory { componentContext, uiMessageManager ->
    createGraphFactory<EpisodeTrackingTestGraph.Factory>()
        .create(
            componentContext = componentContext,
            navigator = navigator,
            episodeRepository = episodeRepository,
            datastoreRepository = datastoreRepository,
            ratingsRepository = ratingsRepository,
            subscriptionManager = subscriptionManager,
            followedShowsRepository = followedShowsRepository,
            libraryRepository = libraryRepository,
            appScopeLauncher = appScopeLauncher,
            localizer = localizer,
            errorToStringMapper = errorToStringMapper,
            logger = logger,
            episodeMarkEvents = episodeMarkEvents,
        )
        .presenterFactory
        .create(uiMessageManager)
}

@SingleIn(AppScope::class)
@DependencyGraph
internal interface EpisodeTrackingTestGraph {
    val presenterFactory: EpisodeTrackingPresenter.Factory

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides componentContext: ComponentContext,
            @Provides navigator: Navigator,
            @Provides episodeRepository: EpisodeRepository,
            @Provides datastoreRepository: DatastoreRepository,
            @Provides ratingsRepository: RatingsRepository,
            @Provides subscriptionManager: SubscriptionManager,
            @Provides followedShowsRepository: FollowedShowsRepository,
            @Provides libraryRepository: LibraryRepository,
            @Provides appScopeLauncher: AppScopeLauncher,
            @Provides localizer: Localizer,
            @Provides errorToStringMapper: ErrorToStringMapper,
            @Provides logger: Logger,
            @Provides episodeMarkEvents: EpisodeMarkEvents,
        ): EpisodeTrackingTestGraph
    }
}
