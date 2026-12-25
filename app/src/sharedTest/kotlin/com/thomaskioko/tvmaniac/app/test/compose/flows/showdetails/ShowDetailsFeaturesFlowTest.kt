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
    private val favoritesListId = 1L
    private val ratedScoreValue = 8
    private val directorName = "Alex Graves"
    private val actorName = "Aaron Paul"
    private val personName = "Jared Harris"
    private val otherShowTmdbId = 1104L
    private val otherShowTitle = "Mad Men"

    @Test
    fun givenShowDetails_whenOpened_thenInteractiveSurfacesAreExercised() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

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
        stubShowDetailsTitle(tmdbId = otherShowTmdbId, title = otherShowTitle)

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
        scenarios.flags.enableSimklLogin()
        scenarios.discover.stubBrowseGraph()
        scenarios.stubAuthenticatedSimklProfile()

        discoverRobot
            .assertFeaturedPagerDisplayed()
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

    private fun stubShowDetailsTitle(tmdbId: Long, title: String) {
        val template = FixtureLoader.load(Endpoints.Tmdb.ShowDetails.successFixture)
        MockEngineHandler.handler.stub(
            path = "/3/tv/$tmdbId",
            body = template.replace("\"Breaking Bad\"", "\"$title\""),
            host = Endpoints.Tmdb.ShowDetails.host,
        )
    }
}
