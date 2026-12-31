package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.whatsnew.WhatsNewTestTags

@OptIn(ExperimentalTestApi::class)
internal class WhatsNewRobot(composeUi: ComposeUiTest) : BaseRobot<WhatsNewRobot>(composeUi) {

    fun assertScreenDisplayed() = apply {
        assertDisplayed(WhatsNewTestTags.SCREEN_TEST_TAG)
        waitForIdle()
    }

    fun assertScreenDoesNotExist() = apply {
        assertDoesNotExist(WhatsNewTestTags.SCREEN_TEST_TAG)
    }

    fun assertHighlight(index: Int, title: String) = apply {
        assertTextContains(WhatsNewTestTags.highlight(index), title)
    }

    fun assertHighlightDoesNotExist(index: Int) = apply {
        assertDoesNotExist(WhatsNewTestTags.highlight(index))
    }

    fun assertSettingsHint(hint: String) = apply {
        assertTextDisplayed(hint)
    }

    fun clickClose() = apply {
        click(WhatsNewTestTags.CLOSE_BUTTON_TEST_TAG)
    }

    fun clickContinue() = apply {
        click(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG)
    }
}
