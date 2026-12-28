package com.thomaskioko.tvmaniac.personsheet.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.personsheet.presenter.PersonSheetAction
import com.thomaskioko.tvmaniac.personsheet.presenter.PersonSheetState
import com.thomaskioko.tvmaniac.testtags.personsheet.PersonSheetTestTags
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class PersonSheetTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<PersonSheetAction>()
    private var posterWidth = 0.dp

    @Test
    fun `should show every section given the person has all the data`() {
        show(previewContentState)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.NAME_TEST_TAG).assert(hasText("Jared Harris") and isHeading())
        composeTestRule.onNodeWithText("Hari Seldon · 30 Episodes").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Born Aug 24, 1961 in London, England, UK").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag(PersonSheetTestTags.BIOGRAPHY_TEST_TAG).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Other shows").performScrollTo().assert(isHeading())
        composeTestRule.onNodeWithTag(PersonSheetTestTags.show(1104L)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `should hide each section given the person has no data for it`() {
        show(previewMinimalState)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.NAME_TEST_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithText("·", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Born", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag(PersonSheetTestTags.BIOGRAPHY_TEST_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithText("Other shows").assertDoesNotExist()
        composeTestRule.onNodeWithTag(PersonSheetTestTags.OTHER_SHOWS_LIST_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `should show no section and close given the person is loading`() {
        show(previewLoadingState)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.NAME_TEST_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithTag(PersonSheetTestTags.PHOTO_TEST_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithText("Other shows").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Dismiss").performClick()

        actions shouldBe listOf(PersonSheetAction.Dismissed)
    }

    @Test
    fun `should ask to close given the close button on the photo is tapped`() {
        show(previewContentState)
        val sheetRight = composeTestRule.onNodeWithTag(PersonSheetTestTags.SHEET_TEST_TAG).getUnclippedBoundsInRoot().right
        val closeRight = composeTestRule.onNodeWithTag(PersonSheetTestTags.CLOSE_BUTTON_TEST_TAG).getUnclippedBoundsInRoot().right
        closeRight shouldBeGreaterThan sheetRight - 24.dp

        composeTestRule.onNodeWithTag(PersonSheetTestTags.CLOSE_BUTTON_TEST_TAG)
            .assertTouchWidthIsEqualTo(48.dp)
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()

        actions shouldBe listOf(PersonSheetAction.Dismissed)
    }

    @Test
    fun `should read each other show as one button with its title and role`() {
        show(previewContentState)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.show(1104L))
            .performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
            .assert(hasText("Mad Men") and hasText("Lane Pryce"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun `should ask to open the show given an other show is tapped`() {
        show(previewContentState)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.show(87108L)).performScrollTo().performClick()

        actions shouldBe listOf(PersonSheetAction.ShowClicked(87108L))
    }

    @Test
    fun `should show the whole biography given it is tapped and six lines given it is tapped again`() {
        show(previewContentState)
        val biography = composeTestRule.onNodeWithTag(PersonSheetTestTags.BIOGRAPHY_TEST_TAG).performScrollTo()
        val collapsed = biography.getUnclippedBoundsInRoot().height
        biography.assert(hasClickLabel("Show more"))

        biography.performClick()

        biography.getUnclippedBoundsInRoot().height shouldBeGreaterThan collapsed
        biography.assert(hasClickLabel("Show less"))

        biography.performClick()

        biography.getUnclippedBoundsInRoot().height shouldBe collapsed
    }

    @Test
    fun `should show the error over the content given the request fails for a saved person`() {
        show(previewContentState.copy(message = UiMessage(message = "You're offline", id = 7L)))

        composeTestRule.onNodeWithText("You're offline").assertIsDisplayed()
        composeTestRule.onNodeWithTag(PersonSheetTestTags.NAME_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun `should report the error as shown given its time is over for a saved person`() {
        show(previewContentState.copy(message = UiMessage(message = "You're offline", id = 7L)))

        composeTestRule.mainClock.advanceTimeBy(60_000)

        actions shouldBe listOf(PersonSheetAction.MessageShown(7L))
    }

    @Test
    fun `should keep the error until it is dismissed given no saved person`() {
        show(previewErrorState)
        composeTestRule.mainClock.advanceTimeBy(60_000)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.NAME_TEST_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithText("You're offline").assertIsDisplayed()
        actions shouldBe emptyList()
    }

    @Test
    @Config(sdk = [33], qualifiers = "w891dp-h411dp-land")
    fun `should keep the name on the first screen given a landscape sheet`() {
        show(previewContentState)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.NAME_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun `should reach the last show and its role given the largest text size`() {
        show(previewGermanState, fontScale = 2f)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.OTHER_SHOWS_LIST_TEST_TAG)
            .performScrollTo()
            .performScrollToNode(hasTestTag(PersonSheetTestTags.show(2933L)))
        composeTestRule.onNodeWithTag(PersonSheetTestTags.show(2933L)).assert(hasText("The Riches") and hasText("Wayne Malloy"))
    }

    @Test
    fun `should give the words under a poster the width of the sheet given large text`() {
        show(previewGermanState, fontScale = 1.5f)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.show(1104L))
            .performScrollTo()
            .assertWidthIsEqualTo(411.dp - TvManiacSpacing.medium * 2)
    }

    @Test
    fun `should keep each show as wide as its poster given normal text`() {
        show(previewContentState)

        composeTestRule.onNodeWithTag(PersonSheetTestTags.show(1104L))
            .performScrollTo()
            .assertWidthIsEqualTo(posterWidth)
    }

    private fun hasClickLabel(label: String): SemanticsMatcher =
        SemanticsMatcher("has click label $label") { node ->
            node.config.getOrNull(SemanticsActions.OnClick)?.label == label
        }

    private fun show(state: PersonSheetState, fontScale: Float = 1f) {
        composeTestRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = fontScale)) {
                TvManiacTheme {
                    posterWidth = ImageType.Poster.width
                    PersonSheet(state = state, onAction = actions::add)
                }
            }
        }
    }
}
