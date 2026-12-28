package com.thomaskioko.tvmaniac.continuewatching.ui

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
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingAction
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingListStyle
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingState
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.UpNextEpisodeItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.myshows.MyShowsTestTags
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
class ContinueWatchingWatchedRowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ContinueWatchingAction>()
    private var watchedLabel by mutableStateOf<String?>(null)

    @Test
    fun `should send no tap and no hold given the row shows a watched label`() {
        showScreen()
        val row = composeTestRule.onNodeWithTag(MyShowsTestTags.showCard(SHOW_ID)).fetchSemanticsNode().boundsInRoot
        val checkButtonCenterFromEnd = with(composeTestRule.density) { 22.dp.toPx() }
        val poster = Offset(row.left + 40f, row.center.y)
        val tappable = listOf(
            title().fetchSemanticsNode().boundsInRoot.center,
            Offset(row.right - checkButtonCenterFromEnd, row.center.y),
            row.center,
        )
        tappable.forEach { point -> screen().performTouchInput { click(point) } }
        actions.shouldHaveSize(tappable.size)
        actions.clear()

        watchedLabel = LABEL
        composeTestRule.waitForIdle()
        (tappable + poster).forEach { point ->
            screen().performTouchInput { click(point) }
            screen().performTouchInput { longClick(point) }
        }

        actions.shouldBeEmpty()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).assertIsDisplayed().assertTextEquals(LABEL)
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
    }

    private fun screen() = composeTestRule.onAllNodes(isRoot()).onFirst()

    private fun title() = composeTestRule.onNode(
        hasText("Show") and hasClickAction() and SemanticsMatcher.keyNotDefined(SemanticsProperties.TestTag),
    )

    private fun showScreen() {
        val episode = UpNextEpisodeItem(
            showId = SHOW_ID,
            showName = "Show",
            showPoster = null,
            episodeId = EPISODE_ID,
            episodeTitle = "Episode",
            episodeNumberFormatted = "S01 | E02",
            seasonId = 3L,
            seasonNumber = 1,
            episodeNumber = 2,
            runtime = null,
            stillImage = null,
            overview = "",
            menuItems = persistentListOf(EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = false)),
        )
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueWatchingScreen(
                    state = ContinueWatchingState(
                        isLoading = false,
                        listStyle = ContinueWatchingListStyle.List,
                        watchNextEpisodes = persistentListOf(episode.copy(watchedLabel = watchedLabel)),
                    ),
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
