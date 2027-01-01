package com.thomaskioko.tvmaniac.app.test.compose.flows.showdetails

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.testing.integration.Endpoints
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import org.junit.Test

internal class ShowDetailsFeaturesFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val pilotEpisodeTraktId = 73640L
    private val secondEpisodeTraktId = 73641L
    private val favoritesListId = 1L
    private val ratedScoreValue = 8
    private val directorName = "Alex Graves"
    private val actorName = "Aaron Paul"
    private val personName = "Jared Harris"
    private val otherShowTmdbId = 1104L
    private val otherShowTitle = "Mad Men"
    private val similarShowTmdbId = 60059L
    private val similarShowTitle = "Better Call Saul"
    private val recommendedShowTitle = "The Americans"

    @Test
    fun givenShowDetails_whenOpened_thenInteractiveSurfacesAreExercised() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()
        scenarios.discover.stubShowDetailsTitle(tmdbId = similarShowTmdbId, title = similarShowTitle)

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .assertTrackButtonDisplayed()
            .clickTrackButton()

        rootRobot
            .dismissNotificationRationale()

        showDetailsRobot
            .assertStopTrackingButtonDisplayed()
            .assertContinueTrackingSectionDisplayed()
            .clickContinueTrackingMarkWatched(pilotEpisodeTraktId)
            // Navigate to season details and back
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()
            .clickBackButton()

        showDetailsRobot
            .assertCastListDisplayed()
            .assertTrailersListDisplayed()
            .assertSimilarShowsListDisplayed()
            .assertSimilarShowDisplayed(similarShowTitle)
            .assertRecommendedShowsListDisplayed()
            .assertRecommendedShowDisplayed(recommendedShowTitle)
            .assertRecommendedShowDoesNotExist(similarShowTitle)
    }

    @Test
    fun givenShowDetails_whenOpened_thenWhereToWatchIsAboveTheEpisodesWithoutRentOrBuy() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertWatchProvidersAboveEpisodes()
            .assertWatchProviderDisplayed(name = "Pluto TV", offers = "Free or With Ads")
            .assertWatchProviderDoesNotExist("Apple TV Store")
    }

    @Test
    fun givenShowDetails_whenTheCardStyleChanges_thenKeepsTheNextEpisodeAtTheStartAndTheStyle() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()
        stubShowWithItsOwnSeasons(tmdbId = otherShowTmdbId, title = otherShowTitle)

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickTrackButton()

        rootRobot
            .dismissNotificationRationale()

        showDetailsRobot
            .assertContinueTrackingSectionDisplayed()
            .clickContinueTrackingMarkWatched(pilotEpisodeTraktId)
            .assertContinueTrackingCardAtStart(secondEpisodeTraktId)
            .assertContinueTrackingDetailedCard(secondEpisodeTraktId)
            .clickContinueTrackingCardStyle()
            .assertContinueTrackingCompactCard(secondEpisodeTraktId)
            .assertContinueTrackingCardAtStart(secondEpisodeTraktId)
            .clickContinueTrackingCardStyle()
            .assertContinueTrackingPosterCard(secondEpisodeTraktId)
            .assertContinueTrackingCardAtStart(secondEpisodeTraktId)
            .clickCastMember(actorName)

        personSheetRobot
            .assertSheetDisplayed()
            .clickOtherShow(otherShowTmdbId)
            .assertSheetDoesNotExist()

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertShowTitleDisplayed(otherShowTitle)
            .clickBackButton()

        showDetailsRobot
            .scrollBackToContinueTracking()
            .assertContinueTrackingPosterCard(secondEpisodeTraktId)
    }

    @Test
    fun givenShowDetails_whenCrewChipClicked_thenDirectorIsShown() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickCastListStyleButton()
            .clickCrewChip()
            .assertCrewMemberDisplayed(directorName)
            .assertCastListStyleButtonDoesNotExist()
    }

    @Test
    fun givenShowDetails_whenSeeAllClicked_thenCastListIsSearchable() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickCastSeeAllButton()

        castListRobot
            .assertSheetDisplayed()
            .typeQuery(actorName)
            .assertOnlyRow(actorName)
            .clearQuery()
            .assertSeveralRows()
    }

    @Test
    fun givenShowDetails_whenCastMemberClicked_thenPersonSheetShowsThePerson() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickCastMember(actorName)

        personSheetRobot
            .assertSheetDisplayed()
            .assertName(personName)
            .assertOtherShow(otherShowTmdbId, otherShowTitle)
    }

    @Test
    fun givenCastList_whenRowClicked_thenPersonSheetTakesItsPlace() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickCastSeeAllButton()

        castListRobot
            .assertSheetDisplayed()
            .clickRow(actorName)

        personSheetRobot
            .assertSheetDisplayed()
            .assertName(personName)

        castListRobot
            .assertSheetDoesNotExist()
    }

    @Test
    fun givenPersonSheet_whenOtherShowClicked_thenItsShowDetailsOpen() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()
        scenarios.discover.stubShowDetailsTitle(tmdbId = otherShowTmdbId, title = otherShowTitle)

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickCastMember(actorName)

        personSheetRobot
            .assertSheetDisplayed()
            .clickOtherShow(otherShowTmdbId)
            .assertSheetDoesNotExist()

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertShowTitleDisplayed(otherShowTitle)
    }

    @Test
    fun givenAuthenticatedUser_whenAddToListClicked_thenShowsListSheet() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        scenarios.stubAuthenticatedSync()

        rootRobot
            .dismissNotificationRationale()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .assertUpNextCardDisplayed(breakingBadTmdbId)
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickAddToListButton()

        showListRobot
            .assertSheetDisplayed()
            .assertListItemDisplayed(favoritesListId)
    }

    @Test
    fun givenAuthenticatedUser_whenShowRated_thenRatingPersistsAndCanBeCleared() = runAppFlowTest {
        scenarios.stubTmdb()
        scenarios.stubActiveProvider(SyncProviderSource.TRAKT)

        rootRobot.dismissNotificationRationale()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickRateButton()

        ratingSheetRobot
            .assertSheetDisplayed()
            .assertClearRatingButtonDoesNotExist()
            .clickScore(ratedScoreValue)
            .assertClearRatingButtonDisplayed()
            .clickClearRatingButton()
            .assertClearRatingButtonDoesNotExist()
    }

    @Test
    fun givenSimklSession_whenAddToListClicked_thenShowsListSheet() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()
        scenarios.stubAuthenticatedSimklProfile()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .assertUpNextCardDisplayed(breakingBadTmdbId)
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickAddToListButton()

        showListRobot
            .assertSheetDisplayed()
    }

    @Test
    fun givenSimklSession_whenShowRated_thenRatingPersistsAndCanBeCleared() = runAppFlowTest {
        scenarios.stubTmdb()
        scenarios.stubActiveProvider(SyncProviderSource.SIMKL)

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .assertUpNextCardDisplayed(breakingBadTmdbId)
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickRateButton()

        ratingSheetRobot
            .assertSheetDisplayed()
            .assertClearRatingButtonDoesNotExist()
            .clickScore(ratedScoreValue)
            .assertClearRatingButtonDisplayed()
            .clickClearRatingButton()
            .assertClearRatingButtonDoesNotExist()
    }

    private fun stubShowWithItsOwnSeasons(tmdbId: Long, title: String) {
        val details = Endpoints.Tmdb.ShowDetails
        val body = FixtureLoader.load(details.successFixture)
            .replace("\"Breaking Bad\"", "\"$title\"")
            .replace("\"id\": 357", "\"id\": 9357")
        MockEngineHandler.handler.stub(path = "/3/tv/$tmdbId", host = details.host, body = body)
    }
}
