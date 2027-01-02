package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithTag
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.upcoming.UpcomingTestTags

@OptIn(ExperimentalTestApi::class)
internal class UpcomingRobot(composeUi: ComposeUiTest) : BaseRobot<UpcomingRobot>(composeUi) {

    fun assertEmptyStateDisplayed() = apply {
        assertDisplayed(UpcomingTestTags.EMPTY_STATE_TEST_TAG)
    }

    fun assertGroupDisplayed(title: String) = apply {
        assertDisplayed(UpcomingTestTags.groupTitle(title))
        composeUi.onNodeWithTag(UpcomingTestTags.groupTitle(title)).assert(isHeading())
    }

    fun assertShowIsDescribedAs(showId: Long, description: String) = apply {
        assertDisplayed(UpcomingTestTags.showRow(showId))
        assertNodeIsDescribedAs(UpcomingTestTags.showRow(showId), description)
    }

    fun clickShow(showId: Long) = apply {
        click(UpcomingTestTags.showRow(showId))
    }
}
