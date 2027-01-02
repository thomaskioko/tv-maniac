package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.sectionbrowse.SectionBrowseTestTags

@OptIn(ExperimentalTestApi::class)
internal class SectionBrowseRobot(composeUi: ComposeUiTest) : BaseRobot<SectionBrowseRobot>(composeUi) {

    fun assertSectionPageDisplayed() = apply {
        assertDisplayed(SectionBrowseTestTags.SCREEN_TEST_TAG)
    }

    fun assertTitleDisplayed(title: String) = apply {
        assertTextDisplayed(title)
    }

    fun clickChip(rowId: String) = apply {
        scrollToListTag(SectionBrowseTestTags.CHIPS_TEST_TAG, SectionBrowseTestTags.chip(rowId))
        click(SectionBrowseTestTags.chip(rowId))
    }

    fun assertChipSelected(rowId: String) = apply {
        assertSelected(SectionBrowseTestTags.chip(rowId))
    }

    fun assertRowDisplayed(rowId: String) = apply {
        assertDisplayed(SectionBrowseTestTags.row(rowId))
    }

    fun assertShowDisplayed(rowId: String, showId: Long) = apply {
        assertDisplayed(SectionBrowseTestTags.showCard(rowId, showId))
    }

    fun assertRetryDisplayed(rowId: String) = apply {
        scrollToListTag(SectionBrowseTestTags.LIST_TEST_TAG, SectionBrowseTestTags.row(rowId))
        assertDisplayed(SectionBrowseTestTags.rowRetry(rowId))
    }

    fun clickRetry(rowId: String) = apply {
        click(SectionBrowseTestTags.rowRetry(rowId))
    }

    fun clickSeeAll(rowId: String): GenreShowsRobot {
        click(SectionBrowseTestTags.seeAll(rowId))
        return GenreShowsRobot(composeUi)
    }

    fun clickMonthSeeAll(rowId: String): MoreShowsRobot {
        click(SectionBrowseTestTags.seeAll(rowId))
        return MoreShowsRobot(composeUi)
    }

    fun clickBackButton() = apply {
        click(SectionBrowseTestTags.BACK_BUTTON_TEST_TAG)
    }
}
