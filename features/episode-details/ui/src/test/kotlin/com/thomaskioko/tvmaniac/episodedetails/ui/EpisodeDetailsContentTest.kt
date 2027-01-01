package com.thomaskioko.tvmaniac.episodedetails.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.SystemClock
import android.provider.Settings
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ScrollWheel
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import coil.Coil
import coil.EventListener
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Size
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePageModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.RemoveWatchConfirmation
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowDialog
import java.io.IOException
import kotlin.math.abs

private const val SCREEN = "w412dp-h2000dp-420dpi"
private const val LONG_TITLE = "A much longer title of the other page"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = SCREEN)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class EpisodeDetailsContentTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<EpisodeDetailsAction>()
    private var state by mutableStateOf(EpisodeDetailsState())
    private val heldImage = CompletableDeferred<Unit>()

    @Before
    fun loadWhiteImages() {
        loadImages()
    }

    @After
    fun resetImages() {
        Coil.reset()
    }

    @Test
    fun `should select the next episode once given the image row is swiped`() {
        show(previewState)

        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3))
    }

    @Test
    fun `should select the previous episode once given the image row is swiped back`() {
        show(previewState)

        pager().performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(1))
    }

    @Test
    fun `should send one selection given the screen follows each swipe`() {
        show(previewState, followSelection = true)

        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3))
        assertCentered(3)
    }

    @Test
    fun `should select only the last page given two quick swipes`() {
        show(previewState.copy(selectedEpisodeId = 1), followSelection = true)

        composeTestRule.mainClock.autoAdvance = false
        pager().performTouchInput { swipeLeft(startX = width * 0.8f, endX = width * 0.2f, durationMillis = 100) }
        composeTestRule.mainClock.advanceTimeBy(32)
        pager().performTouchInput { swipeLeft(startX = width * 0.8f, endX = width * 0.2f, durationMillis = 100) }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3))
        assertCentered(3)
    }

    @Test
    fun `should select one episode ahead given a swipe over the whole width`() {
        show(previewState.copy(selectedEpisodeId = 3, episodes = pages(1, 2, 3, 4, 5)))

        listOf(100L, 300L, 1_500L).forEach { duration ->
            actions.clear()
            state = state.copy(selectedEpisodeId = 3)
            composeTestRule.waitForIdle()

            pager().performTouchInput { swipeLeft(startX = width - 1f, endX = 1f, durationMillis = duration) }
            composeTestRule.waitForIdle()

            actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(4))
            state = state.copy(selectedEpisodeId = 4)
            composeTestRule.waitForIdle()
            assertCentered(4)
        }
    }

    @Test
    fun `should select one episode back given a swipe over the whole width`() {
        show(previewState.copy(selectedEpisodeId = 3, episodes = pages(1, 2, 3, 4, 5)))

        listOf(100L, 300L, 1_500L).forEach { duration ->
            actions.clear()
            state = state.copy(selectedEpisodeId = 3)
            composeTestRule.waitForIdle()

            pager().performTouchInput { swipeRight(startX = 1f, endX = width - 1f, durationMillis = duration) }
            composeTestRule.waitForIdle()

            actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(2))
            state = state.copy(selectedEpisodeId = 2)
            composeTestRule.waitForIdle()
            assertCentered(2)
        }
    }

    @Test
    fun `should select the next episode given the finger stops far beyond it before the release`() {
        show(previewState.copy(selectedEpisodeId = 3, episodes = pages(1, 2, 3, 4, 5)))

        listOf(0.84f, 0.86f, 0.88f, 0.9f, 0.92f, 0.94f, 0.96f, 0.98f).forEach { travel ->
            listOf(-1f to 4L, 1f to 2L).forEach { (direction, expected) ->
                actions.clear()
                state = state.copy(selectedEpisodeId = 3)
                composeTestRule.waitForIdle()

                pager().performTouchInput {
                    down(Offset(if (direction < 0) width - 1f else 1f, centerY))
                    repeat(20) { moveBy(Offset(direction * width * travel / 20, 0f)) }
                    advanceEventTime(500)
                    move()
                    up()
                }
                composeTestRule.waitForIdle()

                actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(expected))
                state = state.copy(selectedEpisodeId = expected)
                composeTestRule.waitForIdle()
                assertCentered(expected)
            }
        }
    }

    @Test
    fun `should move one episode for each swipe given a right to left layout`() {
        show(previewState.copy(selectedEpisodeId = 3, episodes = pages(1, 2, 3, 4, 5)), layoutDirection = LayoutDirection.Rtl)

        listOf(100L, 300L, 1_500L).forEach { duration ->
            actions.clear()
            state = state.copy(selectedEpisodeId = 3)
            composeTestRule.waitForIdle()
            pager().performTouchInput { swipeRight(startX = 1f, endX = width - 1f, durationMillis = duration) }
            composeTestRule.waitForIdle()

            state = state.copy(selectedEpisodeId = 4)
            composeTestRule.waitForIdle()
            assertCentered(4)
            pager().performTouchInput { swipeLeft(startX = width - 1f, endX = 1f, durationMillis = duration) }
            composeTestRule.waitForIdle()

            actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(4), EpisodeDetailsAction.EpisodeSelected(3))
        }
    }

    @Test
    fun `should move on with a mouse wheel given the row was swiped before`() {
        show(previewState.copy(selectedEpisodeId = 1, episodes = pages(1, 2, 3, 4, 5)), followSelection = true)
        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(2))

        pager().performMouseInput {
            moveTo(center)
            repeat(5) { scroll(1f, ScrollWheel.Horizontal) }
        }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(2), EpisodeDetailsAction.EpisodeSelected(3))
        assertCentered(3)
    }

    @Test
    fun `should return to the episode given a second swipe turns back before the first one ends`() {
        show(previewState.copy(selectedEpisodeId = 2, episodes = pages(1, 2, 3, 4, 5)), followSelection = true)

        composeTestRule.mainClock.autoAdvance = false
        pager().performTouchInput { swipeLeft(startX = width * 0.8f, endX = width * 0.2f, durationMillis = 100) }
        composeTestRule.mainClock.advanceTimeBy(32)
        pager().performTouchInput { swipeRight(startX = width * 0.2f, endX = width * 0.8f, durationMillis = 100) }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        actions.shouldBeEmpty()
        assertCentered(2)
    }

    @Test
    fun `should show the selected page and send nothing given it is not the first`() {
        show(previewState.copy(selectedEpisodeId = 3))

        composeTestRule.waitForIdle()

        assertCentered(3)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should move to the episode and send nothing given the selection changes outside`() {
        show(previewState)

        state = state.copy(selectedEpisodeId = 1)
        composeTestRule.waitForIdle()

        assertCentered(1)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should follow the episode and send nothing given the season changes`() {
        show(previewState.copy(selectedEpisodeId = 3))

        state = state.copy(selectedEpisodeId = 101, episodes = pages(100, 101, 102))
        composeTestRule.waitForIdle()

        assertCentered(101)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should show the new episode and send nothing given a far jump in the season and to another one`() {
        show(previewState.copy(selectedEpisodeId = 1, episodes = pages(1, 2, 3, 4, 5, 6, 7, 8, 9)))

        state = state.copy(selectedEpisodeId = 9)
        composeTestRule.waitForIdle()

        assertCentered(9)
        state = state.copy(selectedEpisodeId = 105, episodes = pages(101, 102, 103, 104, 105, 106))
        composeTestRule.waitForIdle()

        assertCentered(105)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should show the episode and send nothing given the next season loads first`() {
        show(previewState.copy(selectedEpisodeId = 3))

        state = state.copy(selectedEpisodeId = 101, episodes = persistentListOf(), episode = null, isLoading = true)
        composeTestRule.waitForIdle()
        state = previewState.copy(selectedEpisodeId = 101, episodes = pages(100, 101))
        composeTestRule.waitForIdle()

        assertCentered(101)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should stay on the episode and send nothing given an episode is added before it`() {
        show(previewState)

        state = state.copy(episodes = pages(9, 1, 2, 3))
        composeTestRule.waitForIdle()

        assertCentered(2)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should show no image row and send nothing given there are no episodes`() {
        show(previewState.copy(episodes = persistentListOf()))

        composeTestRule.waitForIdle()

        pager().assertDoesNotExist()
        actions.shouldBeEmpty()
    }

    @Test
    fun `should offer the next and the previous episode to a screen reader`() {
        show(previewState)

        customActions().shouldContainExactly("Next episode", "Previous episode")
        runCustomAction("Next episode")
        runCustomAction("Previous episode")

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3), EpisodeDetailsAction.EpisodeSelected(1))
    }

    @Test
    fun `should offer only the next episode given the first one is selected`() {
        show(previewState.copy(selectedEpisodeId = 1))

        customActions().shouldContainExactly("Next episode")
    }

    @Test
    fun `should offer only the previous episode given the last one is selected`() {
        show(previewState.copy(selectedEpisodeId = 3))

        customActions().shouldContainExactly("Previous episode")
    }

    @Test
    fun `should send nothing given the old rate button is tapped while the text fades`() {
        show(previewWatchedState)

        changeWithoutFinishingAnimations {
            it.copy(
                selectedEpisodeId = 3,
                episode = previewEpisode.copy(title = "A title that is long enough to take a second and a third line on a phone screen"),
            )
        }
        composeTestRule.onNodeWithText("Rate · 8").performClick()

        actions.shouldBeEmpty()
    }

    @Test
    fun `should send nothing given the old watch again or cast card is tapped while the text fades`() {
        show(previewWatchedState)

        changeToAnEpisodeWithNoSections()
        tap(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG)
        tap(EpisodeDetailsTestTags.castCard(11))

        actions.shouldBeEmpty()
    }

    @Test
    fun `should not open the old watch menu given it is tapped while the text fades`() {
        show(singleWatchState())

        changeToAnEpisodeWithNoSections()
        composeTestRule.onNodeWithContentDescription("More").performClick()
        repeat(2) { composeTestRule.mainClock.advanceTimeByFrame() }

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should close the open watch menu given the episode changes`() {
        show(singleWatchState())
        composeTestRule.onNodeWithContentDescription("More").performClick()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG).assertIsDisplayed()

        changeToAnEpisodeWithNoSections()
        composeTestRule.mainClock.advanceTimeBy(130)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should keep the watch menu closed given the first episode returns while its text fades`() {
        val first = singleWatchState()
        show(first)
        composeTestRule.onNodeWithContentDescription("More").performClick()

        changeToAnEpisodeWithNoSections()
        changeWithoutFinishingAnimations { first }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("More").assertIsDisplayed()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should open the watch menu given the text of the next episode is on screen`() {
        show(singleWatchState())

        state = state.copy(selectedEpisodeId = 3)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("More").performClick()
        tap(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchClicked)
    }

    @Test
    fun `should select an episode of the new season given the season changes at the same place`() {
        show(previewState)

        state = state.copy(selectedEpisodeId = 101, episodes = pages(100, 101, 102))
        composeTestRule.waitForIdle()
        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(102))
    }

    @Test
    fun `should center the page and send the next swipe given the screen is restored during a drag`() {
        val restorationTester = StateRestorationTester(composeTestRule)
        state = previewState
        restorationTester.setContent { Screen(followSelection = true) }

        dragToTheNextPage(fraction = 0.2f)
        restorationTester.emulateSavedInstanceStateRestore()
        pager().performTouchInput { cancel() }
        composeTestRule.waitForIdle()
        assertCentered(2)
        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertCentered(3)
        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(3))
    }

    @Test
    fun `should move to the episode and send nothing given the selection changes outside during a drag`() {
        show(previewState)

        dragToTheNextPage(fraction = 0.4f)
        state = state.copy(selectedEpisodeId = 1)
        composeTestRule.waitForIdle()
        pager().performTouchInput {
            moveBy(Offset(-width * 0.3f, 0f))
            up()
        }
        composeTestRule.waitForIdle()

        assertCentered(1)
        actions.shouldBeEmpty()
    }

    @Test
    fun `should keep the drag given the selection catches up with the page it leaves`() {
        show(previewState.copy(selectedEpisodeId = 1))
        pager().performTouchInput { swipeLeft(startX = width * 0.8f, endX = width * 0.2f) }
        composeTestRule.waitForIdle()

        dragToTheNextPage(fraction = 0.6f)
        state = state.copy(selectedEpisodeId = 2)
        composeTestRule.waitForIdle()
        pager().performTouchInput { up() }
        composeTestRule.waitForIdle()

        assertCentered(3)
        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(2), EpisodeDetailsAction.EpisodeSelected(3))
    }

    @Test
    fun `should move to the episode without an animation given the selection changes outside`() {
        show(previewState)

        changeWithoutFinishingAnimations { it.copy(selectedEpisodeId = 1) }

        assertCentered(1)
    }

    @Test
    fun `should show the selected page in the first frame given it is not the first`() {
        val requested = mutableListOf<Any>()
        Coil.setImageLoader(
            ImageLoader.Builder(composeTestRule.activity)
                .eventListener(
                    object : EventListener {
                        override fun onStart(request: ImageRequest) {
                            requested.add(request.data)
                        }
                    },
                )
                .build(),
        )

        show(previewState.copy(selectedEpisodeId = 3))
        composeTestRule.waitForIdle()
        Coil.reset()

        requested shouldContain "/third.jpg"
        requested shouldNotContain "/first.jpg"
    }

    @Test
    fun `should show 16dp of the image on each side of the selected one`() {
        show(previewState)

        val screenWidth = composeTestRule.onRoot().getUnclippedBoundsInRoot().right

        bounds(EpisodeDetailsTestTags.episodePage(1)).right.value shouldBe (16f plusOrMinus 0.5f)
        (screenWidth - bounds(EpisodeDetailsTestTags.episodePage(3)).left).value shouldBe (16f plusOrMinus 0.5f)
    }

    @Test
    fun `should name the image row by its season given the episode is not read yet`() {
        show(previewState.copy(selectedEpisodeId = 3, episode = null))

        pager().assertContentDescriptionEquals("Season 2 episodes")
    }

    @Test
    fun `should center the show name given the back button is beside it`() {
        show(previewState)

        val title = bounds(EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG)
        val screen = composeTestRule.onRoot().getUnclippedBoundsInRoot()

        ((title.left + title.right) / 2).value shouldBe ((screen.right / 2).value plusOrMinus 1f)
    }

    @Test
    fun `should draw a circle behind the back button given the page has an image`() {
        show(previewState)

        val pixels = composeTestRule.onRoot().captureToImage().toPixelMap()
        val button = composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG).fetchSemanticsNode().boundsInRoot
        val aboveArrow = (button.center.y - with(composeTestRule.density) { 15.dp.toPx() }).toInt()

        pixels[button.center.x.toInt(), aboveArrow] shouldNotBe pixels[pixels.width - 4, aboveArrow]
    }

    @Test
    fun `should cut the show name on one line given it is too long`() {
        val showName = "The Lord of the Rings: The Rings of Power"

        show(previewState.copy(showName = showName), fontScale = 2f)

        val title = composeTestRule.onNodeWithText(showName, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        title.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val node = title.fetchSemanticsNode()

        layout.lineCount shouldBe 1
        layout.isLineEllipsized(0) shouldBe true
        node.boundsInRoot.height shouldBe node.size.height.toFloat()
    }

    @Test
    fun `should keep no empty area given the next episode fails to load`() {
        show(previewState)
        val top = seasonLinkTop()

        state = state.copy(
            selectedEpisodeId = 3,
            episode = null,
            cast = persistentListOf(),
            crew = persistentListOf(),
            loadError = "Offline",
        )
        composeTestRule.waitForIdle()

        seasonLinkTop() shouldBeLessThan top
    }

    @Test
    fun `should keep the image row and offer a retry given a load fails before the episode is read`() {
        show(previewErrorWithoutEpisodeState)

        pager().assertIsDisplayed()
        composeTestRule.onNodeWithText("Something went wrong. Please try again.").assertIsDisplayed()
        titles().assertCountEquals(0)
        tap(EpisodeDetailsTestTags.RETRY_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RetryClicked)
    }

    @Test
    fun `should keep the episode and offer a retry given a load fails with no image row`() {
        show(previewErrorWithoutPagesState)

        pager().assertDoesNotExist()
        composeTestRule.onNodeWithText("Something went wrong. Please try again.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Watch It All Burn").assertIsDisplayed()
        tap(EpisodeDetailsTestTags.RETRY_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RetryClicked)
    }

    @Test
    fun `should offer no other watch given the episode cannot be watched again`() {
        show(previewWatchedState.copy(canWatchAgain = false))

        composeTestRule.onNodeWithText("Watch history").assertIsDisplayed()
        composeTestRule.onNodeWithText("First watch").assertIsDisplayed()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should keep the watch given a tap outside the dialog`() {
        show(previewWatchedState.copy(removeWatchConfirmation = confirmation))

        composeTestRule.runOnUiThread {
            val dialog = ShadowDialog.getLatestDialog()
            val time = SystemClock.uptimeMillis()
            listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
                val event = MotionEvent.obtain(time, time, action, 1f, 1f, 0)
                dialog.dispatchTouchEvent(event)
                event.recycle()
            }
        }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchDismissed)
    }

    @Test
    fun `should return to the first episode given next and then previous on a screen reader`() {
        show(previewState.copy(selectedEpisodeId = 1), followSelection = true)

        runCustomAction("Next episode")
        composeTestRule.waitForIdle()
        assertCentered(2)
        runCustomAction("Previous episode")
        composeTestRule.waitForIdle()

        assertCentered(1)
        actions.shouldContainExactly(EpisodeDetailsAction.EpisodeSelected(2), EpisodeDetailsAction.EpisodeSelected(1))
    }

    @Config(sdk = [29])
    @Test
    fun `should hide the images of unwatched episodes given Hide Spoilers is on`() {
        var hideSpoilers by mutableStateOf(false)
        state = previewState
        composeTestRule.setContent {
            CompositionLocalProvider(LocalBlurUnwatchedEnabled provides hideSpoilers) { Screen() }
        }
        val shown = pageColor(2)

        hideSpoilers = true
        composeTestRule.waitForIdle()

        pageColor(2) shouldNotBe shown
    }

    @Test
    fun `should mark the section titles as headings`() {
        show(previewWatchedState)

        listOf("Watch history", "About this episode", "Cast", "Crew").forEach { title ->
            composeTestRule.onNodeWithText(title).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }
    }

    @Test
    fun `should give each control a touch target of 48dp`() {
        show(previewWatchedState.copy(adjacentSeason = previewLastEpisodeState.adjacentSeason, loadError = "Offline"))

        val tooSmall = listOf(
            EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG,
            EpisodeDetailsTestTags.PILL_TEST_TAG,
            EpisodeDetailsTestTags.RETRY_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.watchMenuButton("first"),
            EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.castCard(10),
            EpisodeDetailsTestTags.castCard(11),
            EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG,
            EpisodeDetailsTestTags.ADJACENT_SEASON_TEST_TAG,
        ).filter { tag ->
            val layout = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().layoutInfo
            val minimum = with(layout.density) { 47.5.dp.toPx() }

            layout.width < minimum || layout.height < minimum
        }

        tooSmall.shouldBeEmpty()
    }

    @Test
    fun `should send back given the back button is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.BackClicked)
    }

    @Test
    fun `should open the show given its name is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.ShowClicked)
    }

    @Test
    fun `should show and hide the refreshing indicator given the episode starts and stops refreshing`() {
        show(previewState)
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REFRESHING_TEST_TAG).assertDoesNotExist()

        state = previewState.copy(isRefreshing = true)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REFRESHING_TEST_TAG)
            .assertContentDescriptionEquals("Refreshing")
            .assertHasNoClickAction()

        state = previewState
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REFRESHING_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should keep a long show name in the center given the refreshing indicator shows`() {
        val refreshing = previewState.copy(showName = "The Lord of the Rings: The Rings of Power", isRefreshing = true)
        show(refreshing.copy(isRefreshing = false), fontScale = 2f)
        val before = bounds(EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG)

        state = refreshing
        composeTestRule.waitForIdle()
        val title = bounds(EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG)
        val screen = composeTestRule.onRoot().getUnclippedBoundsInRoot()

        title shouldBe before
        ((title.left + title.right) / 2).value shouldBe ((screen.right / 2).value plusOrMinus 1f)

        tap(EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG)
        actions.shouldContainExactly(EpisodeDetailsAction.ShowClicked)
    }

    @Test
    fun `should toggle the watch given the check button is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.CheckClicked)
    }

    @Test
    fun `should ask for a date given the check button is held`() {
        show(previewState)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG).performTouchInput { longClick() }

        actions.shouldContainExactly(EpisodeDetailsAction.CheckHeld)
    }

    @Test
    fun `should disable the check button given the episode is saving`() {
        show(previewState.copy(episode = previewEpisode.copy(isUpdating = true)))

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG).assertIsNotEnabled()
    }

    @Test
    fun `should show progress only while the episode is saving`() {
        show(previewState)
        composeTestRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true).assertDoesNotExist()

        changeWithoutFinishingAnimations { it.copy(episode = previewEpisode.copy(isUpdating = true)) }

        composeTestRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `should open the rating given rate is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RatingClicked)
    }

    @Test
    fun `should show the rating of the viewer given the episode is rated`() {
        show(previewWatchedState)

        composeTestRule.onNodeWithText("Rate · 8").assertIsDisplayed()
    }

    @Test
    fun `should change the date given the menu item is tapped for a single watch`() {
        show(singleWatchState())

        tap(EpisodeDetailsTestTags.watchMenuButton("first"))
        tap(EpisodeDetailsTestTags.CHANGE_DATE_MENU_ITEM_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.ChangeDateClicked)
    }

    @Test
    fun `should remove the watch given remove from history is tapped`() {
        show(singleWatchState())

        tap(EpisodeDetailsTestTags.watchMenuButton("first"))
        tap(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchClicked)
    }

    @Test
    fun `should not offer a date change given the episode has two watches`() {
        show(previewWatchedState)

        tap(EpisodeDetailsTestTags.watchMenuButton("first"))

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.CHANGE_DATE_MENU_ITEM_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should add a watch given watch again is tapped`() {
        show(previewWatchedState)

        tap(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.WatchAgainClicked)
    }

    @Test
    fun `should show no watch history given there is nothing in it`() {
        show(previewState)

        composeTestRule.onNodeWithText("Watch history").assertDoesNotExist()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should confirm the removal given yes is tapped`() {
        show(previewWatchedState.copy(removeWatchConfirmation = confirmation))

        tap(EpisodeDetailsTestTags.REMOVE_WATCH_CONFIRM_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchConfirmed)
    }

    @Test
    fun `should keep the watch given no is tapped`() {
        show(previewWatchedState.copy(removeWatchConfirmation = confirmation))

        tap(EpisodeDetailsTestTags.REMOVE_WATCH_DISMISS_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchDismissed)
    }

    @Test
    fun `should keep the watch given the dialog is closed with back`() {
        show(previewWatchedState.copy(removeWatchConfirmation = confirmation))

        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()

        actions.shouldContainExactly(EpisodeDetailsAction.RemoveWatchDismissed)
    }

    @Test
    fun `should open the person given a cast card is tapped`() {
        show(previewState)

        composeTestRule.onNodeWithText("Hailee Steinfeld").performClick()

        actions.shouldContainExactly(EpisodeDetailsAction.PersonClicked(10))
    }

    @Test
    fun `should list the names of each job on one line given one person has two jobs`() {
        show(previewState)

        composeTestRule.onNodeWithText("Director: Arnaud Delord, Pascal Charrue").assertIsDisplayed()
        composeTestRule.onNodeWithText("Writer: Amanda Overton, Pascal Charrue").assertIsDisplayed()
    }

    @Test
    fun `should open the season given the season link is tapped`() {
        show(previewState)

        tap(EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.SeasonClicked)
    }

    @Test
    fun `should go to the next season given its card is tapped`() {
        show(previewLastEpisodeState)

        tap(EpisodeDetailsTestTags.ADJACENT_SEASON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.AdjacentSeasonClicked)
    }

    @Test
    fun `should load again given retry is tapped and nothing is saved`() {
        show(previewErrorState)

        composeTestRule.onNodeWithText("Retry").performClick()

        actions.shouldContainExactly(EpisodeDetailsAction.RetryClicked)
    }

    @Test
    fun `should keep the image row and offer a retry given a load fails over saved data`() {
        show(previewInlineErrorState)

        pager().assertIsDisplayed()
        composeTestRule.onNodeWithText("Watch It All Burn").assertIsDisplayed()
        tap(EpisodeDetailsTestTags.RETRY_BUTTON_TEST_TAG)

        actions.shouldContainExactly(EpisodeDetailsAction.RetryClicked)
    }

    @Test
    fun `should show the loading indicator given nothing is loaded yet`() {
        show(previewLoadingState)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.LOADING_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun `should report the message as shown given it times out`() {
        show(previewState.copy(message = UiMessage(message = "Couldn't mark it watched.", id = 7)))

        composeTestRule.mainClock.advanceTimeBy(11_000)

        actions.shouldContainExactly(EpisodeDetailsAction.MessageShown(7))
    }

    @Test
    fun `should remove the old text and keep its place given the next episode is loading`() {
        show(previewState)
        val top = seasonLinkTop()

        state = state.copy(selectedEpisodeId = 3, episode = null, cast = persistentListOf(), crew = persistentListOf())
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Watch It All Burn").assertDoesNotExist()
        pager().assertIsDisplayed()
        seasonLinkTop() shouldBe top
    }

    @Test
    fun `should fade the text given another episode is shown`() {
        show(previewState)

        changeEpisodeWithoutAdvancing()

        titles().assertCountEquals(2)
        composeTestRule.onNodeWithText("Next title").assertExists()
    }

    @Test
    fun `should change the text at once given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show(previewState)

        changeEpisodeWithoutAdvancing()

        titles().assertCountEquals(1)
        composeTestRule.onNodeWithText("Next title").assertExists()
    }

    @Test
    fun `should not fade the text given only the save state changes`() {
        show(previewState)

        changeWithoutFinishingAnimations { it.copy(episode = previewEpisode.copy(isUpdating = true)) }

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG).assertIsNotEnabled()
        titles().assertCountEquals(1)
    }

    @Test
    fun `should show the score with the separator of the device`() {
        show(previewState.copy(episode = previewEpisode.copy(rating = 8.4)))

        composeTestRule.onNodeWithText("8.4/10").assertIsDisplayed()
        composeTestRule.onNodeWithText("37780 votes").assertIsDisplayed()
    }

    @Config(qualifiers = "de-$SCREEN")
    @Test
    fun `should show the score with a comma given a German device`() {
        show(previewState.copy(episode = previewEpisode.copy(rating = 8.4)))

        composeTestRule.onNodeWithText("8,4/10").assertIsDisplayed()
        composeTestRule.onNodeWithText("37780 votes").assertIsDisplayed()
    }

    @Test
    fun `should show no score row given the episode has no score`() {
        show(previewNoCreditsState)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.SCORE_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should describe the check icon given the episode is watched`() {
        show(previewWatchedState)

        composeTestRule.onNodeWithContentDescription("Watched S02E02").assertIsDisplayed()
    }

    @Test
    fun `should show no check icon given the episode is not watched`() {
        show(previewState)

        composeTestRule.onNodeWithContentDescription("Watched S02E02").assertDoesNotExist()
    }

    @Test
    fun `should leave 32dp between the back button and the image`() {
        show(previewState)

        val button = composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG)
            .fetchSemanticsNode()
            .touchBoundsInRoot
        val buttonBottom = with(composeTestRule.density) { button.bottom.toDp() }

        (bounds(EpisodeDetailsTestTags.episodePage(2)).top - buttonBottom).value shouldBe (32f plusOrMinus 0.5f)
    }

    @Test
    fun `should give the selected image all of the width but 24dp at each side`() {
        show(previewState)

        val screenWidth = composeTestRule.onRoot().getUnclippedBoundsInRoot().right
        val selected = bounds(EpisodeDetailsTestTags.episodePage(2))

        selected.left.value shouldBe (24f plusOrMinus 0.5f)
        (screenWidth - selected.right).value shouldBe (24f plusOrMinus 0.5f)
    }

    @Test
    fun `should show smaller images beside the selected one`() {
        show(previewState)

        val selected = bounds(EpisodeDetailsTestTags.episodePage(2))

        assertScale(episodeId = 1, scale = 0.88f, fullHeight = selected.height)
        assertScale(episodeId = 3, scale = 0.88f, fullHeight = selected.height)
        assertGap(left = 1, right = 2)
        assertGap(left = 2, right = 3)
    }

    @Test
    fun `should resize both images with the finger given a swipe is half way`() {
        show(previewState)
        val fullHeight = bounds(EpisodeDetailsTestTags.episodePage(2)).height

        pager().performTouchInput {
            down(center)
            moveBy(Offset(-(viewConfiguration.touchSlop + (width - 40.dp.toPx()) / 2), 0f))
        }
        composeTestRule.waitForIdle()

        assertScale(episodeId = 2, scale = 0.94f, fullHeight = fullHeight)
        assertScale(episodeId = 3, scale = 0.94f, fullHeight = fullHeight)
        assertGap(left = 2, right = 3)
    }

    @Test
    fun `should shrink the images toward the selected one given a right to left layout`() {
        show(previewState, layoutDirection = LayoutDirection.Rtl)

        assertGap(left = 3, right = 2)
        assertGap(left = 2, right = 1)
    }

    @Test
    fun `should draw the episode pill at least 44dp high`() {
        show(previewState)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.PILL_SHAPE_TEST_TAG, useUnmergedTree = true)
            .assertHeightIsAtLeast(44.dp)
    }

    @Test
    fun `should show the watched text once given the episode is watched`() {
        show(previewWatchedState)

        composeTestRule.onAllNodesWithText("Watched").assertCountEquals(1)
        composeTestRule.onNodeWithText("Watched").assertContentDescriptionEquals("Watched S02E02")
        composeTestRule.onAllNodesWithContentDescription("Watched S02E02").assertCountEquals(1)
    }

    @Test
    fun `should show no watched text given the episode is not watched`() {
        show(previewState)

        composeTestRule.onNodeWithText("Watched").assertDoesNotExist()
    }

    @Test
    fun `should show the page through the top bar`() {
        show(previewState)

        val pixels = composeTestRule.onRoot().captureToImage().toPixelMap()
        val button = composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG).fetchSemanticsNode().boundsInRoot
        val x = pixels.width - 4
        val belowBar = button.bottom + with(composeTestRule.density) { 16.dp.toPx() }

        pixels[x, button.center.y.toInt()] shouldBe pixels[x, belowBar.toInt()]
    }

    @Test
    fun `should show the selected image behind the page`() {
        show(previewState)

        backdrop(2).assertExists()
    }

    @Test
    fun `should fade the image behind the page given another episode is selected`() {
        show(previewState)

        changeEpisodeWithoutAdvancing()

        backdrop(2).assertExists()
        backdrop(3).assertExists()
    }

    @Test
    fun `should change the image behind the page at once given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show(previewState)

        changeEpisodeWithoutAdvancing()

        backdrop(2).assertDoesNotExist()
        backdrop(3).assertExists()
    }

    @Test
    fun `should read a small image for the page behind`() {
        val sizes = mutableListOf<Size>()
        val recorder = Interceptor { chain ->
            sizes.add(chain.size)
            chain.proceed(chain.request)
        }
        Coil.setImageLoader(ImageLoader.Builder(composeTestRule.activity).components { add(recorder) }.build())

        show(previewState)
        composeTestRule.waitForIdle()

        sizes shouldContain Size(48, 48)
    }

    @Config(sdk = [29])
    @Test
    fun `should show a flat page given Android cannot blur an image`() {
        show(previewState)

        backdrop(2).assertDoesNotExist()
    }

    @Test
    fun `should fade the text with the finger given the image row is dragged a quarter of a page`() {
        show(previewState)
        val atRest = titleInk()

        dragByPages(0.25f)

        (titleInk() / atRest) shouldBe (0.5f plusOrMinus 0.06f)
    }

    @Test
    fun `should hide the text given the image row is dragged past the middle`() {
        show(previewState)
        val atRest = titleInk()

        dragByPages(0.75f)

        (titleInk() / atRest) shouldBe (0f plusOrMinus 0.02f)
    }

    @Test
    fun `should show the old text again given the drag returns to the start`() {
        show(previewState)
        val atRest = titleInk()

        dragByPages(0.75f)
        pager().performTouchInput {
            moveBy(Offset((width - 40.dp.toPx()) * 0.75f, 0f))
            up()
        }
        composeTestRule.waitForIdle()

        (titleInk() / atRest) shouldBe (1f plusOrMinus 0.02f)
    }

    @Test
    fun `should not fade the text with the finger given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show(previewState)
        val atRest = titleInk()

        dragByPages(0.25f)

        (titleInk() / atRest) shouldBe (1f plusOrMinus 0.02f)
    }

    @Test
    fun `should hide the text past the middle given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show(previewState)
        val atRest = titleInk()

        dragByPages(0.75f)

        (titleInk() / atRest) shouldBe (0f plusOrMinus 0.02f)
    }

    @Test
    fun `should hide the text given the image row rests on another episode`() {
        show(previewState)
        val atRest = titleInk()

        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        (titleInk() / atRest) shouldBe (0f plusOrMinus 0.02f)
    }

    @Test
    fun `should never show the old text under the new image`() {
        show(previewState)
        val oldTitleEnd = 0.8f
        titleInk(from = oldTitleEnd) shouldBeGreaterThan 0.3f

        changeWithoutFinishingAnimations { it.copy(selectedEpisodeId = 3, episode = previewEpisode.copy(title = "Next")) }

        titleInk(from = oldTitleEnd) shouldBe (0f plusOrMinus 0.02f)
    }

    @Config(qualifiers = "w412dp-h500dp-420dpi")
    @Test
    fun `should show the text given the episode changes while the image row is scrolled away`() {
        show(previewState)
        composeTestRule.onAllNodes(hasScrollToNodeAction())[0].performScrollToIndex(1)
        composeTestRule.waitForIdle()
        val atRest = titleInk()

        state = state.copy(selectedEpisodeId = 3)
        composeTestRule.waitForIdle()

        (titleInk() / atRest) shouldBe (1f plusOrMinus 0.02f)
    }

    @Test
    fun `should cover the image with black given the dark theme`() {
        show(previewState, appTheme = Theme.DARK_THEME)
        composeTestRule.waitForIdle()

        pageMargin().red shouldBe (0.24f plusOrMinus 0.02f)
        pageMargin().blue shouldBe (0.24f plusOrMinus 0.02f)
    }

    @Test
    fun `should show the overview in grey given the dark theme`() {
        show(previewState, appTheme = Theme.DARK_THEME)

        val pixels = composeTestRule.onNodeWithText(previewEpisode.overview.orEmpty()).captureToImage().toPixelMap()
        var brightest = 0f
        for (x in 0 until pixels.width) {
            for (y in 0 until pixels.height) brightest = maxOf(brightest, pixels[x, y].red)
        }

        brightest shouldBeLessThan 0.75f
    }

    @Test
    fun `should keep the old image behind the page until the new one is ready`() {
        loadImages(held = "/third.jpg")
        show(previewState)
        composeTestRule.waitForIdle()

        state = state.copy(selectedEpisodeId = 3)
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()

        backdrop(2).assertExists()
        backdrop(3).assertDoesNotExist()
        heldImage.complete(Unit)
        composeTestRule.waitForIdle()

        backdrop(3).assertExists()
        backdrop(2).assertDoesNotExist()
    }

    @Test
    fun `should show a flat page given the selected episode has no image`() {
        show(previewState)
        composeTestRule.waitForIdle()

        state = state.copy(episodes = previewPages.map { if (it.id == 3L) it.copy(imageUrl = null) else it }.toImmutableList())
        composeTestRule.waitForIdle()
        state = state.copy(selectedEpisodeId = 3)
        composeTestRule.waitForIdle()

        backdrop(2).assertDoesNotExist()
        backdrop(3).assertDoesNotExist()
    }

    @Test
    fun `should show the text given another episode of the row or of another season is picked`() {
        show(previewState)
        val atRest = titleInk()

        listOf(previewState.copy(selectedEpisodeId = 3), previewState.copy(selectedEpisodeId = 31, episodes = pages(30, 31)))
            .forEach { picked ->
                state = picked
                composeTestRule.waitForIdle()

                (titleInk() / atRest) shouldBe (1f plusOrMinus 0.02f)
            }
    }

    @Test
    fun `should keep the old image behind the page given the next episode list is still loading`() {
        show(previewState)
        composeTestRule.waitForIdle()

        state = state.copy(selectedEpisodeId = 99, episodes = persistentListOf(), episode = null, isLoading = true)
        composeTestRule.mainClock.advanceTimeBy(1_000)

        backdrop(2).assertExists()
    }

    @Test
    fun `should show a flat page given the selected episode fails to load`() {
        show(previewState)
        composeTestRule.waitForIdle()

        state = state.copy(selectedEpisodeId = 99, episodes = persistentListOf(), episode = null, loadError = "Offline")
        composeTestRule.waitForIdle()

        backdrop(2).assertDoesNotExist()
    }

    @Test
    fun `should show a flat page given the image of the selected episode cannot load`() {
        loadImages(broken = "/third.jpg")
        show(previewState)
        composeTestRule.waitForIdle()

        state = state.copy(selectedEpisodeId = 3)
        composeTestRule.waitForIdle()

        backdrop(2).assertDoesNotExist()
        backdrop(3).assertDoesNotExist()
    }

    @Test
    fun `should show both texts at their strength given the image row is between two pages`() {
        show(crossFadeState())
        val rect = bounds(EpisodeDetailsTestTags.TITLE_TEST_TAG)
        val watched = watchedBounds()
        val rightOfTitle = DpRect(rect.right + 16.dp, rect.top, 396.dp, rect.bottom)
        val selectedAtRest = ink(watched)
        val fullInk = ink(rect)

        dragByPages(0.25f)

        (ink(watched) / selectedAtRest) shouldBe (0.75f plusOrMinus 0.06f)
        (ink(rightOfTitle) / fullInk) shouldBe (0.25f plusOrMinus 0.06f)

        pager().performTouchInput { moveBy(Offset(-(width - 40.dp.toPx()) * 0.25f, 0f)) }
        composeTestRule.waitForIdle()

        (ink(watched) / selectedAtRest) shouldBe (0.5f plusOrMinus 0.06f)
        (ink(rightOfTitle) / fullInk) shouldBe (0.5f plusOrMinus 0.06f)
    }

    @Test
    fun `should show the text of the page under the finger given quick swipes with no new selection`() {
        val state = previewState.copy(episodes = pagesWithInfo(1, 2, 3, 4, 5, title = { if (it == 4L) LONG_TITLE else "Up" }))
        show(state.copy(episode = previewEpisode.copy(title = "Up")))
        val title = bounds(EpisodeDetailsTestTags.TITLE_TEST_TAG)
        val rightOfTitle = DpRect(title.right + 16.dp, title.top, 396.dp, title.bottom)
        val fullInk = ink(title)

        dragByPages(2f)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.pageText(4)).assertExists()
        (ink(rightOfTitle) / fullInk) shouldBe (1f plusOrMinus 0.06f)
    }

    @Test
    fun `should not move or fade the text given the selection arrives`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, title = { "Page $it" })))
        val area = DpRect(0.dp, bounds(EpisodeDetailsTestTags.PILL_TEST_TAG).top, 412.dp, bounds(EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG).bottom)

        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        val beforeSelection = pixels(area)

        changeWithoutFinishingAnimations {
            it.copy(selectedEpisodeId = 3, episode = null, cast = persistentListOf(), crew = persistentListOf())
        }

        pixels(area) shouldMatch beforeSelection

        changeWithoutFinishingAnimations { it.copy(episode = pageInfo(3, "Page 3")) }

        pixels(area) shouldMatch beforeSelection
    }

    @Test
    fun `should not fade the overview given the new episode is read as soon as the selection arrives`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, title = { "Page $it" })))
        val buttons = bounds(EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG)
        val area = DpRect(0.dp, bounds(EpisodeDetailsTestTags.PILL_TEST_TAG).top, 412.dp, buttons.bottom + 100.dp)
        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        val beforeSelection = pixels(area)

        changeWithoutFinishingAnimations {
            it.copy(selectedEpisodeId = 3, episode = pageInfo(3, "Page 3"), cast = persistentListOf(), crew = persistentListOf())
        }

        pixels(area) shouldMatch beforeSelection
    }

    @Test
    fun `should fade in the text given the selection arrives at a page with no text`() {
        show(previewState)
        val fullInk = titleInk()
        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        changeWithoutFinishingAnimations { it.copy(selectedEpisodeId = 3, episode = previewEpisode) }

        (titleInk() / fullInk) shouldBeLessThan 0.6f
    }

    @Test
    fun `should keep the text of the page given the new episode is still loading`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, title = { "Page $it" })))

        state = state.copy(selectedEpisodeId = 3, episode = null, cast = persistentListOf(), crew = persistentListOf())
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Page 3").assertIsDisplayed()
        composeTestRule.onNodeWithText("Overview of Page 3").assertIsDisplayed()
        composeTestRule.onNodeWithText("Watch history").assertDoesNotExist()
    }

    @Test
    fun `should show the text of the next page given the selected episode could not be loaded`() {
        val pages = pagesWithInfo(1, 2, 3, title = { "Page $it" }).map { if (it.id == 2L) it.copy(info = null) else it }
        show(previewErrorWithoutEpisodeState.copy(episodes = pages.toImmutableList()))

        dragByPages(0.75f)

        ink(bounds(EpisodeDetailsTestTags.pageText(3))) shouldBeGreaterThan 0.3f
    }

    @Test
    fun `should say the watched state of the page given the new episode is still loading`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, isWatched = true, title = { "Page $it" })))

        state = state.copy(selectedEpisodeId = 3, episode = null, cast = persistentListOf(), crew = persistentListOf())
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Mark unwatched").assertIsDisplayed()
        composeTestRule.onNodeWithText("Overview of Page 3").assertDoesNotExist()
    }

    @Test
    fun `should leave out the overview given the next page is watched`() {
        val watched = previewState.copy(episodes = pagesWithInfo(1, 2, 3, isWatched = true, title = { "Page $it" }))
        show(watched)
        val buttons = bounds(EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG)
        val below = DpRect(0.dp, buttons.bottom + 8.dp, 412.dp, buttons.bottom + 120.dp)

        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.pageText(3)).assertExists()
        ink(below) shouldBe (0f plusOrMinus 0.02f)

        state = watched.copy(episodes = pagesWithInfo(1, 2, 3, title = { "Page $it" }))
        composeTestRule.waitForIdle()

        ink(below) shouldBeGreaterThan 0.3f
    }

    @Test
    fun `should send nothing given the buttons of the next page are tapped`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, title = { "Page $it" })))
        val targets = listOf(
            EpisodeDetailsTestTags.RATE_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG,
            EpisodeDetailsTestTags.PILL_TEST_TAG,
        ).map { bounds(it) }
        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        actions.clear()

        targets.forEach { target ->
            composeTestRule.onRoot().performTouchInput {
                click(Offset((target.left + target.right).toPx() / 2, (target.top + target.bottom).toPx() / 2))
            }
        }
        composeTestRule.waitForIdle()

        actions.shouldBeEmpty()
    }

    @Test
    fun `should read each text one time to a screen reader given the image row is between two pages`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, title = { "Page $it" })))

        dragByPages(0.5f)

        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.pageText(3)).assertExists()
        composeTestRule.onNodeWithText("Page 3").assertDoesNotExist()
        titles().assertCountEquals(1)
    }

    @Test
    fun `should compose the text of the next page only while the image row moves`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, title = { "Page $it" })))
        val next = composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.pageText(3))

        next.assertDoesNotExist()
        dragByPages(0.25f)
        next.assertExists()

        pager().performTouchInput {
            moveBy(Offset((width - 40.dp.toPx()) * 0.25f, 0f))
            up()
        }
        composeTestRule.waitForIdle()

        next.assertDoesNotExist()
    }

    @Test
    fun `should keep the height of the page given the next text is longer than the selected one`() {
        val long = previewState.copy(
            episodes = pagesWithInfo(1, 2, 3, overview = "A line of the overview. ".repeat(20), title = { "Page $it" }),
            episode = previewEpisode.copy(overview = null),
            cast = persistentListOf(),
            crew = persistentListOf(),
        )
        show(long)
        val top = seasonLinkTop()

        dragByPages(0.5f)

        seasonLinkTop() shouldBe top
    }

    @Test
    fun `should change to the next text at the middle given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show(crossFadeState())
        val title = bounds(EpisodeDetailsTestTags.TITLE_TEST_TAG)
        val watched = watchedBounds()
        val rightOfTitle = DpRect(title.right + 16.dp, title.top, 396.dp, title.bottom)
        val selectedAtRest = ink(watched)
        val fullInk = ink(title)

        dragByPages(0.25f)

        (ink(watched) / selectedAtRest) shouldBe (1f plusOrMinus 0.02f)
        (ink(rightOfTitle) / fullInk) shouldBe (0f plusOrMinus 0.02f)

        pager().performTouchInput { moveBy(Offset(-(width - 40.dp.toPx()) * 0.5f, 0f)) }
        composeTestRule.waitForIdle()

        (ink(watched) / selectedAtRest) shouldBe (0f plusOrMinus 0.02f)
        (ink(rightOfTitle) / fullInk) shouldBe (1f plusOrMinus 0.02f)
    }

    @Test
    fun `should fade in the watch history given the selection arrives`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, isWatched = true, title = { "Page $it" })))
        pager().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        state = state.copy(selectedEpisodeId = 3, episode = null, cast = persistentListOf(), crew = persistentListOf())
        composeTestRule.waitForIdle()

        changeWithoutFinishingAnimations {
            it.copy(episode = pageInfo(3, "Page 3", isWatched = true), watchHistory = previewWatchedState.watchHistory)
        }
        val heading = composeTestRule.onNodeWithText("Watch history").fetchSemanticsNode().boundsInRoot
        val area = with(composeTestRule.density) { DpRect(heading.left.toDp(), heading.top.toDp(), heading.right.toDp(), heading.bottom.toDp()) }
        val whileFading = ink(area)
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        whileFading shouldBeLessThan ink(area) / 2
    }

    @Test
    fun `should not fade the image behind the page given only the text of the pages changes`() {
        show(previewState.copy(episodes = pagesWithInfo(1, 2, 3, title = { "Page $it" })))
        composeTestRule.waitForIdle()

        changeWithoutFinishingAnimations { it.copy(episodes = pagesWithInfo(1, 2, 3, isWatched = true, title = { "Page $it" })) }

        composeTestRule.onAllNodesWithTag(EpisodeDetailsTestTags.backdrop(2), useUnmergedTree = true).assertCountEquals(1)
    }

    private val confirmation = RemoveWatchConfirmation(
        title = "Remove watch?",
        message = "This removes every watch.",
        confirmLabel = "Yes",
        dismissLabel = "No",
    )

    private fun show(
        initial: EpisodeDetailsState,
        followSelection: Boolean = false,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        appTheme: Theme = Theme.SYSTEM_THEME,
    ) {
        state = initial
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                Screen(followSelection = followSelection, fontScale = fontScale, appTheme = appTheme)
            }
        }
    }

    @Composable
    private fun Screen(followSelection: Boolean = false, fontScale: Float = 1f, appTheme: Theme = Theme.SYSTEM_THEME) {
        val density = Density(LocalDensity.current.density, fontScale)

        CompositionLocalProvider(LocalDensity provides density) {
            TvManiacTheme(appTheme = appTheme) {
                EpisodeDetailsContent(
                    state = state,
                    onAction = { action ->
                        actions.add(action)
                        if (followSelection && action is EpisodeDetailsAction.EpisodeSelected) {
                            state = state.copy(selectedEpisodeId = action.id)
                        }
                    },
                )
            }
        }
    }

    private fun dragToTheNextPage(fraction: Float) {
        pager().performTouchInput {
            down(center)
            moveBy(Offset(-width * fraction, 0f))
        }
        composeTestRule.waitForIdle()
    }

    private fun page(episodeId: Long) =
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.episodePage(episodeId), useUnmergedTree = true)

    private fun pageColor(episodeId: Long) = page(episodeId).captureToImage().toPixelMap().let { it[it.width / 4, it.height / 4] }

    private fun singleWatchState() = previewWatchedState.copy(
        watchHistory = persistentListOf(previewWatchedState.watchHistory.last().copy(canChangeDate = true)),
    )

    private fun pages(vararg ids: Long) = ids.map { EpisodePageModel(id = it, imageUrl = null) }.toImmutableList()

    private fun pager() = composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.IMAGE_PAGER_TEST_TAG)

    private fun tap(tag: String) = composeTestRule.onNodeWithTag(tag).performClick()

    private fun assertCentered(episodeId: Long) {
        page(episodeId).assertLeftPositionInRootIsEqualTo(24.dp)
    }

    private fun bounds(tag: String): DpRect {
        val bounds = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

        return with(composeTestRule.density) { DpRect(bounds.left.toDp(), bounds.top.toDp(), bounds.right.toDp(), bounds.bottom.toDp()) }
    }

    private fun assertScale(episodeId: Long, scale: Float, fullHeight: Dp) {
        bounds(EpisodeDetailsTestTags.episodePage(episodeId)).height / fullHeight shouldBe (scale plusOrMinus 0.005f)
    }

    private fun assertGap(left: Long, right: Long) {
        val gap = bounds(EpisodeDetailsTestTags.episodePage(right)).left - bounds(EpisodeDetailsTestTags.episodePage(left)).right

        gap.value shouldBe (8f plusOrMinus 0.5f)
    }

    private fun loadImages(held: String? = null, broken: String? = null) {
        val images = Interceptor { chain ->
            if (chain.request.data == held) heldImage.await()
            val bitmap = Bitmap.createBitmap(48, 27, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }

            if (chain.request.data == broken) {
                ErrorResult(null, chain.request, IOException())
            } else {
                SuccessResult(BitmapDrawable(Resources.getSystem(), bitmap), chain.request, DataSource.MEMORY)
            }
        }
        Coil.setImageLoader(ImageLoader.Builder(composeTestRule.activity).components { add(images) }.build())
    }

    private fun dragByPages(pages: Float) {
        pager().performTouchInput {
            down(center)
            moveBy(Offset(-(viewConfiguration.touchSlop + (width - 40.dp.toPx()) * pages), 0f))
        }
        composeTestRule.waitForIdle()
    }

    private fun pageMargin() = composeTestRule.onRoot().captureToImage().toPixelMap().let { it[4, it.height / 2] }

    private fun titleInk(from: Float = 0f): Float {
        val page = pageMargin()
        val pixels = titles()[0].captureToImage().toPixelMap()
        var ink = 0f
        for (x in (pixels.width * from).toInt() until pixels.width) {
            for (y in 0 until pixels.height) ink = maxOf(ink, abs(pixels[x, y].red - page.red))
        }

        return ink
    }

    private fun pageInfo(id: Long, title: String, isWatched: Boolean = false, overview: String = "Overview of Page $id") =
        previewEpisode.copy(
            code = "S02E0$id",
            title = title,
            overview = overview,
            isWatched = isWatched,
            toggleLabel = if (isWatched) "Mark unwatched" else "Mark watched",
        )

    private fun pagesWithInfo(
        vararg ids: Long,
        isWatched: Boolean = false,
        overview: String? = null,
        title: (Long) -> String,
    ) = ids
        .map { id ->
            val info = pageInfo(id, title(id), isWatched)
            EpisodePageModel(id = id, imageUrl = "/$id.jpg", info = info.copy(overview = overview ?: info.overview))
        }
        .toImmutableList()

    private fun crossFadeState() = previewState.copy(
        episodes = pagesWithInfo(1, 2, 3, title = { if (it == 3L) LONG_TITLE else "Up" }),
        episode = previewEpisode.copy(title = "Up", isWatched = true, toggleLabel = "Mark unwatched"),
    )

    private fun watchedBounds(): DpRect {
        val bounds = composeTestRule.onNodeWithText("Watched").fetchSemanticsNode().boundsInRoot

        return with(composeTestRule.density) { DpRect(bounds.left.toDp(), bounds.top.toDp(), bounds.right.toDp(), bounds.bottom.toDp()) }
    }

    private fun pixels(area: DpRect): List<Float> {
        val screen = composeTestRule.onRoot().captureToImage().toPixelMap()

        return with(composeTestRule.density) {
            (area.top.roundToPx() until area.bottom.roundToPx()).flatMap { y ->
                (area.left.roundToPx() until minOf(area.right.roundToPx(), screen.width)).map { x -> screen[x, y].red }
            }
        }
    }

    private infix fun List<Float>.shouldMatch(expected: List<Float>) {
        size shouldBe expected.size
        indices.count { abs(this[it] - expected[it]) > 0.05f } shouldBe 0
    }

    private fun ink(area: DpRect): Float {
        val page = pageMargin().red

        return pixels(area).maxOf { abs(it - page) }
    }

    private fun backdrop(episodeId: Long) =
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.backdrop(episodeId), useUnmergedTree = true)

    private fun customActions(): List<String> = pager().fetchSemanticsNode().config
        .getOrNull(SemanticsActions.CustomActions)
        .orEmpty()
        .map { it.label }

    private fun runCustomAction(label: String) {
        val action = pager().fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == label }
        composeTestRule.runOnUiThread { action.action() }
    }

    private fun seasonLinkTop(): Float = composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG)
        .fetchSemanticsNode()
        .positionInRoot
        .y

    private fun changeEpisodeWithoutAdvancing() {
        changeWithoutFinishingAnimations {
            it.copy(selectedEpisodeId = 3, episode = previewEpisode.copy(code = "S02E03", title = "Next title"))
        }
    }

    private fun changeToAnEpisodeWithNoSections() {
        changeWithoutFinishingAnimations {
            it.copy(
                selectedEpisodeId = 3,
                episode = previewEpisode.copy(overview = null),
                watchHistory = persistentListOf(),
                canWatchAgain = false,
                cast = persistentListOf(),
                crew = persistentListOf(),
            )
        }
    }

    private fun changeWithoutFinishingAnimations(change: (EpisodeDetailsState) -> EpisodeDetailsState) {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread {
            state = change(state)
            Snapshot.sendApplyNotifications()
        }
        repeat(3) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.waitForIdle()
    }

    private fun titles() = composeTestRule.onAllNodesWithTag(EpisodeDetailsTestTags.TITLE_TEST_TAG)
}
