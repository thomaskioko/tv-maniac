package com.thomaskioko.tvmaniac.ui.calendar

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.presentation.calendar.CalendarAction
import com.thomaskioko.tvmaniac.presentation.calendar.CalendarState
import com.thomaskioko.tvmaniac.presentation.calendar.model.CalendarDateGroup
import com.thomaskioko.tvmaniac.presentation.calendar.model.CalendarEpisodeItem
import com.thomaskioko.tvmaniac.testtags.calendar.CalendarTestTags
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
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
class CalendarRowMenuTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<CalendarAction>()

    @Test
    fun `should send the chosen item given the row is held and a menu item is tapped`() {
        showScreen()
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()

        actions.shouldContainExactly(CalendarAction.EpisodeMenuItemClicked(EPISODE_ID, EpisodeMenuItem.OpenShow))
    }

    @Test
    fun `should name the long press given a screen reader focuses the row`() {
        showScreen()
        row().assert(
            SemanticsMatcher("has a long press named More") { node ->
                node.config.getOrNull(SemanticsActions.OnLongClick)?.label == "More"
            },
        )
    }

    private fun row() = composeTestRule.onNodeWithTag(CalendarTestTags.episodeCard(SHOW_ID))

    private fun showScreen() {
        val episode = CalendarEpisodeItem(
            showId = SHOW_ID,
            episodeId = EPISODE_ID,
            showTitle = "Show",
            posterUrl = null,
            episodeInfo = "S01E02 • Episode",
            airTime = null,
            network = null,
            additionalEpisodesCount = 0,
            overview = null,
            rating = null,
            votes = null,
            runtime = null,
            formattedAirDate = null,
            menuItems = persistentListOf(EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = false)),
        )
        val state = CalendarState(
            isLoading = false,
            isLoggedIn = true,
            dateGroups = persistentListOf(CalendarDateGroup("Today", persistentListOf(episode))),
        )
        composeTestRule.setContent {
            TvManiacTheme {
                CalendarScreen(state = state, onAction = { actions.add(it) })
            }
        }
    }

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
    }
}
