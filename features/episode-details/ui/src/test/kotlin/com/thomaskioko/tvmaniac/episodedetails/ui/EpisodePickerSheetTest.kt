package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.activity.compose.setContent
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePickerState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePickerStyle
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowDialog

private const val PHONE = "w412dp-h915dp-420dpi"
private const val LANDSCAPE = "w915dp-h412dp-land-420dpi"
private const val TABLET = "w900dp-h1280dp-320dpi"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class EpisodePickerSheetTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<EpisodeDetailsAction>()
    private var state by mutableStateOf(EpisodeDetailsState())

    @Test
    fun `should open the picker given the episode pill is tapped`() {
        show(picker = null)

        tap(EpisodeDetailsTestTags.PILL_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.PickerOpened)
    }

    @Test
    fun `should name the episode pill as a button for a screen reader`() {
        show(picker = null)

        node(EpisodeDetailsTestTags.PILL_TEST_TAG)
            .assertContentDescriptionEquals("S02E02, Go to episode")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun `should show the title the season and each episode given the picker is open`() {
        show(previewPicker)

        composeTestRule.onNodeWithText("Go to episode").assertIsDisplayed()
        composeTestRule.onNodeWithText("Season 2").assertIsDisplayed()
        composeTestRule.onNodeWithText("9 Episodes").assertIsDisplayed()
        (1L..9L).forEach { node(EpisodeDetailsTestTags.pickerEpisode(it)).assertIsDisplayed() }
    }

    @Test
    fun `should send the chosen episode given a cell is tapped`() {
        show(previewPicker)

        tap(EpisodeDetailsTestTags.pickerEpisode(5))

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(5))
    }

    @Test
    fun `should send the choice before the sheet closes`() {
        show(previewPicker)

        composeTestRule.mainClock.autoAdvance = false
        node(EpisodeDetailsTestTags.pickerEpisode(5)).performClick()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(5))
        node(EpisodeDetailsTestTags.PICKER_TEST_TAG).assertExists()
    }

    @Test
    fun `should send nothing more given the viewer taps or goes back while the sheet closes`() {
        listOf<() -> Unit>(
            { node(EpisodeDetailsTestTags.pickerEpisode(6)).performSemanticsAction(SemanticsActions.OnClick) },
            { node(EpisodeDetailsTestTags.PICKER_IMAGES_TEST_TAG).performSemanticsAction(SemanticsActions.OnClick) },
            { pressBack() },
        ).forEachIndexed { index, act ->
            if (index == 0) show(previewPicker) else state = state.copy(picker = previewPicker)
            composeTestRule.waitForIdle()
            actions.clear()

            whileTheSheetCloses(act)

            actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(5))
            node(EpisodeDetailsTestTags.PICKER_TEST_TAG).assertDoesNotExist()
        }
    }

    @Test
    fun `should show the picker given it opens again while the sheet closes`() {
        show(previewPicker)

        whileTheSheetCloses { state = state.copy(picker = previewPicker) }

        node(EpisodeDetailsTestTags.pickerEpisode(5)).assertIsDisplayed()
    }

    @Test
    fun `should read the number and title of a cell once and mark only the current one`() {
        show(previewPicker)

        node(EpisodeDetailsTestTags.pickerEpisode(2))
            .assertContentDescriptionEquals("Episode 2, Title 2")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertIsSelected()
        node(EpisodeDetailsTestTags.pickerEpisode(3))
            .assertContentDescriptionEquals("Episode 3, Title 3")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test
    fun `should read an image cell once by its number and title given the images style`() {
        show(previewImagesPicker)

        node(EpisodeDetailsTestTags.pickerEpisode(2))
            .assertContentDescriptionEquals("Episode 2, Title 2")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertIsSelected()
    }

    @Test
    fun `should show the chosen style as selected and send the other one given it is tapped`() {
        show(previewPicker)

        node(EpisodeDetailsTestTags.PICKER_NUMBERS_TEST_TAG).assertIsSelected()
        node(EpisodeDetailsTestTags.PICKER_IMAGES_TEST_TAG).assertIsNotSelected()
        tap(EpisodeDetailsTestTags.PICKER_IMAGES_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.PickerStyleSelected(EpisodePickerStyle.IMAGES))
    }

    @Test
    fun `should leave the same space around the chosen style given Numbers is chosen`() {
        show(previewPicker)

        assertEvenGaps(EpisodePickerStyle.NUMBERS)
    }

    @Test
    fun `should leave the same space around the chosen style given Images is chosen`() {
        show(previewImagesPicker)

        assertEvenGaps(EpisodePickerStyle.IMAGES)
    }

    @Test
    fun `should leave the same space around the chosen style given large text`() {
        RuntimeEnvironment.setFontScale(2f)
        show(previewPicker)

        assertEvenGaps(EpisodePickerStyle.NUMBERS)
    }

    @Test
    fun `should give each style a touch area of 48dp`() {
        show(previewPicker)

        val height = node(EpisodeDetailsTestTags.PICKER_IMAGES_TEST_TAG).fetchSemanticsNode().touchBoundsInRoot.height

        (height / composeTestRule.density.density).toInt() shouldBeGreaterThanOrEqual 48
    }

    @Test
    fun `should close the picker given close is tapped`() {
        show(previewPicker)

        composeTestRule.onNodeWithContentDescription("Dismiss").performClick()
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.PickerDismissed)
    }

    @Test
    fun `should open the season list given the season is tapped`() {
        show(previewPicker)

        tap(EpisodeDetailsTestTags.PICKER_SEASON_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.SeasonListOpened)
    }

    @Test
    fun `should list the seasons and send the one that is tapped`() {
        show(previewSeasonListPicker)

        composeTestRule.onNodeWithText("Choose season").assertIsDisplayed()
        node(EpisodeDetailsTestTags.pickerSeason(2)).assertIsSelected()
        node(EpisodeDetailsTestTags.pickerSeason(0)).assertIsNotSelected()
        tap(EpisodeDetailsTestTags.pickerSeason(1))

        actions.shouldContainExactly(EpisodeDetailsAction.PickerSeasonSelected(1))
    }

    @Test
    fun `should leave the season list given its back button is tapped`() {
        show(previewSeasonListPicker)

        tap(EpisodeDetailsTestTags.PICKER_BACK_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.SeasonListClosed)
    }

    @Test
    fun `should close the season list before the sheet given the system back`() {
        show(previewSeasonListPicker)

        pressBack()
        actions.shouldContainExactly(EpisodeDetailsAction.SeasonListClosed)
        state = state.copy(picker = previewPicker)
        composeTestRule.waitForIdle()
        actions.clear()
        pressBack()

        actions.shouldContainExactly(EpisodeDetailsAction.PickerDismissed)
    }

    @Test
    fun `should start at the current episode in both styles given more than 100 episodes`() {
        val long = previewPicker.copy(episodes = previewPickerEpisodes(count = 150, current = 120))
        show(long)

        node(EpisodeDetailsTestTags.pickerEpisode(120)).assertIsDisplayed()
        node(EpisodeDetailsTestTags.pickerEpisode(1)).assertDoesNotExist()
        state = state.copy(picker = long.copy(style = EpisodePickerStyle.IMAGES))
        composeTestRule.waitForIdle()

        node(EpisodeDetailsTestTags.pickerEpisode(120)).assertIsDisplayed()
        node(EpisodeDetailsTestTags.pickerEpisode(1)).assertDoesNotExist()
        state = state.copy(picker = long)
        composeTestRule.waitForIdle()

        node(EpisodeDetailsTestTags.pickerEpisode(120)).assertIsDisplayed()
    }

    @Test
    fun `should start at the current episode in both styles given it is the last one`() {
        val atEnd = previewPicker.copy(episodes = previewPickerEpisodes(count = 150, current = 150))
        show(atEnd)

        node(EpisodeDetailsTestTags.pickerEpisode(150)).assertIsDisplayed()
        state = state.copy(picker = atEnd.copy(style = EpisodePickerStyle.IMAGES))
        composeTestRule.waitForIdle()

        node(EpisodeDetailsTestTags.pickerEpisode(150)).assertIsDisplayed()
    }

    @Test
    fun `should keep the last episode in place while the sheet is dragged to full height`() {
        show(previewPicker.copy(episodes = previewPickerEpisodes(count = 150, current = 150)))
        val before = cellInWindow(150)
        val title = composeTestRule.onNodeWithText("Go to episode")
        val halfWindow = composeTestRule.activity.window.decorView.height / 2f

        title.performTouchInput {
            down(center)
            moveBy(Offset(0f, -viewConfiguration.touchSlop))
        }
        repeat(10) {
            title.performTouchInput { moveBy(Offset(0f, -halfWindow / 10)) }
            composeTestRule.waitForIdle()
            val now = cellInWindow(150)

            now.height shouldBe before.height
            now.top shouldBe before.top.plusOrMinus(8f)
        }
        title.performTouchInput { up() }
        composeTestRule.waitForIdle()

        cellInWindow(150).height shouldBe before.height
        node(EpisodeDetailsTestTags.PICKER_TEST_TAG).fetchSemanticsNode().boundsInWindow.top shouldBeLessThan halfWindow / 2
    }

    @Test
    fun `should start at the last episode given the phone was turned back while the picker was open`() {
        val atEnd = previewPicker.copy(episodes = previewPickerEpisodes(count = 22, current = 22))
        show(atEnd)
        composeTestRule.waitForIdle()
        val upright = cellInWindow(22)

        turn(LANDSCAPE)
        state = state.copy(picker = atEnd)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Go to episode").performTouchInput { swipeUp(endY = -2_000f) }
        composeTestRule.waitForIdle()
        turn(PHONE)
        state = state.copy(picker = atEnd)
        composeTestRule.waitForIdle()

        cellInWindow(22).bottom shouldBe upright.bottom.plusOrMinus(2f)
    }

    @Test
    fun `should keep to five number columns given a phone`() {
        show(previewPicker)

        cellTop(5) shouldBe cellTop(1)
        cellTop(6) shouldNotBe cellTop(1)
    }

    @Config(sdk = [33], qualifiers = TABLET)
    @Test
    fun `should show more than five number columns given a tablet`() {
        state = previewState.copy(picker = previewPicker)
        composeTestRule.setContent {
            TvManiacTheme(windowWidthSizeClass = WindowWidthSizeClass.Expanded) {
                EpisodeDetailsContent(state = state, onAction = {})
            }
        }

        cellTop(6) shouldBe cellTop(1)
    }

    @Test
    fun `should make a number cell 44dp high and wider than high`() {
        show(previewPicker)

        val cell = node(EpisodeDetailsTestTags.pickerEpisode(1))
        cell.assertHeightIsEqualTo(44.dp)
        cell.assertWidthIsAtLeast(56.dp)
    }

    @Test
    fun `should put the label of an image cell on its image`() {
        show(previewImagesPicker)

        val cell = node(EpisodeDetailsTestTags.pickerEpisode(1)).fetchSemanticsNode().size

        cell.height.toFloat() shouldBe (cell.width * 9f / 16f).plusOrMinus(1f)
    }

    @Test
    fun `should show a spinner given the season loads`() {
        show(previewLoadingPicker)

        composeTestRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
    }

    @Test
    fun `should show the error and send a retry given the season did not load`() {
        show(previewErrorPicker)

        composeTestRule.onNodeWithText("Something went wrong. Please try again.").assertIsDisplayed()
        tap(EpisodeDetailsTestTags.PICKER_RETRY_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.PickerRetryClicked)
    }

    @Test
    fun `should say that the season has not aired given it has no episodes`() {
        show(previewUnairedPicker)

        composeTestRule.onNodeWithText(previewLabels.seasonUnaired).assertIsDisplayed()
        composeTestRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }

    @Config(sdk = [29])
    @Test
    fun `should hide every image but the watched current one given Hide Spoilers is on`() {
        var hideSpoilers by mutableStateOf(false)
        state = previewWatchedState.copy(picker = previewImagesPicker)
        composeTestRule.setContent {
            CompositionLocalProvider(LocalBlurUnwatchedEnabled provides hideSpoilers) { Screen() }
        }
        val current = cellColor(2)
        val other = cellColor(3)

        hideSpoilers = true
        composeTestRule.waitForIdle()

        cellColor(2) shouldBe current
        cellColor(3) shouldNotBe other
    }

    private fun show(picker: EpisodePickerState?) {
        state = previewState.copy(picker = picker)
        composeTestRule.setContent { Screen() }
    }

    @Composable
    private fun Screen() {
        TvManiacTheme {
            EpisodeDetailsContent(
                state = state,
                onAction = {
                    actions.add(it)
                    if (it is EpisodeDetailsAction.EpisodeSelected || it == EpisodeDetailsAction.PickerDismissed) {
                        state = state.copy(picker = null)
                    }
                },
            )
        }
    }

    private fun turn(qualifiers: String) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        state = state.copy(picker = null)
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.activityRule.scenario.onActivity { it.setContent { Screen() } }
        composeTestRule.waitForIdle()
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun tap(tag: String) {
        node(tag).performClick()
        composeTestRule.waitForIdle()
    }

    private fun whileTheSheetCloses(act: () -> Unit) {
        composeTestRule.mainClock.autoAdvance = false
        node(EpisodeDetailsTestTags.pickerEpisode(5)).performClick()
        repeat(5) { composeTestRule.mainClock.advanceTimeByFrame() }
        act()
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()
    }

    private fun pressBack() {
        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
    }

    private fun assertEvenGaps(chosen: EpisodePickerStyle) {
        val pixels = node(EpisodeDetailsTestTags.PICKER_STYLE_SWITCH_TEST_TAG).captureToImage().toPixelMap()
        val column = if (chosen == EpisodePickerStyle.NUMBERS) pixels.width / 4 else pixels.width * 3 / 4
        val textFreeRow = (0 until pixels.height).first { pixels[column, it] == pixels[column, it + 1] && it > pixels.height / 8 }
        val fill = pixels[column, textFreeRow]
        val rows = (0 until pixels.height).filter { pixels[column, it] == fill }
        val columns = (0 until pixels.width).filter { pixels[it, pixels.height / 2] == fill }

        val top = rows.first().toFloat()
        val bottom = (pixels.height - 1 - rows.last()).toFloat()
        val side = if (chosen == EpisodePickerStyle.NUMBERS) columns.first() else pixels.width - 1 - columns.last()

        bottom shouldBe top.plusOrMinus(1f)
        side.toFloat() shouldBe top.plusOrMinus(1f)
    }

    private fun cellTop(episodeId: Long) = node(EpisodeDetailsTestTags.pickerEpisode(episodeId)).fetchSemanticsNode().positionInRoot.y

    private fun cellInWindow(episodeId: Long) = node(EpisodeDetailsTestTags.pickerEpisode(episodeId)).fetchSemanticsNode().boundsInWindow

    private fun cellColor(episodeId: Long) = node(EpisodeDetailsTestTags.pickerEpisode(episodeId))
        .captureToImage()
        .toPixelMap()
        .let { it[it.width / 4, it.height / 4] }
}
