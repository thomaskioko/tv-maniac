package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.personsheet.PersonSheetTestTags

@OptIn(ExperimentalTestApi::class)
internal class PersonSheetRobot(composeUi: ComposeUiTest) : BaseRobot<PersonSheetRobot>(composeUi) {

    fun assertSheetDisplayed() = apply {
        awaitTagOnce(PersonSheetTestTags.SHEET_TEST_TAG, timeoutMillis = SHEET_APPEARANCE_TIMEOUT_MILLIS)
        assertDisplayed(PersonSheetTestTags.SHEET_TEST_TAG)
        waitForIdle()
    }

    fun assertSheetDoesNotExist() = apply {
        assertDoesNotExist(PersonSheetTestTags.SHEET_TEST_TAG)
    }

    fun assertName(name: String) = apply {
        awaitTagOnce(PersonSheetTestTags.NAME_TEST_TAG, timeoutMillis = SHEET_APPEARANCE_TIMEOUT_MILLIS)
        assertTextEquals(PersonSheetTestTags.NAME_TEST_TAG, name)
    }

    fun assertOtherShow(showTmdbId: Long, title: String) = apply {
        scrollToShow(showTmdbId)
        assertTextContains(PersonSheetTestTags.show(showTmdbId), title)
    }

    fun clickOtherShow(showTmdbId: Long) = apply {
        scrollToShow(showTmdbId)
        click(PersonSheetTestTags.show(showTmdbId))
    }

    fun clickCloseButton() = apply {
        click(PersonSheetTestTags.CLOSE_BUTTON_TEST_TAG)
    }

    private fun scrollToShow(showTmdbId: Long) {
        awaitTagOnce(PersonSheetTestTags.OTHER_SHOWS_LIST_TEST_TAG)
        scrollTo(PersonSheetTestTags.OTHER_SHOWS_LIST_TEST_TAG)
        scrollToListTag(
            listTag = PersonSheetTestTags.OTHER_SHOWS_LIST_TEST_TAG,
            itemTag = PersonSheetTestTags.show(showTmdbId),
        )
    }

    private companion object {
        private const val SHEET_APPEARANCE_TIMEOUT_MILLIS: Long = 15_000
    }
}
