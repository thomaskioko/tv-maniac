package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testing.integration.ui.TIMEOUT_MILLIS
import com.thomaskioko.tvmaniac.testtags.castlist.CastListTestTags

@OptIn(ExperimentalTestApi::class)
internal class CastListRobot(composeUi: ComposeUiTest) : BaseRobot<CastListRobot>(composeUi) {

    private val isRow = SemanticsMatcher("is a cast list row") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(CastListTestTags.ROW_TAG_PREFIX) == true
    }

    fun assertSheetDisplayed() = apply {
        awaitTagOnce(CastListTestTags.SHEET_TEST_TAG, timeoutMillis = SHEET_APPEARANCE_TIMEOUT_MILLIS)
        assertDisplayed(CastListTestTags.SHEET_TEST_TAG)
        waitForIdle()
    }

    fun assertSheetDoesNotExist() = apply {
        assertDoesNotExist(CastListTestTags.SHEET_TEST_TAG)
    }

    fun assertRowDisplayed(name: String) = apply {
        awaitMatcherAtLeastOne(matcher = isRow and hasText(name, substring = false))
    }

    fun assertOnlyRow(name: String) = apply {
        awaitCondition(TIMEOUT_MILLIS) {
            val rows = fetchNodesSafely(matcher = isRow, useUnmergedTree = false)
            val matching = fetchNodesSafely(matcher = isRow and hasText(name, substring = false), useUnmergedTree = false)
            rows?.size == 1 && matching?.size == 1
        }
    }

    fun assertSeveralRows() = apply {
        awaitCondition(TIMEOUT_MILLIS) {
            fetchNodesSafely(matcher = isRow, useUnmergedTree = false).orEmpty().size > 1
        }
    }

    fun clickRow(name: String) = apply {
        awaitMatcherAtLeastOne(matcher = isRow and hasText(name, substring = false))
        composeUi.onNode(isRow and hasText(name, substring = false)).performClick()
        waitForIdle()
    }

    fun typeQuery(query: String) = apply {
        inputText(CastListTestTags.SEARCH_FIELD_TEST_TAG, query)
    }

    fun clearQuery() = apply {
        replaceText(CastListTestTags.SEARCH_FIELD_TEST_TAG, "")
    }

    fun clickCloseButton() = apply {
        click(CastListTestTags.CLOSE_BUTTON_TEST_TAG)
    }

    private companion object {
        private const val SHEET_APPEARANCE_TIMEOUT_MILLIS: Long = 15_000
    }
}
