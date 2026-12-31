package com.thomaskioko.tvmaniac.discover.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverEpisodeLongPressed
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverUpNextAction
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverUpNextState
import com.thomaskioko.tvmaniac.discover.ui.section.DiscoverUpNextSection
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import io.kotest.matchers.collections.shouldBeEmpty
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
class DiscoverUpNextCardHoldTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<DiscoverUpNextAction>()
    private val pulses = mutableListOf<HapticFeedbackType>()

    @Test
    fun `should send the long press and vibrate once given the card is held`() {
        showSection()

        row().performTouchInput { longClick() }

        actions.shouldContainExactly(DiscoverEpisodeLongPressed(EPISODE_ID))
        pulses.shouldContainExactly(HapticFeedbackType.LongPress)
    }

    @Test
    fun `should name the long press given a screen reader focuses the card`() {
        showSection()

        row().assert(
            SemanticsMatcher("has a long press named More") { node ->
                node.config.getOrNull(SemanticsActions.OnLongClick)?.label == "More"
            },
        )
    }

    @Test
    fun `should ignore a hold on the rounded corner given the card clips its gestures`() {
        showSection()

        row().performTouchInput { longClick(Offset(0.5f, 0.5f)) }

        actions.shouldBeEmpty()
    }

    private fun row() = composeTestRule.onNodeWithTag(DiscoverTestTags.upNextCard(SHOW_ID))

    private fun showSection() {
        val episode = NextEpisodeUiModel(
            showId = SHOW_ID,
            showName = "Show",
            imageUrl = null,
            episodeId = EPISODE_ID,
            episodeTitle = "Episode",
            episodeNumberFormatted = "S01E02",
            seasonId = 3L,
            seasonNumber = 1,
            episodeNumber = 2,
            runtime = null,
            overview = "",
            isNew = false,
        )
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                pulses.add(hapticFeedbackType)
            }
        }
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                TvManiacTheme {
                    DiscoverUpNextSection(
                        state = DiscoverUpNextState(nextEpisodes = persistentListOf(episode)),
                        title = "Up Next",
                        onAction = { actions.add(it) },
                    )
                }
            }
        }
    }

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
    }
}
