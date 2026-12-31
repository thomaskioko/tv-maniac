package com.thomaskioko.tvmaniac.compose.components

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import coil.Coil
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class DetailedEpisodeCardTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<String>()
    private val pulses = mutableListOf<HapticFeedbackType>()

    @After
    fun tearDown() {
        Coil.reset()
    }

    @Test
    fun `should open the episode given the card is tapped`() {
        show { Card() }

        composeTestRule.onNodeWithTag(CARD_TAG).performClick()

        events.shouldContainExactly("open")
    }

    @Test
    fun `should send the hold of the card given the card is held`() {
        show { Card() }

        composeTestRule.onNodeWithTag(CARD_TAG).performTouchInput { longClick() }

        events.shouldContainExactly("hold")
    }

    @Test
    fun `should mark the episode and not open it given the check button is tapped`() {
        show { Card() }

        composeTestRule.onNodeWithTag(CHECK_TAG).performClick()

        events.shouldContainExactly("check")
    }

    @Test
    fun `should send the hold of the check button and not mark the episode given it is held`() {
        show { Card() }

        composeTestRule.onNodeWithTag(CHECK_TAG).performTouchInput { longClick() }

        events.shouldContainExactly("hold check")
    }

    @Test
    fun `should vibrate once given the check button is held`() {
        holdCheckButton(isHapticEnabled = true)

        pulses.shouldContainExactly(HapticFeedbackType.LongPress)
    }

    @Test
    fun `should not vibrate given the check button is held and haptics are off`() {
        holdCheckButton(isHapticEnabled = false)

        pulses.shouldBeEmpty()
    }

    @Test
    fun `should open the menu and not the episode given the menu button is tapped`() {
        show { Card() }

        composeTestRule.onNodeWithTag(MENU_TAG).performClick()

        events.shouldContainExactly("menu")
    }

    @Test
    fun `should name both buttons given a screen reader focuses them`() {
        show { Card() }

        composeTestRule.onNodeWithTag(CHECK_TAG).assertContentDescriptionEquals("Mark watched").assertIsNotSelected()
        composeTestRule.onNodeWithTag(MENU_TAG).assertContentDescriptionEquals("More")
    }

    @Test
    fun `should name the check button Mark unwatched given the episode is watched`() {
        show { Card(isWatched = true) }

        composeTestRule.onNodeWithTag(CHECK_TAG).assertContentDescriptionEquals("Mark unwatched").assertIsSelected()
    }

    @Test
    fun `should read the badge number title date runtime and score as one element`() {
        show { Card() }

        val texts = composeTestRule.onNodeWithTag(CARD_TAG).fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

        texts.shouldContainAll("UP NEXT", "S01 | E05", "Nov 19, 2026", "Solitude", OVERVIEW, "54m", "7.5")
    }

    @Test
    fun `should show the title of the episode in the overview lines given a show name`() {
        show { Card(showName = "Loki") }

        composeTestRule.onNodeWithText("Loki", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Solitude", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `should show the days in place of the check button given the episode has not aired`() {
        show { Card(hasAired = false, daysUntilAir = 7) }

        composeTestRule.onNodeWithTag(CHECK_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithText("7", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("days", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `should be 300 wide and 340 high with buttons of 48`() {
        show { Card() }

        val card = composeTestRule.onNodeWithTag(CARD_TAG)
        card.assertWidthIsEqualTo(300.dp)
        card.getUnclippedBoundsInRoot().height.value.toInt() shouldBeGreaterThanOrEqual 340
        composeTestRule.onNodeWithTag(CHECK_TAG).assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        composeTestRule.onNodeWithTag(MENU_TAG).assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
    }

    @Test
    fun `should keep white text readable given the image is white`() {
        showAsEveryImage(composeTestRule.activity) { Color.WHITE }
        show { Card(imageUrl = "/still.jpg") }

        val background = cardPixels().at(x = 4.dp, y = TEXT_HEIGHT)

        (1.05f / (background.luminance() + 0.05f)) shouldBeGreaterThan 4.5f
    }

    @Test
    fun `should keep the background even to the edge of the card`() {
        showAsEveryImage(composeTestRule.activity) { Color.WHITE }
        show { Card(imageUrl = "/still.jpg") }

        val pixels = cardPixels()
        val y = composeTestRule.onNodeWithTag(CARD_TAG).getUnclippedBoundsInRoot().height - 32.dp

        abs(pixels.at(x = 4.dp, y = y).luminance() - pixels.at(x = 160.dp, y = y).luminance()) shouldBeLessThan 0.005f
    }

    @Config(sdk = [29])
    @Test
    fun `should hide the image and the background of an unwatched card given Hide Spoilers is on`() {
        var hidesSpoilers by mutableStateOf(false)
        showStripes { hidesSpoilers }
        val shown = stripeContrast(IMAGE_HEIGHT)

        hidesSpoilers = true
        composeTestRule.waitForIdle()

        shown shouldBeGreaterThan 0.9f
        stripeContrast(IMAGE_HEIGHT) shouldBeLessThan 0.45f
        backgroundContrast() shouldBeLessThan 0.15f
        composeTestRule.onNodeWithText(OVERVIEW, useUnmergedTree = true).assertIsDisplayed()
    }

    @Config(sdk = [29])
    @Test
    fun `should show the image of a watched card given Hide Spoilers is on`() {
        showStripes(isWatched = true) { true }

        stripeContrast(IMAGE_HEIGHT) shouldBeGreaterThan 0.9f
    }

    private fun holdCheckButton(isHapticEnabled: Boolean) {
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                pulses.add(hapticFeedbackType)
            }
        }
        show {
            CompositionLocalProvider(LocalHapticFeedback provides haptics, LocalHapticFeedbackEnabled provides isHapticEnabled) { Card() }
        }

        composeTestRule.onNodeWithTag(CHECK_TAG).performTouchInput { longClick() }
    }

    private fun showStripes(isWatched: Boolean = false, hidesSpoilers: () -> Boolean) {
        showAsEveryImage(composeTestRule.activity) { x -> if (x / 20 % 2 == 0) Color.RED else Color.WHITE }
        show {
            CompositionLocalProvider(LocalBlurUnwatchedEnabled provides hidesSpoilers()) {
                Card(imageUrl = "/still.jpg", isWatched = isWatched)
            }
        }
    }

    private fun stripeContrast(y: Dp): Float {
        val pixels = cardPixels()
        return abs(pixels.at(x = 18.dp, y = y).green - pixels.at(x = 56.dp, y = y).green)
    }

    private fun backgroundContrast(): Float {
        val pixels = cardPixels()
        return abs(pixels.at(x = 4.dp, y = TEXT_HEIGHT).green - pixels.at(x = 296.dp, y = TEXT_HEIGHT).green)
    }

    private fun cardPixels(): PixelMap = composeTestRule.onNodeWithTag(CARD_TAG).captureToImage().toPixelMap()

    private fun PixelMap.at(x: Dp, y: Dp) = with(composeTestRule.density) { this@at[x.roundToPx(), y.roundToPx()] }

    private fun show(content: @Composable () -> Unit) {
        composeTestRule.setContent { TvManiacTheme { content() } }
    }

    @Composable
    private fun Card(
        imageUrl: String? = null,
        showName: String? = null,
        isWatched: Boolean = false,
        hasAired: Boolean = true,
        daysUntilAir: Int? = null,
    ) {
        DetailedEpisodeCard(
            imageUrl = imageUrl,
            episodeNumber = "S01 | E05",
            episodeTitle = "Solitude",
            overview = OVERVIEW,
            isWatched = isWatched,
            hasAired = hasAired,
            daysUntilAir = daysUntilAir,
            testTag = CARD_TAG,
            markWatchedTestTag = CHECK_TAG,
            menuButtonTestTag = MENU_TAG,
            onClick = { events.add("open") },
            onMarkWatched = { events.add("check") },
            showName = showName,
            badge = "Up Next",
            airDate = "Nov 19, 2026",
            runtime = "54m",
            rating = 7.5,
            onLongClick = { events.add("hold") },
            onMenuClick = { events.add("menu") },
            onMarkWatchedLongPress = { events.add("hold check") },
        )
    }

    private companion object {
        const val CARD_TAG = "card"
        const val CHECK_TAG = "check"
        const val MENU_TAG = "menu"
        const val OVERVIEW = "Jonah pieces together a chilling theory."
        val IMAGE_HEIGHT = 50.dp
        val TEXT_HEIGHT = 225.dp
    }
}
