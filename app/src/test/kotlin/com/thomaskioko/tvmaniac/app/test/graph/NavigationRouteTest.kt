package com.thomaskioko.tvmaniac.app.test.graph

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.castlist.nav.CastListRoute
import com.thomaskioko.tvmaniac.changelog.nav.ChangeLogRoute
import com.thomaskioko.tvmaniac.debug.nav.DebugRoute
import com.thomaskioko.tvmaniac.discover.nav.DiscoverRoot
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetParam
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetRoute
import com.thomaskioko.tvmaniac.genreshows.nav.GenreShowsRoute
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsListType
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsParam
import com.thomaskioko.tvmaniac.moreshows.nav.MoreShowsRoute
import com.thomaskioko.tvmaniac.moreshows.nav.UpcomingMonthRoute
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsRoot
import com.thomaskioko.tvmaniac.navigation.NavRoot
import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.profile.nav.ProfileRoot
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import com.thomaskioko.tvmaniac.search.nav.SearchRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.sectionbrowse.nav.SectionBrowseRoute
import com.thomaskioko.tvmaniac.sectionbrowse.nav.model.BrowseSection
import com.thomaskioko.tvmaniac.settings.nav.SettingsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.trailers.nav.TrailersRoute
import com.thomaskioko.tvmaniac.whatsnew.nav.WhatsNewRoute
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlin.test.Test

internal class NavigationRouteTest : BaseAppFlowTest() {

    @Test
    fun `should resolve a NavDestination for every NavRoute subtype`() = runAppFlowTest {
        // 1. Enumerate all routable subtypes (including overlay routes such as EpisodeSheetRoute)
        val routes: List<NavRoute> = listOf(
            SettingsRoute,
            SearchRoute,
            DebugRoute,
            TrailersRoute(showId = 1L),
            ShowDetailsRoute(param = ShowDetailsParam(showId = 1L)),
            SeasonDetailsRoute(
                param = SeasonDetailsUiParam(showId = 1L, seasonId = 1L, seasonNumber = 1L),
            ),
            MoreShowsRoute(categoryId = 1L),
            UpcomingMonthRoute(isoMonth = "2027-01"),
            SectionBrowseRoute(section = BrowseSection.TRENDING),
            GenreShowsRoute(GenreShowsParam(slug = "drama", name = "Drama", category = GenreShowsListType.POPULAR)),
            EpisodeSheetRoute(EpisodeSheetParam(episodeId = 1L)),
            CastListRoute(showId = 1L),
            PersonSheetRoute(personId = 1L, showId = 1L),
            MarkConfirmationRoute(MarkConfirmationParam(kind = MarkConfirmationKind.SEASON, showId = 1L, seasonNumber = 1L)),
            EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = 1L)),
            WhatsNewRoute,
            ChangeLogRoute,
        )

        val destinations = activityGraph.navDestinations
        destinations.shouldNotBeEmpty()

        // 2. Verify each route has a corresponding destination binding in the graph
        routes.forEach { route ->
            destinations.firstOrNull { it.matches(route) }.shouldNotBeNull()
        }
    }

    @Test
    fun `should resolve a NavDestination TabRoot for every NavRoot subtype`() = runAppFlowTest {
        // 1. Enumerate all tab roots
        val roots: List<NavRoot> = listOf(
            DiscoverRoot,
            ProgressRoot,
            MyShowsRoot,
            ProfileRoot,
        )

        val destinations = activityGraph.navDestinations
        destinations.shouldNotBeEmpty()

        // 2. Verify each tab root has a matching TabRoot destination in the activity graph
        roots.forEach { root ->
            destinations.firstOrNull { it.matches(root) }.shouldNotBeNull()
        }
    }

    @Test
    fun `should expose a NavRouteBinding for every routable NavRoute including overlays`() = runAppFlowTest {
        // 1. Enumerate routable classes (for serialization verification)
        val routableTypes = listOf(
            SettingsRoute::class,
            SearchRoute::class,
            DebugRoute::class,
            TrailersRoute::class,
            ShowDetailsRoute::class,
            SeasonDetailsRoute::class,
            MoreShowsRoute::class,
            UpcomingMonthRoute::class,
            SectionBrowseRoute::class,
            GenreShowsRoute::class,
            EpisodeSheetRoute::class,
            CastListRoute::class,
            PersonSheetRoute::class,
            MarkConfirmationRoute::class,
            EpisodeDetailsRoute::class,
            WhatsNewRoute::class,
            ChangeLogRoute::class,
        )

        val bindings = activityGraph.navRouteBindings
        bindings.shouldNotBeEmpty()

        // 2. Verify each class has a registered serializer binding (required for Decompose state restoration)
        routableTypes.forEach { kClass ->
            bindings.firstOrNull { it.kClass == kClass }.shouldNotBeNull()
        }
    }

    @Test
    fun `should resolve every codegen-generated graph extension factory`() = runAppFlowTest {
        // Verify factory chain: TestAppComponent -> ActivityGraph -> HomeChildGraph
        val homeGraph = activityGraph.homeChildGraphFactory
            .createHomeGraph(componentContext)
        homeGraph.homePresenter.shouldNotBeNull()

        // Verify Discover Tab graph (now contributed at ActivityScope by codegen)
        val discoverTabGraph = activityGraph.discoverShowsTabGraphFactory
            .createDiscoverShowsTabGraph(componentContext)
        discoverTabGraph.discoverShowsPresenter.shouldNotBeNull()

        // Verify Show Details graph (assisted factory)
        val showDetailsGraph = activityGraph.showDetailsScreenGraphFactory
            .createShowDetailsGraph(componentContext)
        showDetailsGraph.showDetailsFactory
            .create(ShowDetailsParam(showId = 1L))
            .shouldNotBeNull()
    }
}
