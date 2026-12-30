package com.thomaskioko.tvmaniac.continuewatching.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingAction
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingEpisodeClicked
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingListStyle
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingShowClicked
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingState
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.ContinueWatchingItem
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.NextEpisodeItem
import com.thomaskioko.tvmaniac.testtags.myshows.MyShowsTestTags
import io.kotest.matchers.collections.shouldContainExactly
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
class ContinueWatchingDetailedCardTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ContinueWatchingAction>()

    @Test
    fun `should open the episode given a card with a next episode is tapped`() {
        showCard(
            nextEpisode = NextEpisodeItem(
                episodeId = EPISODE_ID,
                episodeTitle = "Episode",
                episodeNumberFormatted = "S01 | E02",
                seasonNumber = 1,
                episodeNumber = 2,
                stillPath = null,
                firstAired = null,
            ),
        )

        card().performClick()

        actions.shouldContainExactly(ContinueWatchingEpisodeClicked(EPISODE_ID))
    }

    @Test
    fun `should open the show given a card with no next episode is tapped`() {
        showCard(nextEpisode = null)

        card().performClick()

        actions.shouldContainExactly(ContinueWatchingShowClicked(SHOW_ID))
    }

    private fun card() = composeTestRule.onNodeWithTag(MyShowsTestTags.showCard(SHOW_ID))

    private fun showCard(nextEpisode: NextEpisodeItem?) {
        val state = ContinueWatchingState(
            isLoading = false,
            listStyle = ContinueWatchingListStyle.Detailed,
            watchNextItems = persistentListOf(ContinueWatchingItem(showId = SHOW_ID, title = "Show", nextEpisode = nextEpisode)),
        )
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueWatchingScreen(state = state, onAction = { actions.add(it) })
            }
        }
    }

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
    }
}
