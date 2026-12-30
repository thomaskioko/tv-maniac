package com.thomaskioko.tvmaniac.ui.calendar

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.presentation.calendar.CalendarAction
import com.thomaskioko.tvmaniac.presentation.calendar.CalendarState
import com.thomaskioko.tvmaniac.presentation.calendar.EpisodeCardClicked
import com.thomaskioko.tvmaniac.presentation.calendar.model.CalendarDateGroup
import com.thomaskioko.tvmaniac.presentation.calendar.model.CalendarEpisodeItem
import com.thomaskioko.tvmaniac.testtags.calendar.CalendarTestTags
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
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
class CalendarContentTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<CalendarAction>()

    @Test
    fun `should send the show and no episode given a row without an episode id is tapped`() {
        composeTestRule.setContent { Calendar(state(episode(showId = 1, episodeId = null))) }

        composeTestRule.onNodeWithTag(CalendarTestTags.episodeCard(1)).performClick()

        actions.shouldContainExactly(EpisodeCardClicked(showId = 1, episodeId = null))
    }

    @Test
    fun `should keep the scroll position given the screen is restored`() {
        val state = state(*rows())
        val restorationTester = StateRestorationTester(composeTestRule)
        restorationTester.setContent { Calendar(state) }
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(ROW_COUNT)

        restorationTester.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithTag(CalendarTestTags.episodeCard(ROW_COUNT.toLong())).assertIsDisplayed()
    }

    @Test
    fun `should start at the top given the week changes`() {
        var state by mutableStateOf(state(*rows()))
        composeTestRule.setContent { Calendar(state) }
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(ROW_COUNT)

        state = state.copy(weekOffset = 1)

        composeTestRule.onNodeWithTag(CalendarTestTags.episodeCard(1)).assertIsDisplayed()
    }

    private fun rows() = Array(ROW_COUNT) { episode(showId = it + 1L, episodeId = it + 1L) }

    @Composable
    private fun Calendar(state: CalendarState) {
        TvManiacTheme {
            CalendarScreen(state = state, onAction = { actions.add(it) })
        }
    }

    private fun state(vararg episodes: CalendarEpisodeItem) = CalendarState(
        isLoading = false,
        isLoggedIn = true,
        dateGroups = persistentListOf(CalendarDateGroup("Today", episodes.toList().toImmutableList())),
    )

    private fun episode(showId: Long, episodeId: Long?) = CalendarEpisodeItem(
        showId = showId,
        episodeId = episodeId,
        showTitle = "Show $showId",
        posterUrl = null,
        episodeInfo = "S01E02 • Episode",
        airTime = null,
        additionalEpisodesCount = 0,
        overview = null,
        rating = null,
        votes = null,
        runtime = null,
        formattedAirDate = null,
    )

    private companion object {
        const val ROW_COUNT = 20
    }
}
