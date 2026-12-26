package com.thomaskioko.tvmaniac.ui.upnext

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextAction
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextEpisodeUiModel
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class UpNextWatchedRowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<UpNextAction>()
    private var watchedLabel by mutableStateOf<String?>(null)

    @Test
    fun `should send no tap and no hold given the row shows a watched label`() {
        showScreen()
        val row = composeTestRule.onNodeWithTag(UpNextTestTags.episodeRow(SHOW_ID)).fetchSemanticsNode().boundsInRoot
        val points = listOf(
            Offset(row.left + 40f, row.center.y),
            title().fetchSemanticsNode().boundsInRoot.center,
            composeTestRule.onNodeWithTag(UpNextTestTags.watchedButton(SHOW_ID)).fetchSemanticsNode().boundsInRoot.center,
            row.center,
        )
        points.forEach { point -> screen().performTouchInput { click(point) } }
        actions.shouldHaveSize(points.size)
        actions.clear()

        watchedLabel = LABEL
        composeTestRule.waitForIdle()
        points.forEach { point ->
            screen().performTouchInput { click(point) }
            screen().performTouchInput { longClick(point) }
        }

        actions.shouldBeEmpty()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).assertIsDisplayed().assertTextEquals(LABEL)
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
        composeTestRule.onNodeWithTag(UpNextTestTags.watchedButton(SHOW_ID)).assertDoesNotExist()
    }

    private fun screen() = composeTestRule.onAllNodes(isRoot()).onFirst()

    private fun title() = composeTestRule.onNode(
        hasText("Show") and hasClickAction() and SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription),
    )

    private fun showScreen() {
        val episode = UpNextEpisodeUiModel(
            showId = SHOW_ID,
            showName = "Show",
            imageUrl = null,
            showStatus = null,
            showYear = null,
            episodeId = EPISODE_ID,
            episodeName = "Episode",
            seasonId = 3L,
            seasonNumber = 1,
            episodeNumber = 2,
            runtime = 45,
            overview = null,
            firstAired = null,
            seasonCount = 1,
            episodeCount = 10,
            watchedCount = 1,
            totalCount = 10,
            formattedEpisodeNumber = "S01E02",
            remainingEpisodes = 8,
            formattedRuntime = null,
            menuItems = persistentListOf(EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = false)),
        )
        composeTestRule.setContent {
            TvManiacTheme {
                UpNextScreen(
                    state = UpNextState(isLoading = false, episodes = persistentListOf(episode.copy(watchedLabel = watchedLabel))),
                    onAction = { actions.add(it) },
                )
            }
        }
    }

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
        const val LABEL = "Watched S01E02 · Episode"
    }
}
