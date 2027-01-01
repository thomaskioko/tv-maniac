package com.thomaskioko.tvmaniac.showdetails.roborrazi

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalHeaderMotionEnabled
import com.thomaskioko.tvmaniac.core.theme.api.PageTintPicker
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.presenter.showdetails.header.ShowDetailsHeaderState
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadge
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ProviderModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.presenter.showdetails.providers.ShowDetailsProvidersState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.showdetails.ui.ShowDetailsDialogs
import com.thomaskioko.tvmaniac.showdetails.ui.ShowDetailsPage
import com.thomaskioko.tvmaniac.showdetails.ui.ShowDetailsScaffold
import com.thomaskioko.tvmaniac.showdetails.ui.components.ContinueTrackingSection
import com.thomaskioko.tvmaniac.showdetails.ui.previewCastListState
import com.thomaskioko.tvmaniac.showdetails.ui.previewCastState
import com.thomaskioko.tvmaniac.showdetails.ui.previewCrewState
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderState
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderStateInList
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderStateMarkShowWatched
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderStateMarkShowWatchedConfirm
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderStateRated
import com.thomaskioko.tvmaniac.showdetails.ui.previewHostState
import com.thomaskioko.tvmaniac.showdetails.ui.previewHostStateWithMessage
import com.thomaskioko.tvmaniac.showdetails.ui.previewNoCastAndNoCrewState
import com.thomaskioko.tvmaniac.showdetails.ui.previewNoCastState
import com.thomaskioko.tvmaniac.showdetails.ui.previewNoCrewState
import com.thomaskioko.tvmaniac.showdetails.ui.previewProvidersState
import com.thomaskioko.tvmaniac.showdetails.ui.previewRecommendedState
import com.thomaskioko.tvmaniac.showdetails.ui.previewSeasonsEpisodesState
import com.thomaskioko.tvmaniac.showdetails.ui.previewSimilarState
import com.thomaskioko.tvmaniac.showdetails.ui.previewTrailersState
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsCastSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsHeaderSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsProvidersSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsRecommendedSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSeasonEpisodesSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSimilarSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsTrailersSection
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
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
class ShowDetailsScreenScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showDetailsMarkShowWatchedMenu() {
        composeTestRule.captureMultiDevice("ShowDetailsMarkShowWatchedMenu") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = previewHeaderStateMarkShowWatched.title,
                    isHeaderEmpty = false,
                    listState = LazyListState(),
                    onHostAction = {},
                ) {
                    item(key = "header") {
                        ShowDetailsHeaderSection(state = previewHeaderStateMarkShowWatched, onAction = {})
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsMarkShowWatchedConfirm() {
        composeTestRule.captureMultiDevice("ShowDetailsMarkShowWatchedConfirm") {
            TvManiacBackground {
                ShowDetailsDialogs(state = previewHeaderStateMarkShowWatchedConfirm, onAction = {})
            }
        }
    }

    @Test
    fun showDetailsLoadedState() {
        composeTestRule.captureMultiDevice("ShowDetailsLoadedState") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = previewHeaderState.title,
                    isHeaderEmpty = false,
                    listState = LazyListState(),
                    onHostAction = {},
                ) {
                    item(key = "header") {
                        ShowDetailsHeaderSection(state = previewHeaderState, onAction = {})
                    }
                    loadedSections()
                }
            }
        }
    }

    @Test
    fun showDetailsRecommendedSection() {
        composeTestRule.captureMultiDevice("ShowDetailsRecommendedSection") {
            TvManiacBackground {
                Column {
                    ShowDetailsRecommendedSection(state = previewRecommendedState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsProvidersSection() {
        composeTestRule.captureMultiDevice("ShowDetailsProvidersSection") {
            TvManiacBackground {
                Column {
                    ShowDetailsProvidersSection(state = previewProvidersState)
                }
            }
        }
    }

    @Test
    fun showDetailsProvidersSectionOneService() {
        captureProviders(name = "ShowDetailsProvidersSectionOneService", previewProvidersState.providers[0])
    }

    @Test
    fun showDetailsProvidersSectionJoinedLabel() {
        captureProviders(
            name = "ShowDetailsProvidersSectionJoinedLabel",
            previewProvidersState.providers[1].copy(offerLabel = "Stream, Free or With Ads"),
        )
    }

    @Test
    fun showDetailsProvidersSectionLongName() {
        captureProviders(
            name = "ShowDetailsProvidersSectionLongName",
            previewProvidersState.providers[2].copy(name = "Paramount+ Amazon Channel with Showtime and Every Other Add-on"),
        )
    }

    @Test
    fun showDetailsProvidersSectionMissingLogo() {
        showPlainImages()
        captureProviders(
            name = "ShowDetailsProvidersSectionMissingLogo",
            previewProvidersState.providers[0].copy(logoUrl = null),
            previewProvidersState.providers[1].copy(logoUrl = PROVIDER_LOGO_URL),
        )
    }

    @Test
    fun showDetailsProvidersSectionGermanLargeText() {
        composeTestRule.captureMultiDevice("ShowDetailsProvidersSectionGermanLargeText") {
            val context = LocalContext.current
            val germanContext = context.createConfigurationContext(
                Configuration(context.resources.configuration).apply { setLocale(Locale.GERMANY) },
            )
            CompositionLocalProvider(LocalContext provides germanContext) {
                LargeText {
                    TvManiacBackground {
                        Column(modifier = Modifier.width(360.dp)) {
                            ShowDetailsProvidersSection(
                                state = ShowDetailsProvidersState(
                                    providers = persistentListOf(
                                        previewProvidersState.providers[1].copy(offerLabel = "Streamen, Kostenlos oder Mit Werbung"),
                                    ),
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun captureProviders(name: String, vararg providers: ProviderModel) {
        composeTestRule.captureMultiDevice(name) {
            CompositionLocalProvider(LocalInspectionMode provides false) {
                TvManiacBackground {
                    Column {
                        ShowDetailsProvidersSection(state = ShowDetailsProvidersState(providers = persistentListOf(*providers)))
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsTrailersSection() {
        composeTestRule.captureMultiDevice("ShowDetailsTrailersSection") {
            TvManiacBackground {
                Column {
                    ShowDetailsTrailersSection(state = previewTrailersState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionGermanLargeText() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionGermanLargeText") {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = 2f)) {
                TvManiacBackground {
                    Column(modifier = Modifier.width(360.dp)) {
                        ShowDetailsCastSection(
                            state = previewCastState.copy(
                                title = "Besetzung & Crew",
                                castLabel = "Besetzung",
                                seeAllLabel = "Alle anzeigen",
                            ),
                            onAction = {},
                        )
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsCastSection() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSection") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewCastState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionList() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionList") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewCastListState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionCrew() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionCrew") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewCrewState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionNoCast() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionNoCast") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewNoCastState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionNoCrew() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionNoCrew") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewNoCrewState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsCastSectionNoCastAndNoCrew() {
        composeTestRule.captureMultiDevice("ShowDetailsCastSectionNoCastAndNoCrew") {
            TvManiacBackground {
                Column {
                    ShowDetailsCastSection(state = previewNoCastAndNoCrewState, onAction = {})
                }
            }
        }
    }

    @Test
    fun showDetailsLoadedWithErrorInfoState() {
        composeTestRule.captureMultiDevice("ShowDetailsLoadedWithErrorInfoState") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostStateWithMessage,
                    title = "",
                    isHeaderEmpty = true,
                    listState = LazyListState(),
                    onHostAction = {},
                    content = {},
                )
            }
        }
    }

    @Test
    fun showDetailsRatedState() {
        composeTestRule.captureMultiDevice("ShowDetailsRatedState") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = previewHeaderStateRated.title,
                    isHeaderEmpty = false,
                    listState = LazyListState(),
                    onHostAction = {},
                ) {
                    item(key = "header") {
                        ShowDetailsHeaderSection(state = previewHeaderStateRated, onAction = {})
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsInListState() {
        composeTestRule.captureMultiDevice("ShowDetailsInListState") {
            TvManiacBackground {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = previewHeaderStateInList.title,
                    isHeaderEmpty = false,
                    listState = LazyListState(),
                    onHostAction = {},
                ) {
                    item(key = "header") {
                        ShowDetailsHeaderSection(state = previewHeaderStateInList, onAction = {})
                    }
                }
            }
        }
    }

    @Test
    fun showDetailsContinueTrackingMarkedCard() {
        composeTestRule.captureMultiDevice("ShowDetailsContinueTrackingMarkedCard") {
            TvManiacBackground {
                MarkedCardSection()
            }
        }
    }

    @Test
    fun showDetailsContinueTrackingMarkedCardLargeText() {
        composeTestRule.captureMultiDevice("ShowDetailsContinueTrackingMarkedCardLargeText") {
            LargeText {
                TvManiacBackground {
                    MarkedCardSection()
                }
            }
        }
    }

    @Test
    fun showDetailsContinueTrackingPosterRow() {
        composeTestRule.captureMultiDevice("ShowDetailsContinueTrackingPosterRow") {
            TvManiacBackground {
                Column {
                    PosterCardSection(scrollIndex = 0)
                    PosterCardSection(scrollIndex = 1)
                }
            }
        }
    }

    @Test
    fun showDetailsContinueTrackingSavingCard() {
        composeTestRule.captureMultiDevice("ShowDetailsContinueTrackingSavingCard") {
            TvManiacBackground {
                MarkedCardSection(isMarkPending = false)
            }
        }
    }

    @Test
    fun `should tint the page given a header image`() {
        capturePage(
            name = "ShowDetailsTinted",
            state = previewHeaderState.copy(headerImageUrl = HEADER_URL),
            themes = TINTED_THEMES,
            sections = { loadedSections() },
        )
    }

    @Test
    fun `should tint the menu given a header image`() {
        capturePage(
            name = "ShowDetailsTintedMenu",
            state = previewHeaderStateMarkShowWatched.copy(headerImageUrl = HEADER_URL),
            themes = TINTED_THEMES,
        )
    }

    @Test
    fun `should tint the confirm dialog given a header image`() {
        capturePage(
            name = "ShowDetailsTintedConfirm",
            state = previewHeaderStateMarkShowWatchedConfirm.copy(headerImageUrl = HEADER_URL),
            themes = TINTED_THEMES,
        )
    }

    @Test
    fun `should tint the pills given a header image`() {
        capturePills(name = "ShowDetailsTintedPills", headerImageUrl = HEADER_URL, themes = TINTED_THEMES)
    }

    @Test
    fun `should keep the accent pills given no header image`() {
        capturePills(name = "ShowDetailsPills", headerImageUrl = null)
    }

    @Test
    fun `should grow the tinted pills given large text`() {
        capturePills(name = "ShowDetailsTintedPillsLargeText", headerImageUrl = HEADER_URL, fontScale = 1.5f)
    }

    private fun capturePills(
        name: String,
        headerImageUrl: String?,
        fontScale: Float = 1f,
        themes: List<Theme> = listOf(Theme.DARK_THEME, Theme.LIGHT_THEME),
    ) {
        capturePage(
            name = name,
            state = previewHeaderState.copy(headerImageUrl = headerImageUrl, genres = MANY_GENRES),
            fontScale = fontScale,
            themes = themes,
            scrollOffset = PILLS_SCROLL,
            sections = {
                item(key = "season_episodes") {
                    ShowDetailsSeasonEpisodesSection(state = pillSeasonsState, status = previewHeaderState.status, onAction = {})
                }
                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(600.dp))
                }
            },
        )
    }

    @Test
    fun showDetailsHeaderLogo() {
        captureHeader("ShowDetailsHeaderLogo", previewHeaderState.copy(headerImageUrl = HEADER_URL, logoImageUrl = LOGO_URL))
    }

    @Test
    fun showDetailsHeaderTitle() {
        captureHeader("ShowDetailsHeaderTitle", previewHeaderState.copy(headerImageUrl = HEADER_URL))
    }

    @Test
    fun showDetailsHeaderLongTitle() {
        captureHeader("ShowDetailsHeaderLongTitle", previewHeaderState.copy(headerImageUrl = HEADER_URL, title = LONG_TITLE))
    }

    @Test
    fun showDetailsHeaderLongTitleLargeText() {
        captureHeader(
            name = "ShowDetailsHeaderLongTitleLargeText",
            state = previewHeaderState.copy(headerImageUrl = HEADER_URL, title = LONG_TITLE),
            fontScale = 1.5f,
        )
    }

    @Test
    fun showDetailsHeaderNoImage() {
        captureHeader("ShowDetailsHeaderNoImage", previewHeaderState)
    }

    @Test
    fun showDetailsHeaderStill() {
        captureHeader("ShowDetailsHeaderStill", previewHeaderState.copy(headerImageUrl = HEADER_URL), isMotionEnabled = false)
    }

    @Test
    fun showDetailsHeaderStillNoImage() {
        captureHeader("ShowDetailsHeaderStillNoImage", previewHeaderState, isMotionEnabled = false)
    }

    private fun captureHeader(name: String, state: ShowDetailsHeaderState, fontScale: Float = 1f, isMotionEnabled: Boolean = true) {
        capturePage(name = name, state = state, fontScale = fontScale, isMotionEnabled = isMotionEnabled)
    }

    private fun capturePage(
        name: String,
        state: ShowDetailsHeaderState,
        fontScale: Float = 1f,
        themes: List<Theme> = listOf(Theme.DARK_THEME, Theme.LIGHT_THEME),
        isMotionEnabled: Boolean = true,
        scrollOffset: Int = 0,
        sections: LazyListScope.() -> Unit = {},
    ) {
        showPlainImages()
        var pageColor = Color.Unspecified
        composeTestRule.captureMultiDevice(
            name = name,
            themes = themes,
            beforeCapture = { theme ->
                if (state.headerImageUrl != null) {
                    val tint = checkNotNull(PageTintPicker.pick(intArrayOf(HEADER_COLOR), theme.isDark))
                    composeTestRule.waitUntil(TINT_TIMEOUT) { pageColor == Color(tint.background) }
                    composeTestRule.waitForIdle()
                }
            },
        ) {
            CompositionLocalProvider(
                LocalInspectionMode provides false,
                LocalHeaderMotionEnabled provides isMotionEnabled,
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
            ) {
                TvManiacBackground {
                    ShowDetailsPage(
                        hostState = previewHostState,
                        headerState = state,
                        listState = LazyListState(firstVisibleItemScrollOffset = scrollOffset),
                        onHostAction = {},
                        onHeaderAction = {},
                    ) {
                        item(key = "header") {
                            pageColor = MaterialTheme.colorScheme.background
                            ShowDetailsHeaderSection(state = state, onAction = {})
                        }
                        sections()
                    }
                }
            }
        }
    }

    private fun showPlainImages() {
        val context = composeTestRule.activity
        val images = mapOf(
            HEADER_URL to plainBitmap(width = 270, height = 400) { eraseColor(HEADER_COLOR) },
            PROVIDER_LOGO_URL to plainBitmap(width = 92, height = 92) { eraseColor(HEADER_COLOR) },
            LOGO_URL to plainBitmap(width = 560, height = 200) {
                Canvas(this).drawRoundRect(40f, 20f, 520f, 200f, 40f, 40f, Paint().apply { color = 0xFFFFFFFF.toInt() })
            },
        )
        Coil.setImageLoader(
            ImageLoader.Builder(context)
                .components {
                    add(
                        Interceptor { chain ->
                            images[chain.request.data]
                                ?.let { SuccessResult(BitmapDrawable(context.resources, it), chain.request, DataSource.MEMORY_CACHE) }
                                ?: chain.proceed(chain.request)
                        },
                    )
                }
                .build(),
        )
    }

    private fun plainBitmap(width: Int, height: Int, draw: Bitmap.() -> Unit) =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply(draw)

    private companion object {
        private const val HEADER_URL = "https://image.test/header.jpg"
        private const val HEADER_COLOR = 0xFF2E6F8E.toInt()
        private const val TINT_TIMEOUT = 5_000L
        private val TINTED_THEMES = listOf(Theme.DARK_THEME, Theme.LIGHT_THEME, Theme.AMBER_THEME, Theme.CRIMSON_THEME)
        private const val PILLS_SCROLL = 700
        private val MANY_GENRES = persistentListOf(
            "Drama",
            "Science Fiction and Supernatural Mystery",
            "Action & Adventure",
            "Animation",
            "Family",
        )
        private val pillSeasonsState = previewSeasonsEpisodesState.copy(
            continueTrackingEpisodes = persistentListOf(),
            seasonsList = persistentListOf("Season 1", "Season 2", "The Lost Specials and Extended Cuts", "Season 4")
                .mapIndexed { index, season ->
                    previewSeasonsEpisodesState.seasonsList.first()
                        .copy(seasonId = index.toLong(), name = season, seasonNumber = index + 1L)
                }
                .toImmutableList(),
            numberOfSeasons = 4,
            selectedSeasonIndex = 0,
        )
        private const val LOGO_URL = "https://image.test/logo.png"
        private const val PROVIDER_LOGO_URL = "https://image.test/provider.png"
        private const val LONG_TITLE = "The Lord of the Rings: The Rings of Power and the Long Road Home"
    }
}

private fun LazyListScope.loadedSections() {
    item(key = "providers") {
        ShowDetailsProvidersSection(state = previewProvidersState)
    }
    item(key = "season_episodes") {
        ShowDetailsSeasonEpisodesSection(
            state = previewSeasonsEpisodesState,
            status = previewHeaderState.status,
            onAction = {},
        )
    }
    item(key = "trailers") {
        ShowDetailsTrailersSection(state = previewTrailersState, onAction = {})
    }
    item(key = "casts") {
        ShowDetailsCastSection(state = previewCastState, onAction = {})
    }
    item(key = "similar") {
        ShowDetailsSimilarSection(state = previewSimilarState, onAction = {})
    }
    item(key = "recommended") {
        ShowDetailsRecommendedSection(state = previewRecommendedState, onAction = {})
    }
    item(key = "bottom_spacer") {
        Spacer(modifier = Modifier.height(TvManiacSpacing.xxLarge))
    }
}

@Composable
private fun PosterCardSection(scrollIndex: Int) {
    ContinueTrackingSection(
        episodes = persistentListOf(
            continueTrackingEpisode(number = 1).copy(isWatched = true, episodeTitle = "Pilot", runtime = "54m"),
            continueTrackingEpisode(number = 2).copy(hasAired = false, daysUntilAir = 7, runtime = "45m"),
        ),
        scrollIndex = scrollIndex,
        cardStyle = ShowDetailsCardStyle.Poster,
        cardStyleLabel = "Toggle list style",
        onCardStyleClick = {},
        onEpisodeClick = {},
        onMarkWatched = {},
        onMenuItemClick = { _, _ -> },
    )
}

@Composable
private fun LargeText(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f), content = content)
}

@Composable
private fun MarkedCardSection(isMarkPending: Boolean = true) {
    Column {
        ContinueTrackingSection(
            episodes = persistentListOf(
                continueTrackingEpisode(number = 1).copy(
                    isWatched = true,
                    isMarkPending = isMarkPending,
                    watchedLabel = "Watched S01E01 · Pilot".takeIf { isMarkPending },
                    badge = EpisodeCardBadge(EpisodeCardBadgeType.WATCHED, "Watched"),
                ),
                continueTrackingEpisode(number = 2),
            ),
            scrollIndex = 0,
            cardStyle = ShowDetailsCardStyle.Compact,
            cardStyleLabel = "Toggle list style",
            onCardStyleClick = {},
            onEpisodeClick = {},
            onMarkWatched = {},
            onMenuItemClick = { _, _ -> },
            updatingEpisodeIds = persistentSetOf(1L),
        )
    }
}

private fun continueTrackingEpisode(number: Long) = ContinueTrackingEpisodeModel(
    episodeId = number,
    seasonId = 1L,
    showId = 1L,
    episodeNumber = number,
    seasonNumber = 1,
    episodeNumberFormatted = "S01 | E0$number",
    episodeTitle = "Glorious Purpose",
    imageUrl = null,
    isWatched = false,
    daysUntilAir = null,
    hasAired = true,
)
