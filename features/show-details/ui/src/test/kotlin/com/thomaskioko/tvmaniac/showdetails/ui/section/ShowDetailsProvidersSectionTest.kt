package com.thomaskioko.tvmaniac.showdetails.ui.section

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ProviderModel
import com.thomaskioko.tvmaniac.presenter.showdetails.providers.ShowDetailsProvidersState
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.floats.shouldBeBetween
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ShowDetailsProvidersSectionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val netflix = ProviderModel(id = 8L, logoUrl = null, name = "Netflix", offerLabel = "Stream")
    private val pluto = ProviderModel(id = 300L, logoUrl = null, name = "Pluto TV", offerLabel = "Free or With Ads")

    @Test
    fun `should draw no title and no credit given no services`() {
        setSection(ShowDetailsProvidersState())

        composeTestRule.onNodeWithText("Where to Watch").assertDoesNotExist()
        composeTestRule.onNodeWithText("Streaming data powered by JustWatch").assertDoesNotExist()
        composeTestRule.onNodeWithTag(SECTION_TAG).assertHeightIsEqualTo(0.dp)
    }

    @Test
    fun `should mark the title as a heading given a service`() {
        setSection(ShowDetailsProvidersState(providers = persistentListOf(netflix)))

        composeTestRule.onNodeWithText("Where to Watch").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun `should show both cards given two services with the same name`() {
        setSection(ShowDetailsProvidersState(providers = persistentListOf(netflix, netflix.copy(id = 9L))))

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.watchProviderCard(8L)).assertExists()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.watchProviderCard(9L)).assertExists()
    }

    @Test
    fun `should stop between two cards and keep the credit in place given a short drag`() {
        val services = List(6) { index -> netflix.copy(id = index.toLong(), name = "Service $index") }
        setSection(ShowDetailsProvidersState(providers = services.toImmutableList()))
        val credit = composeTestRule.onNodeWithText("Streaming data powered by JustWatch")
        val creditBounds = credit.getBoundsInRoot()

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.WATCH_PROVIDERS_SECTION_TEST_TAG).performTouchInput {
            down(center)
            moveBy(Offset(-80.dp.toPx(), 0f))
            advanceEventTime(500)
            up()
        }
        composeTestRule.waitForIdle()

        val cardStart = composeTestRule.onNodeWithTag(ShowDetailsTestTags.watchProviderCard(0L)).getBoundsInRoot().left
        cardStart.value.shouldBeBetween(-64f, 0f, 1f)
        credit.getBoundsInRoot() shouldBe creditBounds
    }

    @Test
    fun `should give the offers and the credit a readable color given a light, dark or tinted page`() {
        val ratios = mutableMapOf<String, Float>()
        composeTestRule.setContent {
            listOf(Theme.LIGHT_THEME, Theme.DARK_THEME).forEach { theme ->
                TvManiacTheme(appTheme = theme) {
                    val page = MaterialTheme.colorScheme.background
                    ratios["$theme offers"] = offersContrast(page, MaterialTheme.colorScheme.onSurface)
                    ratios["$theme credit"] = creditContrast(page, MaterialTheme.colorScheme.onSurface)
                    if (theme == Theme.LIGHT_THEME) {
                        ratios["tinted offers"] = offersContrast(TINTED_PAGE, MaterialTheme.colorScheme.onSurface)
                        ratios["tinted credit"] = creditContrast(TINTED_PAGE, MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        ratios.size shouldBe 6
        ratios.filterValues { it < 4.5f }.entries.shouldBeEmpty()
    }

    @Test
    fun `should read each service as one item with no click action given several services`() {
        setSection(ShowDetailsProvidersState(providers = persistentListOf(netflix, pluto)))

        listOf(netflix, pluto).forEach { provider ->
            composeTestRule.onNodeWithTag(ShowDetailsTestTags.watchProviderCard(provider.id))
                .assertTextEquals(provider.name, provider.offerLabel)
                .assertHasNoClickAction()
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
        }
    }

    @Test
    fun `should size the card and its logo given a service`() {
        setSection(ShowDetailsProvidersState(providers = persistentListOf(netflix)))

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.watchProviderCard(netflix.id))
            .assertWidthIsAtLeast(200.dp)
            .assertHeightIsAtLeast(67.dp)
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.WATCH_PROVIDER_LOGO_TEST_TAG, useUnmergedTree = true)
            .assertWidthIsEqualTo(44.dp)
            .assertHeightIsEqualTo(44.dp)
    }

    @Test
    fun `should keep the card inside the screen margins given a long name`() {
        val longName = netflix.copy(name = "Paramount+ Amazon Channel with Showtime and Every Other Add-on There Is")

        setSection(ShowDetailsProvidersState(providers = persistentListOf(longName)))

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.watchProviderCard(longName.id))
            .assertWidthIsEqualTo(SCREEN_WIDTH - 32.dp)
    }

    @Test
    fun `should show the whole offers given German text at double size`() {
        val offers = "Streamen, Kostenlos oder Mit Werbung"

        setSection(ShowDetailsProvidersState(providers = persistentListOf(pluto.copy(offerLabel = offers)))) { content ->
            val germanContext = LocalContext.current.createConfigurationContext(
                Configuration(LocalContext.current.resources.configuration).apply { setLocale(Locale.GERMANY) },
            )
            CompositionLocalProvider(
                LocalContext provides germanContext,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f),
                content = content,
            )
        }

        composeTestRule.onNodeWithText("Wo zu sehen").assertExists()
        val layouts = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText(offers, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        layout.isLineEllipsized(layout.lineCount - 1) shouldBe false
        layout.getLineEnd(layout.lineCount - 1, visibleEnd = true) shouldBe offers.length
        layout.getLineRight(0) shouldBeLessThanOrEqual layout.size.width.toFloat()
    }

    private fun offersContrast(page: Color, text: Color): Float =
        creditContrast(page = text.copy(alpha = CARD_FILL_ALPHA).compositeOver(page), text = text)

    private fun creditContrast(page: Color, text: Color): Float {
        val textOnPage = text.copy(alpha = SECONDARY_TEXT_ALPHA).compositeOver(page)
        val (lighter, darker) = listOf(textOnPage.luminance(), page.luminance()).sortedDescending()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private fun setSection(
        state: ShowDetailsProvidersState,
        environment: @Composable (@Composable () -> Unit) -> Unit = { content -> content() },
    ) {
        composeTestRule.setContent {
            environment {
                TvManiacTheme {
                    Column(modifier = Modifier.width(SCREEN_WIDTH).testTag(SECTION_TAG)) {
                        ShowDetailsProvidersSection(state = state)
                    }
                }
            }
        }
    }

    private companion object {
        private val SCREEN_WIDTH = 320.dp
        private val TINTED_PAGE = Color(0xFFF5D6D6)
        private const val SECTION_TAG = "section"
    }
}
