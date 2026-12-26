package com.thomaskioko.tvmaniac.watchdateselection.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertiesAndroid
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.DarkColorScheme
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.testtags.component.DesignComponentTestTags
import com.thomaskioko.tvmaniac.testtags.watchdateselection.WatchDateSelectionTestTags
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateOption
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateSelectionAction
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.floats.shouldBeGreaterThan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class WatchDateSelectionContentTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<WatchDateSelectionAction>()
    private val state = mutableStateOf(episodeState)
    private val isRadioButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    @Test
    fun `should announce each row as selected or not given the selected option`() {
        showSheet()

        row(WatchDateSelectionTestTags.JUST_NOW).assert(isRadioButton).assertIsSelected().assertHeightIsAtLeast(48.dp)
        row(WatchDateSelectionTestTags.RELEASE_DATE).assert(isRadioButton).assertIsNotSelected()

        state.value = episodeState.copy(selected = WatchDateOption.ReleaseDate)

        row(WatchDateSelectionTestTags.JUST_NOW).assertIsNotSelected()
        row(WatchDateSelectionTestTags.RELEASE_DATE).assertIsSelected()
    }

    @Test
    fun `should report the option given a row is tapped`() {
        showSheet()

        row(WatchDateSelectionTestTags.SAME_AS_PREVIOUS).performClick()
        row(WatchDateSelectionTestTags.UNKNOWN_DATE).performClick()

        actions.shouldContainExactly(
            WatchDateSelectionAction.OptionSelected(WatchDateOption.SameAsPrevious),
            WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown),
        )
    }

    @Test
    fun `should report nothing given a disabled row is tapped`() {
        state.value = noAirDateState
        showSheet()

        row(WatchDateSelectionTestTags.RELEASE_DATE).assertIsNotEnabled().performClick()

        actions.shouldBeEmpty()
    }

    @Test
    fun `should report the date and time given both pickers are confirmed`() {
        val latestDate = today()
        state.value = pickedDateState.copy(maxSelectableDate = latestDate)
        showSheet()

        row(WatchDateSelectionTestTags.OTHER_DATE).performClick()
        val earliest = currentMinute()
        row(WatchDateSelectionTestTags.PICKER_CONFIRM).performClick()
        row(WatchDateSelectionTestTags.PICKER_CONFIRM).performClick()

        composeTestRule.waitForIdle()
        val picked = actions.map { it as? WatchDateSelectionAction.DatePicked }
        picked.map { it?.date }.shouldContainExactly(latestDate)
        picked.single()?.time shouldBeIn listOf(earliest, currentMinute())
    }

    @Test
    fun `should offer today given the day changed after the sheet opened`() {
        val today = today()
        state.value = pickedDateState.copy(maxSelectableDate = today.minus(1, DateTimeUnit.DAY))
        showSheet()

        row(WatchDateSelectionTestTags.OTHER_DATE).performClick()
        row(WatchDateSelectionTestTags.PICKER_CONFIRM).performClick()
        row(WatchDateSelectionTestTags.PICKER_CONFIRM).performClick()

        composeTestRule.waitForIdle()
        actions.map { (it as? WatchDateSelectionAction.DatePicked)?.date }.shouldContainExactly(today)
    }

    @Test
    fun `should offer today given the device date moved back after the sheet opened`() {
        val today = today()
        state.value = pickedDateState.copy(maxSelectableDate = today.plus(1, DateTimeUnit.DAY))
        showSheet()

        row(WatchDateSelectionTestTags.OTHER_DATE).performClick()
        row(WatchDateSelectionTestTags.PICKER_CONFIRM).performClick()
        row(WatchDateSelectionTestTags.PICKER_CONFIRM).performClick()

        composeTestRule.waitForIdle()
        actions.map { (it as? WatchDateSelectionAction.DatePicked)?.date }.shouldContainExactly(today)
    }

    @Test
    fun `should show the error in the sheet given the save failed`() {
        composeTestRule.mainClock.autoAdvance = false
        state.value = errorState
        showSheet()

        composeTestRule.mainClock.advanceTimeBy(1_000)

        row(DesignComponentTestTags.SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText(errorState.error!!.message)))
        row(WatchDateSelectionTestTags.SHEET_TEST_TAG).assertIsDisplayed()
        actions.shouldBeEmpty()
    }

    @Test
    fun `should report the message id given the error closes`() {
        composeTestRule.mainClock.autoAdvance = false
        state.value = errorState
        showSheet()

        composeTestRule.mainClock.advanceTimeBy(10_500)

        actions.shouldContainExactly(WatchDateSelectionAction.MessageShown(errorState.error!!.id))
    }

    @Test
    fun `should give the test tags to device tests as resource ids`() {
        showSheet()

        row(WatchDateSelectionTestTags.SHEET_TEST_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsPropertiesAndroid.TestTagsAsResourceId, true))
    }

    @Test
    @Config(sdk = [33], qualifiers = "night")
    fun `should show readable picker buttons given the dark theme`() {
        showSheet()

        row(WatchDateSelectionTestTags.OTHER_DATE).performClick()
        buttonContrast(WatchDateSelectionTestTags.PICKER_CONFIRM) shouldBeGreaterThan MIN_TEXT_CONTRAST
        buttonContrast(WatchDateSelectionTestTags.PICKER_CANCEL) shouldBeGreaterThan MIN_TEXT_CONTRAST

        row(WatchDateSelectionTestTags.PICKER_CONFIRM).performClick()
        buttonContrast(WatchDateSelectionTestTags.PICKER_CONFIRM) shouldBeGreaterThan MIN_TEXT_CONTRAST
        buttonContrast(WatchDateSelectionTestTags.PICKER_CANCEL) shouldBeGreaterThan MIN_TEXT_CONTRAST
    }

    @Test
    fun `should give the pickers readable colors given each theme`() {
        val pickerColors = mutableMapOf<Theme, ColorScheme>()
        composeTestRule.setContent {
            Theme.entries.forEach { theme ->
                TvManiacTheme(appTheme = theme) {
                    PickerTheme { pickerColors[theme] = MaterialTheme.colorScheme }
                }
            }
        }

        composeTestRule.waitForIdle()
        val unreadable = pickerColors.filterValues { colors ->
            val contrasts = listOf(
                contrast(colors.primary, colors.surfaceContainerHigh),
                contrast(colors.onPrimary, colors.primary),
                contrast(colors.onPrimaryContainer, colors.primaryContainer),
            )
            contrasts.min() < MIN_TEXT_CONTRAST
        }
        pickerColors.keys.shouldContainExactlyInAnyOrder(Theme.entries)
        unreadable.keys.shouldBeEmpty()
    }

    @Test
    fun `should report nothing given a picker is cancelled`() {
        showSheet()

        row(WatchDateSelectionTestTags.OTHER_DATE).performClick()
        row(WatchDateSelectionTestTags.PICKER_CANCEL).performClick()
        row(WatchDateSelectionTestTags.OTHER_DATE).performClick()
        row(WatchDateSelectionTestTags.PICKER_CONFIRM).performClick()
        row(WatchDateSelectionTestTags.PICKER_CANCEL).performClick()

        row(WatchDateSelectionTestTags.TIME_PICKER).assertDoesNotExist()
        actions.shouldBeEmpty()
    }

    @Test
    fun `should report confirm and dismiss given their buttons are tapped`() {
        showSheet()

        row(WatchDateSelectionTestTags.CONFIRM).performClick()
        row(WatchDateSelectionTestTags.CLOSE).performClick()

        actions.shouldContainExactly(WatchDateSelectionAction.Confirmed, WatchDateSelectionAction.Dismissed)
    }

    @Test
    @Config(sdk = [33], qualifiers = "w640dp-h360dp-land")
    fun `should keep the confirm button on screen given landscape and large text`() {
        showSheet(fontScale = 1.5f)

        row(WatchDateSelectionTestTags.CONFIRM).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        row(WatchDateSelectionTestTags.OTHER_DATE).performScrollTo().assertIsDisplayed()
        row(WatchDateSelectionTestTags.CONFIRM).assertIsDisplayed()
    }

    private fun currentMinute(): LocalTime =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time.let { LocalTime(it.hour, it.minute) }

    private fun row(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun buttonContrast(tag: String): Float {
        val layouts = mutableListOf<TextLayoutResult>()
        row(tag).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return contrast(layouts.single().layoutInput.style.color, DarkColorScheme.surfaceContainerHigh)
    }

    private fun contrast(first: Color, second: Color): Float {
        val (darker, lighter) = listOf(first.luminance(), second.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private fun showSheet(fontScale: Float = 1f) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TvManiacTheme {
                    WatchDateSelectionContent(state = state.value, onAction = { actions.add(it) })
                }
            }
        }
    }
}

private const val MIN_TEXT_CONTRAST = 4.5f
