package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.component.DesignComponentTestTags
import com.thomaskioko.tvmaniac.testtags.showlist.ShowListTestTags

@OptIn(ExperimentalTestApi::class)
internal class ShowListRobot(composeUi: ComposeUiTest) : BaseRobot<ShowListRobot>(composeUi) {

    fun assertSheetDisplayed() = apply {
        awaitTagOnce(ShowListTestTags.SHEET_TEST_TAG, timeoutMillis = SHEET_APPEARANCE_TIMEOUT_MILLIS)
        assertDisplayed(ShowListTestTags.SHEET_TEST_TAG)
        waitForIdle()
    }

    fun assertSheetDoesNotExist() = apply {
        assertDoesNotExist(ShowListTestTags.SHEET_TEST_TAG)
    }

    fun assertListItemDisplayed(listId: Long) = apply {
        assertExists(ShowListTestTags.listItem(listId))
    }

    fun awaitListId(listName: String): Long {
        val listItem = SemanticsMatcher("is a list item row") { node ->
            node.config.getOrNull(SemanticsProperties.TestTag)?.idOfListItem() != null
        } and hasAnyDescendant(hasText(listName, substring = false))
        awaitMatcherAtLeastOne(matcher = listItem, useUnmergedTree = true)
        val tag = fetchNodesSafely(matcher = listItem, useUnmergedTree = true).orEmpty().single()
            .config[SemanticsProperties.TestTag]
        return checkNotNull(tag.idOfListItem())
    }

    fun clickCloseSheetButton() = apply {
        click(ShowListTestTags.CLOSE_BUTTON_TEST_TAG)
    }

    fun clickCreateListButton() = apply {
        click(ShowListTestTags.CREATE_LIST_BUTTON_TEST_TAG)
    }

    fun assertCreateListFieldDisplayed() = apply {
        assertExists(ShowListTestTags.CREATE_LIST_INPUT_TEST_TAG)
    }

    fun assertCreateListFieldDoesNotExist() = apply {
        assertDoesNotExist(ShowListTestTags.CREATE_LIST_INPUT_TEST_TAG)
    }

    fun typeCreateListName(name: String) = apply {
        inputText(ShowListTestTags.CREATE_LIST_INPUT_TEST_TAG, name)
    }

    fun clickCreateListSubmit() = apply {
        click(ShowListTestTags.CREATE_LIST_SUBMIT_TEST_TAG)
    }

    fun clickListSwitch(listId: Long) = apply {
        click(ShowListTestTags.listItemSwitch(listId))
    }

    fun assertListSwitchIsChecked(listId: Long) = apply {
        assertChecked(ShowListTestTags.listItemSwitch(listId))
    }

    fun assertListSwitchIsUnchecked(listId: Long) = apply {
        assertUnchecked(ShowListTestTags.listItemSwitch(listId))
    }

    fun assertListShowCountText(listId: Long, expectedText: String) = apply {
        assertNodeHasText(ShowListTestTags.listItemShowCount(listId), expectedText)
    }

    fun assertMessageDisplayed(text: String) = apply {
        awaitMatcherAtLeastOne(
            matcher = hasTestTag(DesignComponentTestTags.SNACKBAR_TEST_TAG) and hasAnyDescendant(hasText(text, substring = true)),
            useUnmergedTree = true,
        )
    }

    fun assertMessageDoesNotExist() = apply {
        assertDoesNotExist(DesignComponentTestTags.SNACKBAR_TEST_TAG)
    }

    fun closeMessage() = apply {
        advanceTime(MESSAGE_DURATION_MILLIS)
    }

    private fun String.idOfListItem(): Long? =
        removePrefix(ShowListTestTags.LIST_ITEM_TAG_PREFIX).takeIf { it != this }?.toLongOrNull()

    private companion object {
        private const val SHEET_APPEARANCE_TIMEOUT_MILLIS: Long = 15_000
        private const val MESSAGE_DURATION_MILLIS: Long = 10_500
    }
}
