package com.thomaskioko.tvmaniac.discover.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.rememberDismissState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.util.LocalAutoAdvanceEnabled
import com.thomaskioko.tvmaniac.discover.presenter.DiscoverViewState
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverShow
import com.thomaskioko.tvmaniac.discover.ui.DiscoverLazyColumn
import com.thomaskioko.tvmaniac.discover.ui.DiscoverScaffold
import com.thomaskioko.tvmaniac.discover.ui.HEADER_URL
import com.thomaskioko.tvmaniac.discover.ui.LOGO_URL
import com.thomaskioko.tvmaniac.discover.ui.NEXT_HEADER_URL
import com.thomaskioko.tvmaniac.discover.ui.discoverCatalogContentSuccess
import com.thomaskioko.tvmaniac.discover.ui.discoverFeaturedContentSuccess
import com.thomaskioko.tvmaniac.discover.ui.discoverStartWatchingContentSuccess
import com.thomaskioko.tvmaniac.discover.ui.discoverUpNextContentSuccess
import com.thomaskioko.tvmaniac.discover.ui.section.DiscoverCatalogSection
import com.thomaskioko.tvmaniac.discover.ui.section.DiscoverFeaturedSection
import com.thomaskioko.tvmaniac.discover.ui.section.DiscoverStartWatchingSection
import com.thomaskioko.tvmaniac.discover.ui.section.DiscoverUpNextSection
import com.thomaskioko.tvmaniac.discover.ui.showFixedImages
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import kotlinx.collections.immutable.toImmutableList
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
class DiscoverScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun discoverScreenLoadingState() {
        composeTestRule.captureMultiDevice("DiscoverScreenLoadingState") {
            TvManiacBackground {
                DiscoverScaffold(
                    hostState = DiscoverViewState(isLoading = true),
                    snackBarHostState = remember { SnackbarHostState() },
                    dismissSnackbarState = rememberDismissState { true },
                    onHostAction = {},
                    content = {},
                )
            }
        }
    }

    @Test
    fun discoverScreenEmptyState() {
        composeTestRule.captureMultiDevice("DiscoverScreenEmptyState") {
            TvManiacBackground {
                DiscoverScaffold(
                    hostState = DiscoverViewState(isEmpty = true),
                    snackBarHostState = remember { SnackbarHostState() },
                    dismissSnackbarState = rememberDismissState { true },
                    onHostAction = {},
                    content = {},
                )
            }
        }
    }

    @Test
    fun discoverScreenErrorState() {
        composeTestRule.captureMultiDevice("DiscoverScreenErrorState") {
            TvManiacBackground {
                DiscoverScaffold(
                    hostState = DiscoverViewState(
                        loadError = "Couldn't load shows. Can't reach TMDB. Check your connection and try again.",
                    ),
                    snackBarHostState = remember { SnackbarHostState() },
                    dismissSnackbarState = rememberDismissState { true },
                    onHostAction = {},
                    content = {},
                )
            }
        }
    }

    @Test
    fun discoverCatalogSection() {
        composeTestRule.captureMultiDevice("DiscoverCatalogSection") {
            TvManiacBackground {
                DiscoverCatalogSection(
                    state = discoverCatalogContentSuccess,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun discoverScreenDataLoadedHiddenSection() {
        composeTestRule.captureMultiDevice("DiscoverScreenDataLoadedHiddenSection") {
            TvManiacBackground {
                DiscoverScaffold(
                    hostState = DiscoverViewState(),
                    snackBarHostState = remember { SnackbarHostState() },
                    dismissSnackbarState = rememberDismissState { true },
                    onHostAction = {},
                ) {
                    DiscoverLazyColumn(
                        isRefreshing = false,
                        onSearch = {},
                        onRefresh = {},
                    ) {
                        item(key = DiscoverTestTags.FEATURED_PAGER_TEST_TAG) {
                            val pagerState = rememberPagerState(
                                pageCount = { discoverFeaturedContentSuccess.featuredShows.size },
                            )
                            DiscoverFeaturedSection(
                                state = discoverFeaturedContentSuccess,
                                pagerState = pagerState,
                                onAction = {},
                            )
                        }
                        item(key = DiscoverTestTags.UP_NEXT_SECTION_TEST_TAG) {
                            DiscoverUpNextSection(
                                state = discoverUpNextContentSuccess,
                                title = "Up Next",
                                onAction = {},
                            )
                        }
                        item(key = DiscoverTestTags.ROW_KEY_START_WATCHING) {
                            DiscoverStartWatchingSection(
                                state = discoverStartWatchingContentSuccess.copy(startWatchingVisible = false),
                                onAction = {},
                            )
                        }
                        item(key = DiscoverTestTags.CATALOG_SECTION_TEST_TAG) {
                            DiscoverCatalogSection(
                                state = discoverCatalogContentSuccess.copy(topRatedVisible = false),
                                onAction = {},
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun discoverScreenDataLoaded() {
        composeTestRule.captureMultiDevice("DiscoverScreenDataLoaded") {
            TvManiacBackground {
                DiscoverScaffold(
                    hostState = DiscoverViewState(),
                    snackBarHostState = remember { SnackbarHostState() },
                    dismissSnackbarState = rememberDismissState { true },
                    onHostAction = {},
                ) {
                    DiscoverLazyColumn(
                        isRefreshing = false,
                        onSearch = {},
                        onRefresh = {},
                    ) {
                        item(key = DiscoverTestTags.FEATURED_PAGER_TEST_TAG) {
                            val pagerState = rememberPagerState(
                                pageCount = { discoverFeaturedContentSuccess.featuredShows.size },
                            )
                            DiscoverFeaturedSection(
                                state = discoverFeaturedContentSuccess,
                                pagerState = pagerState,
                                onAction = {},
                            )
                        }
                        item(key = DiscoverTestTags.UP_NEXT_SECTION_TEST_TAG) {
                            DiscoverUpNextSection(
                                state = discoverUpNextContentSuccess,
                                title = "Up Next",
                                onAction = {},
                            )
                        }
                        item(key = DiscoverTestTags.ROW_KEY_START_WATCHING) {
                            DiscoverStartWatchingSection(
                                state = discoverStartWatchingContentSuccess,
                                onAction = {},
                            )
                        }
                        item(key = DiscoverTestTags.CATALOG_SECTION_TEST_TAG) {
                            DiscoverCatalogSection(
                                state = discoverCatalogContentSuccess,
                                onAction = {},
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun discoverHeroLogo() {
        captureHero("DiscoverHeroLogo", hero(logoImageUrl = LOGO_URL))
    }

    @Test
    fun discoverHeroTitle() {
        captureHero("DiscoverHeroTitle", hero())
    }

    @Test
    fun discoverHeroLongTitle() {
        captureHero("DiscoverHeroLongTitle", hero(title = "The Lord of the Rings: The Rings of Power and the Long Road Home"))
    }

    @Test
    fun discoverHeroNoImage() {
        captureHero("DiscoverHeroNoImage", hero(headerImageUrl = null))
    }

    @Test
    fun discoverHeroNoOverview() {
        captureHero("DiscoverHeroNoOverview", hero(logoImageUrl = LOGO_URL, overview = null))
    }

    @Test
    fun discoverHeroOneShow() {
        captureHero("DiscoverHeroOneShow", hero(logoImageUrl = LOGO_URL).take(1))
    }

    @Test
    fun discoverHeroSwipe() {
        val shows = hero(logoImageUrl = LOGO_URL).take(2)
        var isHeld = false
        captureHero("DiscoverHeroSwipe", listOf(shows[0], shows[1].copy(headerImageUrl = NEXT_HEADER_URL))) {
            if (!isHeld) {
                composeTestRule.onNodeWithTag(DiscoverTestTags.FEATURED_PAGER_TEST_TAG).performTouchInput {
                    down(center)
                    moveBy(Offset(-width / 2f, 0f))
                }
                composeTestRule.waitForIdle()
                isHeld = true
            }
        }
    }

    private fun hero(
        title: String = "Loki",
        headerImageUrl: String? = HEADER_URL,
        logoImageUrl: String? = null,
        overview: String? = HERO_OVERVIEW,
    ): List<DiscoverShow> = discoverFeaturedContentSuccess.featuredShows.map {
        it.copy(title = title, headerImageUrl = headerImageUrl, logoImageUrl = logoImageUrl, overView = overview)
    }

    private fun captureHero(name: String, shows: List<DiscoverShow>, beforeCapture: () -> Unit = {}) {
        showFixedImages(composeTestRule.activity)
        composeTestRule.captureMultiDevice(name, beforeCapture = { beforeCapture() }) {
            CompositionLocalProvider(LocalInspectionMode provides false, LocalAutoAdvanceEnabled provides false) {
                TvManiacBackground {
                    DiscoverScaffold(
                        hostState = DiscoverViewState(),
                        snackBarHostState = remember { SnackbarHostState() },
                        dismissSnackbarState = rememberDismissState { true },
                        onHostAction = {},
                    ) {
                        Column {
                            DiscoverFeaturedSection(
                                state = discoverFeaturedContentSuccess.copy(featuredShows = shows.toImmutableList()),
                                onAction = {},
                            )
                        }
                    }
                }
            }
        }
    }

    private companion object {
        private const val HERO_OVERVIEW = "After stealing the Tesseract during the events of Avengers: Endgame, an alternate " +
            "version of Loki is brought to the mysterious Time Variance Authority, a bureaucratic organization " +
            "that exists outside of time and space and monitors the timeline."
    }
}
