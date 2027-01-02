package com.thomaskioko.tvmaniac.app.test.compose.flows.discover

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import org.junit.Test

internal class SectionBrowseFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L

    @Test
    fun givenTrending_whenGenreIsOpened_thenReturnsToDiscover() = runAppFlowTest {
        discoverRobot
            .assertDiscoverScreenDisplayed()
            .clickTrendingMore()
            .assertSectionPageDisplayed()
            .assertTitleDisplayed("Trending Today")
            .assertChipSelected("all")
            .clickChip("genre:drama")
            .assertChipSelected("genre:drama")
            .assertRowDisplayed("genre:drama")
            .clickSeeAll("genre:drama")
            .assertGenreShowsScreenDisplayed()
            .assertTitleDisplayed("Drama")
            .assertShowDisplayed(showId = breakingBadTmdbId, text = "Breaking Bad, 2008")
            .pressBack()

        sectionBrowseRobot
            .assertSectionPageDisplayed()
            .clickBackButton()

        discoverRobot.assertDiscoverScreenDisplayed()
    }

    @Test
    fun givenGenreRequestFails_whenRetried_thenShowsTheRow() = runAppFlowTest {
        scenarios.discover.stubTrendingGenreError("action")

        discoverRobot
            .assertDiscoverScreenDisplayed()
            .clickTrendingMore()
            .assertSectionPageDisplayed()
            .assertShowDisplayed("all", breakingBadTmdbId)
            .assertRetryDisplayed("genre:action")

        scenarios.discover.stubBrowseGraph()

        sectionBrowseRobot
            .clickRetry("genre:action")
            .assertShowDisplayed("genre:action", breakingBadTmdbId)
    }
}
