package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.changelog.ChangeLogTestTags

@OptIn(ExperimentalTestApi::class)
internal class ChangeLogRobot(composeUi: ComposeUiTest) : BaseRobot<ChangeLogRobot>(composeUi) {

    fun assertScreenDisplayed() = apply {
        assertDisplayed(ChangeLogTestTags.SCREEN_TEST_TAG)
        waitForIdle()
    }

    fun assertScreenDoesNotExist() = apply {
        assertDoesNotExist(ChangeLogTestTags.SCREEN_TEST_TAG)
    }

    fun assertVersion(releaseIndex: Int, version: String) = apply {
        assertTextContains(ChangeLogTestTags.release(releaseIndex), version)
    }

    fun assertChange(releaseIndex: Int, changeIndex: Int, title: String) = apply {
        assertTextContains(ChangeLogTestTags.change(releaseIndex, changeIndex), title)
    }

    fun clickBackButton() = apply {
        click(ChangeLogTestTags.BACK_BUTTON_TEST_TAG)
    }
}
