package com.thomaskioko.tvmaniac.app.test.compose.flows.discover

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

internal class SectionBrowseFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val betterCallSaulTmdbId = 60059L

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
    fun givenComingSoon_whenMonthIsOpened_thenReturnsToDiscover() = runAppFlowTest {
        val thisMonth = YearMonth.from(Instant.ofEpochMilli(graph.dateTimeProvider.nowMillis()).atZone(ZoneId.systemDefault()))
        val nextMonth = thisMonth.plusMonths(1)
        val shortMonth = nextMonth.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val rowId = "month:$nextMonth"

        discoverRobot
            .assertDiscoverScreenDisplayed()
            .clickUpcomingMore()
            .assertSectionPageDisplayed()
            .assertTitleDisplayed("Coming Soon")
            .assertTitleDisplayed("By month")
            .assertShowDisplayed("month:$thisMonth", betterCallSaulTmdbId)
            .clickChip(rowId)
            .assertChipSelected(rowId)
            .assertShowDisplayed(rowId, betterCallSaulTmdbId)
            .clickMonthSeeAll(rowId)
            .assertMoreShowsScreenDisplayed()
            .assertTitleDisplayed(nextMonth.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH))
            .assertShowCardDisplayed(betterCallSaulTmdbId)
            .assertShowCardSpeaks(betterCallSaulTmdbId, text = "Better Call Saul, Starts $shortMonth 1")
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
