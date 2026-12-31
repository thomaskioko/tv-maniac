package com.thomaskioko.tvmaniac.whatsnew.ui

import android.graphics.Color
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.theme.toColorScheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.testtags.whatsnew.WhatsNewTestTags
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewAction
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewHighlight
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewState
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowDialog

private const val WORK_SANS_CAP_HEIGHT = 0.66f
private const val CLOSE_CIRCLE_ALPHA = 0.12f
private const val MIN_ICON_CONTRAST = 3f

private val scanlineThemes = setOf(Theme.TERMINAL_THEME, Theme.AMBER_THEME, Theme.SNOW_THEME, Theme.CRIMSON_THEME)

private val oneAndTwoLineTitleState = previewFourHighlightsState.copy(
    highlights = persistentListOf(
        previewFourHighlightsState.highlights.first(),
        WhatsNewHighlight(
            title = "Episode shortcuts for every show that you keep in your library",
            subtitle = "Hold an episode to see what you can do.",
        ),
    ),
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class WhatsNewScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<WhatsNewAction>()

    @Test
    fun `should read the title as a heading above the version`() {
        show(previewFourHighlightsState)

        composeTestRule.onNodeWithText("What's New").assert(isHeading())
        composeTestRule.onNodeWithText("Version 0.2.0").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))

        val title = composeTestRule.onNodeWithText("What's New").getUnclippedBoundsInRoot()
        val version = composeTestRule.onNodeWithText("Version 0.2.0").getUnclippedBoundsInRoot()
        version.top shouldBeGreaterThanOrEqualTo title.bottom
    }

    @Test
    fun `should read each highlight as one item with no label for its icon`() {
        show(previewFourHighlightsState)

        composeTestRule.onAllNodes(isHighlight()).assertCountEquals(4)
        previewFourHighlightsState.highlights.forEachIndexed { index, highlight ->
            val row = composeTestRule.onNodeWithTag(WhatsNewTestTags.highlight(index))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
                .fetchSemanticsNode()
            row.config[SemanticsProperties.Text].map { it.text } shouldBe listOf(highlight.title, highlight.subtitle)
        }
    }

    @Test
    @Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
    fun `should level each icon with the capitals of the first title line given titles of one and two lines`() {
        show(oneAndTwoLineTitleState)

        assertIconsLevelWithCapitals()
    }

    @Test
    @Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
    fun `should level each icon with the capitals of the first title line given larger text`() {
        show(oneAndTwoLineTitleState, fontScale = 1.5f)

        assertIconsLevelWithCapitals()
    }

    @Test
    fun `should label the close icon and give it a full touch target`() {
        show(previewFourHighlightsState)

        composeTestRule.onNodeWithTag(WhatsNewTestTags.CLOSE_BUTTON_TEST_TAG)
            .assert(hasContentDescription("Dismiss"))
            .assertTouchWidthIsEqualTo(48.dp)
            .assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    @Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
    fun `should show the close icon in a circle that ends where the button ends given each theme`() {
        var appTheme by mutableStateOf(Theme.LIGHT_THEME)
        composeTestRule.setContent {
            TvManiacTheme(appTheme = appTheme) {
                WhatsNewScreen(state = previewFourHighlightsState, onAction = actions::add)
            }
        }

        Theme.entries.forEach { theme ->
            appTheme = theme
            composeTestRule.waitForIdle()
            assertCloseCircle(theme)
        }
    }

    @Test
    fun `should show the hint below the button given a hint`() {
        show(previewFourHighlightsHintState)

        val button = composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        val hint = composeTestRule.onNodeWithText("You can turn this off in Settings > Behavior.").getUnclippedBoundsInRoot()

        hint.top shouldBeGreaterThanOrEqualTo button.bottom
    }

    @Test
    fun `should give the hint no space given no hint`() {
        show(previewFourHighlightsState)

        val button = composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        val screen = composeTestRule.onNodeWithTag(WhatsNewTestTags.SCREEN_TEST_TAG).getUnclippedBoundsInRoot()

        screen.bottom - button.bottom shouldBe TvManiacSpacing.medium
    }

    @Test
    @Config(sdk = [33], qualifiers = "w320dp-h568dp")
    fun `should keep the button on screen given the largest text on a small phone`() {
        show(previewFourHighlightsHintState, fontScale = 2f)

        composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag(WhatsNewTestTags.highlight(3))
            .assertIsNotDisplayed()
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun `should ask to close once given continue is tapped and the screen leaves`() {
        showDialog()

        composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).performClick()

        assertClosedOnce()
    }

    @Test
    fun `should ask to close once given the close icon is tapped`() {
        showDialog()

        composeTestRule.onNodeWithContentDescription("Dismiss").performClick()

        assertClosedOnce()
    }

    @Test
    fun `should ask to close once given the back button`() {
        showDialog()

        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }

        assertClosedOnce()
    }

    @Test
    @Config(sdk = [33], qualifiers = "w320dp-h568dp")
    fun `should keep the button in the open screen given the largest system text on a small phone`() {
        RuntimeEnvironment.setFontScale(2f)
        showDialog()

        composeTestRule.onNodeWithText("What's New").assertHeightIsAtLeast(40.dp)
        composeTestRule.onNodeWithTag(WhatsNewTestTags.highlight(3)).assertIsNotDisplayed()
        composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `should cover the whole window given the screen is open`() {
        showDialog()

        val window = checkNotNull(ShadowDialog.getLatestDialog().window)
        window.attributes.width shouldBe WindowManager.LayoutParams.MATCH_PARENT
        window.attributes.height shouldBe WindowManager.LayoutParams.MATCH_PARENT
        composeTestRule.onNodeWithTag(WhatsNewTestTags.SCREEN_TEST_TAG)
            .assertWidthIsEqualTo(411.dp)
            .assertHeightIsAtLeast(891.dp)
    }

    @Test
    fun `should name the window after the screen given the screen is open`() {
        showDialog()
        composeTestRule.waitForIdle()

        shadowOf(ShadowDialog.getLatestDialog().window).title shouldBe "What's New"
    }

    @Test
    fun `should draw behind clear system bars given the screen is open`() {
        showDialog()
        composeTestRule.waitForIdle()

        val window = checkNotNull(ShadowDialog.getLatestDialog().window)
        window.statusBarColor shouldBe Color.TRANSPARENT
        window.navigationBarColor shouldBe Color.TRANSPARENT
    }

    @Test
    fun `should keep the close icon and the hint clear of the system bars given the screen is open`() {
        showDialog(state = previewFourHighlightsHintState)
        dispatchSystemBars(statusBarHeight = 50, navigationBarHeight = 40)

        val screen = composeTestRule.onNodeWithTag(WhatsNewTestTags.SCREEN_TEST_TAG).getUnclippedBoundsInRoot()
        val close = composeTestRule.onNodeWithTag(WhatsNewTestTags.CLOSE_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        val hint = composeTestRule.onNodeWithText(previewFourHighlightsHintState.settingsHint).getUnclippedBoundsInRoot()
        close.top shouldBeGreaterThanOrEqualTo screen.top + 50.dp
        screen.bottom - 40.dp shouldBeGreaterThanOrEqualTo hint.bottom + TvManiacSpacing.medium
    }

    @Test
    fun `should use dark status bar icons given a light theme`() {
        showDialog(appTheme = Theme.LIGHT_THEME)

        systemBarIcons().isAppearanceLightStatusBars shouldBe true
        systemBarIcons().isAppearanceLightNavigationBars shouldBe true
    }

    @Test
    fun `should use light status bar icons given a dark theme`() {
        showDialog(appTheme = Theme.DARK_THEME)

        systemBarIcons().isAppearanceLightStatusBars shouldBe false
        systemBarIcons().isAppearanceLightNavigationBars shouldBe false
    }

    @Test
    @Config(sdk = [33], qualifiers = "w800dp-h1280dp")
    fun `should keep the content narrow and centered given a wide window`() {
        show(previewFourHighlightsState)

        val button = composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).getUnclippedBoundsInRoot()
        button.right - button.left shouldBe 500.dp - TvManiacSpacing.large * 2
        button.left shouldBe 800.dp - button.right
    }

    @Test
    fun `should use the font size of the app given the open screen`() {
        showDialog(fontSizePercent = 200)

        composeTestRule.onNodeWithText("What's New").assertHeightIsAtLeast(40.dp)
    }

    private fun assertIconsLevelWithCapitals() {
        oneAndTwoLineTitleState.highlights.forEachIndexed { index, highlight ->
            val icon = composeTestRule
                .onAllNodesWithTag(WhatsNewTestTags.HIGHLIGHT_ICON_TEST_TAG, useUnmergedTree = true)[index]
                .fetchSemanticsNode()
            val title = composeTestRule.onNodeWithText(highlight.title, useUnmergedTree = true).fetchSemanticsNode()
            val layouts = mutableListOf<TextLayoutResult>()
            title.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            val layout = layouts.single()
            val capHeight = with(layout.layoutInput.density) { layout.layoutInput.style.fontSize.toPx() } * WORK_SANS_CAP_HEIGHT

            (layout.lineCount > 1) shouldBe (index == 1)
            icon.boundsInRoot.center.y shouldBe (title.boundsInRoot.top + layout.firstBaseline - capHeight / 2 plusOrMinus 1f)
        }
    }

    private fun assertCloseCircle(theme: Theme) {
        val button = composeTestRule.onNodeWithTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG).fetchSemanticsNode()
        val close = composeTestRule.onNodeWithTag(WhatsNewTestTags.CLOSE_BUTTON_TEST_TAG).fetchSemanticsNode()
        val pixels = composeTestRule.onNodeWithTag(WhatsNewTestTags.SCREEN_TEST_TAG).captureToImage().toPixelMap()
        val y = close.boundsInRoot.center.y.toInt()

        fun fromButtonEnd(dp: Int) = pixels[(button.boundsInRoot.right - dp * composeTestRule.density.density).toInt(), y]

        val page = fromButtonEnd(-1)
        val circle = fromButtonEnd(1)
        val icon = fromButtonEnd(20)

        (theme to circle) shouldNotBe (theme to page)
        fromButtonEnd(39) shouldBe circle
        fromButtonEnd(41) shouldBe page
        val (darker, lighter) = listOf(icon.luminance(), circle.luminance()).sorted()
        (lighter + 0.05f) / (darker + 0.05f) shouldBeGreaterThanOrEqualTo MIN_ICON_CONTRAST
        if (theme !in scanlineThemes) {
            val colors = theme.toColorScheme(isSystemInDarkTheme = false)
            icon.toArgb() shouldBe colors.onSurface.toArgb()
            circle.red shouldBe (colors.onSurface.copy(alpha = CLOSE_CIRCLE_ALPHA).compositeOver(colors.background).red plusOrMinus 0.01f)
        }
    }

    private fun assertClosedOnce() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag(WhatsNewTestTags.SCREEN_TEST_TAG).assertDoesNotExist()
        actions shouldBe listOf(WhatsNewAction.Dismissed)
    }

    private fun systemBarIcons(): WindowInsetsControllerCompat {
        composeTestRule.waitForIdle()
        val window = checkNotNull(ShadowDialog.getLatestDialog().window)
        return WindowCompat.getInsetsController(window, window.decorView)
    }

    private fun dispatchSystemBars(statusBarHeight: Int, navigationBarHeight: Int) {
        composeTestRule.runOnIdle {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBarHeight, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigationBarHeight))
                .build()
            ViewCompat.dispatchApplyWindowInsets(checkNotNull(ShadowDialog.getLatestDialog().window).decorView, insets)
        }
        composeTestRule.waitForIdle()
    }

    private fun showDialog(
        fontSizePercent: Int = 100,
        appTheme: Theme = Theme.LIGHT_THEME,
        state: WhatsNewState = previewFourHighlightsState,
    ) {
        composeTestRule.setContent {
            var isShown by remember { mutableStateOf(true) }
            TvManiacTheme(appTheme = appTheme, fontSizePercent = fontSizePercent) {
                if (isShown) {
                    WhatsNewDialog(
                        state = state,
                        onAction = {
                            actions.add(it)
                            isShown = false
                        },
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag(WhatsNewTestTags.SCREEN_TEST_TAG).assertIsDisplayed()
    }

    private fun isHighlight(): SemanticsMatcher = SemanticsMatcher("is a highlight") { node ->
        node.config.getOrElseNullable(SemanticsProperties.TestTag) { null }
            ?.startsWith(WhatsNewTestTags.HIGHLIGHT_TAG_PREFIX) == true
    }

    private fun show(state: WhatsNewState, fontScale: Float = 1f) {
        composeTestRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = fontScale)) {
                TvManiacTheme {
                    WhatsNewScreen(state = state, onAction = actions::add)
                }
            }
        }
    }
}
