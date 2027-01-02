package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.moreshows.MoreShowsTestTags

@OptIn(ExperimentalTestApi::class)
internal class MoreShowsRobot(composeUi: ComposeUiTest) : BaseRobot<MoreShowsRobot>(composeUi) {

    fun assertMoreShowsScreenDisplayed() = apply {
        assertDisplayed(MoreShowsTestTags.GRID_TEST_TAG)
    }

    fun assertTitleDisplayed(title: String) = apply {
        assertTextDisplayed(title)
    }

    fun assertShowCardDisplayed(traktId: Long) = apply {
        assertDisplayed(MoreShowsTestTags.showCard(traktId))
    }

    fun assertShowCardSpeaks(traktId: Long, text: String) = apply {
        awaitMatcherAtLeastOne(hasTestTag(MoreShowsTestTags.showCard(traktId)) and hasContentDescription(text))
    }
}
