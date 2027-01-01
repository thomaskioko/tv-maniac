package com.thomaskioko.tvmaniac.discover.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalAutoAdvanceEnabled
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverShow
import com.thomaskioko.tvmaniac.discover.ui.component.PosterCardsPager
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeExactly
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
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
class PosterCardsPagerTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should settle pager to nearest page given restored fractional offset`() {
        val shows = discoverFeaturedContentSuccess.featuredShows
        lateinit var pagerState: PagerState

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAutoAdvanceEnabled provides false) {
                pagerState = rememberPagerState(
                    initialPage = 2,
                    initialPageOffsetFraction = 0.3f,
                    pageCount = { shows.size },
                )
                PosterCardsPager(
                    pagerState = pagerState,
                    list = shows,
                    onClick = {},
                )
            }
        }

        composeTestRule.runOnIdle {
            pagerState.currentPageOffsetFraction shouldBeExactly 0f
        }
    }

    @Test
    fun `should show the header image of the show given both images`() {
        val requested = mutableListOf<Any>()

        showPager(show(), requested)

        requested shouldContain HEADER_URL
        requested shouldNotContain POSTER_URL
    }

    @Test
    fun `should open the show given a tap on the logo`() {
        val opened = showPager(show(logoImageUrl = LOGO_URL))

        logo().performClick()

        opened shouldBe listOf(discoverShow.showId)
    }

    @Test
    fun `should open the show given a tap on the image`() {
        val opened = showPager(show(logoImageUrl = LOGO_URL))

        composeTestRule.onNodeWithTag(DiscoverTestTags.featuredShowItem(discoverShow.showId))
            .performTouchInput { click(percentOffset(0.5f, 0.2f)) }

        opened shouldBe listOf(discoverShow.showId)
    }

    @Test
    fun `should expand a long overview given a tap on it`() {
        val opened = showPager(show(overview = LONG_OVERVIEW))
        val overview = composeTestRule.onNodeWithText(LONG_OVERVIEW)
        val closedTop = overview.getBoundsInRoot().top

        overview.performClick()

        overview.getBoundsInRoot().top.value shouldBeLessThan closedTop.value
        opened shouldBe emptyList()
    }

    @Test
    fun `should give TalkBack one button and heading with the title given a logo`() {
        showPager(show(logoImageUrl = LOGO_URL))

        composeTestRule.onAllNodes((hasText(TITLE) or hasContentDescription(TITLE)) and !isHidden, useUnmergedTree = true)
            .assertCountEquals(1)
            .onFirst()
            .assert(isButton and isHeading() and hasClickAction())
    }

    @Test
    @Config(sdk = [33], qualifiers = "w411dp-h914dp")
    fun `should keep the logo in one place given the overview changes`() {
        var shows by mutableStateOf(persistentListOf(show(overview = LONG_OVERVIEW)))
        setContent { PosterCardsPager(pagerState = rememberPagerState(pageCount = { shows.size }), list = shows, onClick = {}) }
        val top = logo().getBoundsInRoot().top
        val pageHeight = composeTestRule.onNodeWithTag(DiscoverTestTags.FEATURED_PAGER_TEST_TAG).getBoundsInRoot().bottom

        logo().getBoundsInRoot().bottom.value shouldBe ((pageHeight * 0.76f).value plusOrMinus 1f)

        shows = persistentListOf(show(overview = null))
        composeTestRule.waitForIdle()

        logo().assertTopPositionInRootIsEqualTo(top)
    }

    @Test
    @Config(sdk = [33], qualifiers = "w891dp-h411dp-land")
    fun `should size the logo area by the page height given a landscape screen`() {
        showPager(show(logoImageUrl = LOGO_URL))

        val page = composeTestRule.onNodeWithTag(DiscoverTestTags.FEATURED_PAGER_TEST_TAG).getBoundsInRoot()
        val logo = logo().getBoundsInRoot()

        logo.width.value shouldBe ((page.height * 0.7f).value plusOrMinus 1f)
        logo.height.value shouldBe ((page.height * 0.25f).value plusOrMinus 1f)
    }

    private fun logo() = composeTestRule.onNode(hasContentDescription(TITLE) and isHidden, useUnmergedTree = true)

    private fun show(logoImageUrl: String? = null, overview: String? = OVERVIEW): DiscoverShow = discoverShow.copy(
        title = TITLE,
        posterImageUrl = POSTER_URL,
        headerImageUrl = HEADER_URL,
        logoImageUrl = logoImageUrl,
        overView = overview,
    )

    private fun showPager(show: DiscoverShow, requested: MutableList<Any> = mutableListOf()): List<Long> {
        showFixedImages(composeTestRule.activity, requested)
        val opened = mutableListOf<Long>()
        setContent {
            PosterCardsPager(
                pagerState = rememberPagerState(pageCount = { 1 }),
                list = persistentListOf(show),
                onClick = { opened.add(it) },
            )
        }
        return opened
    }

    private fun setContent(content: @Composable () -> Unit) {
        composeTestRule.setContent {
            TvManiacTheme {
                CompositionLocalProvider(LocalAutoAdvanceEnabled provides false) { content() }
            }
        }
        composeTestRule.waitForIdle()
    }

    private companion object {
        private val isHidden = SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility)
        private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        private const val TITLE = "Gravity Falls"
        private const val POSTER_URL = "https://image.test/poster.jpg"
        private const val OVERVIEW = "Twins spend the summer."
        private val LONG_OVERVIEW = "Twins spend the summer with their great uncle in a town full of secrets. ".repeat(6)
    }
}
