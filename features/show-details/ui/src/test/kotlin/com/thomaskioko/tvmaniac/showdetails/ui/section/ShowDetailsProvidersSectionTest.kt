package com.thomaskioko.tvmaniac.showdetails.ui.section

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ProviderModel
import com.thomaskioko.tvmaniac.presenter.showdetails.providers.ShowDetailsProvidersState
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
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

    private fun setSection(
        state: ShowDetailsProvidersState,
        environment: @Composable (@Composable () -> Unit) -> Unit = { content -> content() },
    ) {
        composeTestRule.setContent {
            environment {
                TvManiacTheme {
                    Column(modifier = Modifier.width(SCREEN_WIDTH)) {
                        ShowDetailsProvidersSection(state = state)
                    }
                }
            }
        }
    }

    private companion object {
        private val SCREEN_WIDTH = 320.dp
    }
}
