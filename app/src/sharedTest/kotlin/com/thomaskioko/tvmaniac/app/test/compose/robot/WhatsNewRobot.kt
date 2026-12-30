package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.whatsnew.WhatsNewTestTags

@OptIn(ExperimentalTestApi::class)
internal class WhatsNewRobot(composeUi: ComposeUiTest) : BaseRobot<WhatsNewRobot>(composeUi) {

    fun assertSheetDisplayed() = apply {
        assertDisplayed(WhatsNewTestTags.SHEET_TEST_TAG)
        waitForIdle()
    }

    fun assertSheetDoesNotExist() = apply {
        assertDoesNotExist(WhatsNewTestTags.SHEET_TEST_TAG)
    }

    fun assertHighlight(index: Int, title: String) = apply {
        assertTextContains(WhatsNewTestTags.highlight(index), title)
    }

    fun clickContinue() = apply {
        click(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG)
    }
}
