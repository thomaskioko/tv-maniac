package com.thomaskioko.tvmaniac.showdetails.ui.components

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadge
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsCardStyleToggled
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesAction
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesState
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSeasonEpisodesSection
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.ImmutableList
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
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ContinueTrackingCardStyleTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ShowDetailsSeasonsEpisodesAction>()
    private var state by mutableStateOf(
        ShowDetailsSeasonsEpisodesState(
            continueTrackingEpisodes = season(),
            continueTrackingScrollIndex = NEXT_INDEX,
            cardStyleLabel = "Toggle list style",
        ),
    )
    private var fontScale = 1f

    @Test
    fun `should ask for the next style given the icon is tapped`() {
        showSection()

        styleButton().assertContentDescriptionEquals("Toggle list style").performClick()

        actions.shouldContainExactly(ShowDetailsCardStyleToggled)
    }

    @Test
    fun `should keep the title row at the height of its title given the icon is taller`() {
        showSection()

        val title = composeTestRule.onNodeWithText("Continue Tracking").getUnclippedBoundsInRoot()
        val gap = card(NEXT_ID).getUnclippedBoundsInRoot().top - title.bottom

        gap.value shouldBe (12f plusOrMinus 0.5f)
    }

    @Test
    fun `should show the card of each style given the style changes`() {
        showSection()
        menuButton(NEXT_ID).assertExists()
        checkButton(NEXT_ID).assertExists()

        show(ShowDetailsCardStyle.Compact)
        menuButton(NEXT_ID).assertDoesNotExist()
        checkButton(NEXT_ID).assertExists()

        show(ShowDetailsCardStyle.Poster)
        menuButton(NEXT_ID).assertDoesNotExist()
        checkButton(NEXT_ID).assertDoesNotExist()
    }

    @Test
    fun `should bring the next episode back to the margin given the style changes`() {
        showSection()
        card(NEXT_ID).assertLeftPositionInRootIsEqualTo(16.dp)

        listOf(ShowDetailsCardStyle.Compact, ShowDetailsCardStyle.Poster, ShowDetailsCardStyle.Detailed).forEach { style ->
            composeTestRule.onNodeWithTag(ShowDetailsTestTags.CONTINUE_TRACKING_LIST_TEST_TAG).performScrollToIndex(0)

            show(style)

            card(NEXT_ID).assertLeftPositionInRootIsEqualTo(16.dp)
        }
    }

    @Test
    fun `should have no section tag given the row is empty`() {
        state = state.copy(continueTrackingEpisodes = persistentListOf())
        showSection()

        section().assertDoesNotExist()
    }

    @Test
    fun `should give the cards the height of the tallest one in view given large text`() {
        state = state.copy(continueTrackingScrollIndex = TALL_INDEX)
        fontScale = 2f
        showSection()

        height(TALL_ID) shouldBe height(TALL_ID + 1)
    }

    @Test
    fun `should return to the shorter height given the tallest card leaves the view`() {
        state = state.copy(continueTrackingScrollIndex = TALL_INDEX)
        fontScale = 2f
        showSection()
        val tall = height(TALL_ID)

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CONTINUE_TRACKING_LIST_TEST_TAG).performScrollToIndex(3)
        composeTestRule.waitForIdle()

        height(104L) shouldBeLessThan tall
    }

    @Test
    fun `should animate the height of the row given the style changes`() {
        showSection()
        val detailed = sectionHeight()
        composeTestRule.mainClock.autoAdvance = false

        state = state.copy(cardStyle = ShowDetailsCardStyle.Compact)
        advanceIntoAnimation()
        val midway = sectionHeight()
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        midway shouldBeLessThan detailed
        midway shouldBeGreaterThan sectionHeight()
    }

    @Test
    fun `should change the height of the row at once given animations are off`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        showSection()
        composeTestRule.mainClock.autoAdvance = false

        state = state.copy(cardStyle = ShowDetailsCardStyle.Compact)
        advanceIntoAnimation()
        val midway = sectionHeight()
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        midway shouldBe sectionHeight()
    }

    private fun advanceIntoAnimation() {
        repeat(FRAMES_INTO_ANIMATION) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
        }
    }

    private fun show(style: ShowDetailsCardStyle) {
        state = state.copy(cardStyle = style)
        composeTestRule.waitForIdle()
    }

    private fun card(episodeId: Long) = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingCard(episodeId))

    private fun menuButton(episodeId: Long) = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMenuButton(episodeId))

    private fun checkButton(episodeId: Long) =
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(episodeId))

    private fun styleButton() = composeTestRule.onNodeWithTag(ShowDetailsTestTags.CONTINUE_TRACKING_CARD_STYLE_BUTTON_TEST_TAG)

    private fun section() = composeTestRule.onNodeWithTag(ShowDetailsTestTags.CONTINUE_TRACKING_SECTION_TEST_TAG)

    private fun sectionHeight(): Float = section().getUnclippedBoundsInRoot().height.value

    private fun height(episodeId: Long): Float = card(episodeId).getUnclippedBoundsInRoot().height.value

    private fun showSection() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TvManiacTheme {
                    ShowDetailsSeasonEpisodesSection(state = state, status = null, onAction = actions::add)
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun season(): ImmutableList<ContinueTrackingEpisodeModel> = (1L..5L).map { number ->
        ContinueTrackingEpisodeModel(
            episodeId = 100 + number,
            seasonId = 1L,
            showId = 1L,
            episodeNumber = number,
            seasonNumber = 1,
            episodeNumberFormatted = "S01 | E0$number",
            episodeTitle = "Episode",
            imageUrl = null,
            isWatched = false,
            daysUntilAir = null,
            hasAired = true,
            badge = EpisodeCardBadge(EpisodeCardBadgeType.UP_NEXT, "Up Next").takeIf { 100 + number == TALL_ID },
            airDate = "Nov 19, 2026".takeIf { 100 + number == TALL_ID },
        )
    }.toImmutableList()

    private companion object {
        const val NEXT_INDEX = 2
        const val NEXT_ID = 103L
        const val TALL_INDEX = 0
        const val TALL_ID = 101L
        const val FRAMES_INTO_ANIMATION = 6
    }
}
