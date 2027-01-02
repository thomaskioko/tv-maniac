package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onChildren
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
        composeUi.onNodeWithTag(UpcomingTestTags.showRow(showId))
            .assertContentDescriptionEquals(description)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .onChildren()
            .assertCountEquals(0)
    }

    fun clickShow(showId: Long) = apply {
        click(UpcomingTestTags.showRow(showId))
    }
}
