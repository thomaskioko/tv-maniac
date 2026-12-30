package com.thomaskioko.tvmaniac.seasondetails.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.api.SeasonRating
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveRatingInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.FetchPreviousSeasonsInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.MarkSeasonUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.MarkSeasonWatchedInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.ObservableSeasonDetailsInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.ObserveSeasonWatchProgressInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.ObserveUnwatchedInPreviousSeasonsInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.SeasonDetailsInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.api.model.SeasonWatchProgress
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeUnwatchedCall
import com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeWatchedCall
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.seasondetails.api.model.EpisodeDetails
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.seasondetails.presenter.data.buildSeasonDetailsLoaded
import com.thomaskioko.tvmaniac.seasondetails.presenter.data.buildSeasonDetailsWithEpisodes
import com.thomaskioko.tvmaniac.seasondetails.presenter.model.EpisodeDetailsModel
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

private fun LocalDate.toEpochMillis(): Long =
    atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

class SeasonPresenterTest : BaseLocalizerTest() {

    private val localizer = FakeLocalizer()
    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val logger = FakeLogger()
    private val seasonDetailsRepository = FakeSeasonDetailsRepository()
    private val castRepository = FakeCastRepository()
    private val episodeRepository = FakeEpisodeRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val navigator = FakeNavigator()
    private val datastoreRepository = FakeDatastoreRepository()
    private val followedShowsRepository = FakeFollowedShowsRepository()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val unwatchedEpisode = EpisodeDetails(
        id = 12345,
        seasonId = 12343,
        name = "Episode 1",
        overview = "Episode overview",
        episodeNumber = 1,
        runtime = 45,
        voteAverage = 8.0,
        voteCount = 100,
        isWatched = false,
        seasonNumber = 1,
        stillPath = "/image.jpg",
        firstAired = LocalDate(2020, 1, 1).toEpochMillis(),
        daysUntilAir = null,
        hasAired = true,
    )

    private val twoUnwatchedEpisodes = listOf(unwatchedEpisode, unwatchedEpisode.copy(id = 12346, episodeNumber = 2))

    private lateinit var presenter: SeasonDetailsPresenter

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        presenter = buildSeasonDetailsPresenter()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should emit InitialSeasonsState when no data is fetched`() = runTest {
        presenter.state.test { awaitItem() shouldBe SeasonDetailsModel.Empty }
    }

    @Test
    fun `should emit season user rating given rating is observed`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodeCount = 1))
        castRepository.setSeasonCast(emptyList())
        ratingsRepository.setSeasonRating(SeasonRating(userRating = 8, pendingAction = PendingAction.NOTHING))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().userRating shouldBe 8
        }
    }

    @Test
    fun `should navigate to rating sheet given season rating clicked`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodeCount = 1))
        castRepository.setSeasonCast(emptyList())

        presenter.dispatch(SeasonRatingClicked)
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
        route.param.ratingType shouldBe RatingSheetType.SEASON
        route.param.id shouldBe 12343L
    }

    @Test
    fun `should open the episode given an episode row is clicked`() = runTest {
        presenter.dispatch(EpisodeClicked(id = 2L))
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.lastNavigatedRoute shouldBe EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = 2L))
    }

    @Test
    fun `should open the person sheet given a cast member is tapped`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodeCount = 1))
        castRepository.setSeasonCast(emptyList())

        presenter.dispatch(SeasonDetailsCastClicked(personId = 15440L))
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.lastActivatedOverlay shouldBe PersonSheetRoute(personId = 15440L, showId = 1L)
    }

    @Test
    fun `should emit SeasonDetailsContent when data is fetched`() = runTest {
        val seasonDetails = buildSeasonDetailsWithEpisodes(
            episodeCount = 1,
            episodes = listOf(
                EpisodeDetails(
                    runtime = 45,
                    overview = "The journey to reunite the Ingham family continues as they travel to the USA.",
                    episodeNumber = 1,
                    stillPath = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                    name = "Some title",
                    seasonId = 12343,
                    id = 12345,
                    seasonNumber = 0,
                    voteAverage = 8.0,
                    voteCount = 4958,
                    isWatched = false,
                    firstAired = LocalDate(2020, 1, 1).toEpochMillis(),
                    daysUntilAir = null,
                    hasAired = true,
                ),
            ),
        )

        seasonDetailsRepository.setSeasonsResult(seasonDetails)
        castRepository.setSeasonCast(emptyList())

        val expectedResult = buildSeasonDetailsLoaded(
            episodeDetailsList = persistentListOf(
                EpisodeDetailsModel(
                    id = 12345,
                    seasonId = 12343,
                    episodeTitle = "Some title",
                    episodeNumberTitle = "E1 • Some title",
                    overview = "The journey to reunite the Ingham family continues as they travel to the USA.",
                    imageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                    runtime = 45,
                    voteCount = 4958,
                    episodeNumber = 1,
                    seasonNumber = 0,
                    seasonEpisodeNumber = "S00 | E1",
                    isWatched = false,
                    daysUntilAir = null,
                    hasAired = true,
                    hasPreviousUnwatched = false,
                    menuItems = unwatchedMenu("S00E01"),
                ),
            ),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem() shouldBe expectedResult
        }
    }

    @Test
    fun `should update state when ReloadSeasonDetails action is dispatched and data is fetched`() = runTest {
        val updatedDetails = buildSeasonDetailsWithEpisodes(
            episodeCount = 1,
            episodes = listOf(
                EpisodeDetails(
                    id = 1,
                    seasonId = 2L,
                    name = "Episode 1",
                    overview = "Episode 1 Overview",
                    episodeNumber = 1,
                    runtime = 123L,
                    voteAverage = 4.5,
                    voteCount = 100,
                    isWatched = false,
                    seasonNumber = 1,
                    stillPath = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                    firstAired = LocalDate(2020, 1, 1).toEpochMillis(),
                    daysUntilAir = null,
                    hasAired = true,
                ),
            ),
        )
        val updatedCast = listOf(
            SeasonCast(
                cast_id = Id(1L),
                trakt_id = Id(1L),
                name = "Updated Actor",
                character_name = "Updated Character",
                episode_count = null,
                profile_path = "updated_profile_path",
            ),
        )

        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty

            seasonDetailsRepository.setSeasonsResult(updatedDetails)
            castRepository.setSeasonCast(updatedCast)

            awaitItem() shouldBe SeasonDetailsModel(
                isSeasonDetailsUpdating = false,
                dialogState = SeasonDialogState.Hidden,
                seasonImages = persistentListOf(),
                expandEpisodeItems = false,
                watchProgress = 0F,
                isSeasonWatched = false,
                episodeCount = 1,
                seasonId = 12343,
                seasonName = "Season 01",
                seasonOverview = "After stealing the Tesseract in Avengers: Endgame, Loki lands before the Time Variance Authority.",
                imageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                episodeDetailsList = persistentListOf(
                    EpisodeDetailsModel(
                        id = 1,
                        seasonId = 2,
                        episodeTitle = "Episode 1",
                        overview = "Episode 1 Overview",
                        episodeNumberTitle = "E1 • Episode 1",
                        runtime = 123L,
                        voteCount = 100,
                        imageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                        episodeNumber = 1,
                        seasonNumber = 1,
                        seasonEpisodeNumber = "S01 | E1",
                        isWatched = false,
                        daysUntilAir = null,
                        hasAired = true,
                        hasPreviousUnwatched = false,
                        menuItems = unwatchedMenu("S01E01"),
                    ),
                ),
                seasonCast = persistentListOf(),
            )

            val state = awaitItem()
            state.seasonName shouldBe "Season 01"
            state.episodeCount shouldBe 1
            state.episodeDetailsList.size shouldBe 1
            state.seasonCast.size shouldBe 1

            presenter.dispatch(ReloadSeasonDetails)

            val updatedState = awaitItem()
            updatedState.seasonName shouldBe "Season 01"
            updatedState.episodeCount shouldBe 1
            updatedState.episodeDetailsList.size shouldBe 1
            updatedState.seasonCast[0].name shouldBe "Updated Actor"
        }
    }

    @Test
    fun `should navigate back when SeasonDetailsBackClicked action is dispatched`() = runTest {
        presenter.dispatch(SeasonDetailsBackClicked)

        advanceUntilIdle()

        navigator.navigateBackCount shouldBe 1
    }

    @Test
    fun `should show gallery when ShowGallery action is dispatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty

            presenter.dispatch(ShowGallery)

            val updatedState = awaitItem()
            updatedState.dialogState.shouldBeInstanceOf<SeasonDialogState.Gallery>()

            presenter.dispatch(DismissDialog)

            val dismissedState = awaitItem()
            dismissedState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
        }
    }

    @Test
    fun `should display correct watch progress percentage`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(
                showId = 1L,
                seasonNumber = 1L,
                watchedCount = 5,
                totalCount = 10,
            ),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty

            val state = awaitItem()
            state.watchProgress shouldBe 0.5f
            state.watchedEpisodeCount shouldBe 5
        }
    }

    @Test
    fun `should show season as fully watched when all episodes watched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(
                showId = 1L,
                seasonNumber = 1L,
                watchedCount = 10,
                totalCount = 10,
            ),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty

            val state = awaitItem()
            state.watchProgress shouldBe 1f
            state.isSeasonWatched shouldBe true
        }
    }

    @Test
    fun `should show season watch state dialog when toggling watched season`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(
                showId = 1L,
                seasonNumber = 1L,
                watchedCount = 10,
                totalCount = 10,
            ),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkSeasonAsUnwatched)

            val state = awaitItem()
            state.dialogState.shouldBeInstanceOf<SeasonDialogState.UnwatchSeasonConfirmation>()
        }
    }

    @Test
    fun `should dismiss season watch state dialog when DismissDialog action is dispatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(
                showId = 1L,
                seasonNumber = 1L,
                watchedCount = 10,
                totalCount = 10,
            ),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkSeasonAsUnwatched)
            awaitItem().dialogState.shouldBeInstanceOf<SeasonDialogState.UnwatchSeasonConfirmation>()

            presenter.dispatch(DismissDialog)
            awaitItem().dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
        }
    }

    @Test
    fun `should toggle episode header expansion when OnEpisodeHeaderClicked is dispatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty

            presenter.dispatch(OnEpisodeHeaderClicked)

            val expandedState = awaitItem()
            expandedState.expandEpisodeItems shouldBe true

            presenter.dispatch(OnEpisodeHeaderClicked)

            val collapsedState = awaitItem()
            collapsedState.expandEpisodeItems shouldBe false
        }
    }

    @Test
    fun `should open the rating sheet given quick rate is on and a single episode is marked watched`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())

        presenter.dispatch(
            MarkEpisodeWatched(
                episodeId = 12345,
                seasonNumber = 1,
                episodeNumber = 1,
                hasPreviousUnwatched = false,
            ),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
        route.param.id shouldBe 12345L
    }

    @Test
    fun `should not open the rating sheet given quick rate is off`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())

        presenter.dispatch(
            MarkEpisodeWatched(
                episodeId = 12345,
                seasonNumber = 1,
                episodeNumber = 1,
                hasPreviousUnwatched = false,
            ),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall.shouldNotBeNull()
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should open the watch date sheet given the check button is long pressed`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty

            presenter.dispatch(
                EpisodeWatchedLongPressed(episodeId = 12345, seasonNumber = 1, episodeNumber = 1),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.target shouldBe WatchDateSelectionTarget.EPISODE
            route.param.showId shouldBe 1
            route.param.episodeId shouldBe 12345
            route.param.seasonNumber shouldBe 1
            route.param.episodeNumber shouldBe 1
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not open the rating sheet given previous episodes are marked watched too`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        datastoreRepository.saveQuickRateEnabled(true)
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(
                MarkEpisodeWatched(
                    episodeId = 12345,
                    seasonNumber = 1,
                    episodeNumber = 5,
                    hasPreviousUnwatched = true,
                ),
            )
            awaitItem()

            presenter.dispatch(ConfirmDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            navigator.activatedOverlays.none { it is RatingSheetRoute } shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not open the rating sheet given a whole season is marked watched`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        datastoreRepository.saveQuickRateEnabled(true)
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkSeasonAsWatched(hasUnwatchedInPreviousSeasons = false))
            awaitItem()

            presenter.dispatch(ConfirmDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            navigator.activatedOverlays.none { it is RatingSheetRoute } shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should mark the episode given a tap with no earlier unwatched episode`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = listOf(unwatchedEpisode)))
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12345))
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkEpisodeWatchedCall shouldBe MarkEpisodeWatchedCall(
                showId = 1,
                episodeId = 12345,
                seasonNumber = 1,
                episodeNumber = 1,
            )
            navigator.activatedOverlays.shouldBeEmpty()
            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()
        }
    }

    @Test
    fun `should open the date sheet given a tap while custom watch date is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = listOf(unwatchedEpisode)))
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12345))
            testDispatcher.scheduler.advanceUntilIdle()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.episodeId shouldBe 12345
            route.param.episodeNumber shouldBe 1
            route.param.markPrevious shouldBe false
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()
        }
    }

    @Test
    fun `should ask about earlier episodes before the date sheet given custom watch date is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = twoUnwatchedEpisodes))
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12346))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousEpisodesConfirmation>()
            navigator.activatedOverlays.shouldBeEmpty()

            presenter.dispatch(SecondaryDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
            navigator.activatedOverlays.shouldContainExactly(
                WatchDateSelectionRoute(
                    WatchDateSelectionParam(
                        target = WatchDateSelectionTarget.EPISODE,
                        showId = 1,
                        episodeId = 12346,
                        seasonNumber = 1,
                        episodeNumber = 2,
                        markPrevious = false,
                    ),
                ),
            )
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        }
    }

    @Test
    fun `should mark only the current episode given the earlier ones are skipped while custom watch date is off`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = twoUnwatchedEpisodes))
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12346))
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(SecondaryDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkEpisodeWatchedCall shouldBe MarkEpisodeWatchedCall(
                showId = 1,
                episodeId = 12346,
                seasonNumber = 1,
                episodeNumber = 2,
            )
            navigator.activatedOverlays.shouldBeEmpty()
            expectMostRecentItem().dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
        }
    }

    @Test
    fun `should show the episode as ready given the mark with earlier episodes is cancelled`() = runTest {
        episodeRepository.setMarkEpisodeWatchedBehavior { throw CancellationException("cancelled") }
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = twoUnwatchedEpisodes))
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12346))
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ConfirmDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show the episode as updating given the mark runs`() = runTest {
        val upload = CompletableDeferred<Unit>()
        episodeRepository.setMarkEpisodeWatchedBehavior { upload.await() }
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = listOf(unwatchedEpisode)))
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12345))
            testDispatcher.scheduler.runCurrent()

            val marking = expectMostRecentItem()
            marking.updatingEpisodeIds shouldContainExactly setOf(12345L)
            marking.isEpisodeUpdating shouldBe true
            marking.episodeDetailsList.single().isEpisodeUpdating shouldBe true

            upload.complete(Unit)
            testDispatcher.scheduler.runCurrent()

            val marked = expectMostRecentItem()
            marked.updatingEpisodeIds.shouldBeEmpty()
            marked.isEpisodeUpdating shouldBe false
        }
    }

    @Test
    fun `should dismiss mark previous dialog when DismissDialog is dispatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty

            presenter.dispatch(
                MarkEpisodeWatched(
                    episodeId = 12345,
                    seasonNumber = 1,
                    episodeNumber = 5,
                    hasPreviousUnwatched = true,
                ),
            )

            testDispatcher.scheduler.advanceUntilIdle()

            val dialogState = awaitItem()
            dialogState.dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousEpisodesConfirmation>()

            presenter.dispatch(DismissDialog)

            testDispatcher.scheduler.advanceUntilIdle()

            val dismissedState = awaitItem()
            dismissedState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
        }
    }

    @Test
    fun `should open the date sheet for the current episode given the earlier ones are skipped from the dialog`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(
                MarkEpisodeWatched(
                    episodeId = 12345,
                    seasonNumber = 1,
                    episodeNumber = 5,
                    hasPreviousUnwatched = true,
                ),
            )

            testDispatcher.scheduler.advanceUntilIdle()

            val dialogState = awaitItem()
            dialogState.dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousEpisodesConfirmation>()

            presenter.dispatch(SecondaryDialogAction)

            testDispatcher.scheduler.advanceUntilIdle()

            val finalState = expectMostRecentItem()
            finalState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
            finalState.updatingEpisodeIds.shouldBeEmpty()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.target shouldBe WatchDateSelectionTarget.EPISODE
            route.param.showId shouldBe 1
            route.param.episodeId shouldBe 12345
            route.param.seasonNumber shouldBe 1
            route.param.episodeNumber shouldBe 5
            route.param.markPrevious shouldBe false
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        }
    }

    @Test
    fun `should unwatch episode when ConfirmDialogAction is dispatched from mark episode unwatched dialog`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty

            presenter.dispatch(MarkEpisodeUnwatched(episodeId = 12345))

            val dialogState = awaitItem()
            val dialog = dialogState.dialogState
            dialog.shouldBeInstanceOf<SeasonDialogState.UnwatchEpisodeConfirmation>()
            dialog.primaryChange.episodeId shouldBe 12345

            presenter.dispatch(ConfirmDialogAction)

            testDispatcher.scheduler.advanceUntilIdle()

            val finalState = expectMostRecentItem()
            finalState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
            finalState.updatingEpisodeIds.shouldBeEmpty()

            episodeRepository.lastMarkEpisodeUnwatchedCall shouldBe MarkEpisodeUnwatchedCall(
                showId = 1,
                episodeId = 12345,
            )
        }
    }

    @Test
    fun `should show mark previous seasons dialog when marking season with unwatched previous seasons`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setUnwatchedCountInPreviousSeasons(5)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.hasUnwatchedInPreviousSeasons shouldBe true

            presenter.dispatch(MarkSeasonAsWatched(hasUnwatchedInPreviousSeasons = true))

            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem()
            state.dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousSeasonsConfirmation>()
        }
    }

    @Test
    fun `should mark season with previous seasons when ConfirmDialogAction is dispatched from mark previous seasons dialog`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setUnwatchedCountInPreviousSeasons(3)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkSeasonAsWatched(hasUnwatchedInPreviousSeasons = true))

            testDispatcher.scheduler.advanceUntilIdle()

            val dialogState = awaitItem()
            dialogState.dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousSeasonsConfirmation>()

            presenter.dispatch(ConfirmDialogAction)

            testDispatcher.scheduler.advanceUntilIdle()

            val finalState = awaitItem()
            finalState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.target shouldBe WatchDateSelectionTarget.SEASON
            route.param.showId shouldBe 1
            route.param.seasonNumber shouldBe 1
            route.param.markPrevious shouldBe true
            episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
        }
    }

    @Test
    fun `should mark only current season when SecondaryDialogAction is dispatched from mark previous seasons dialog`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setUnwatchedCountInPreviousSeasons(3)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkSeasonAsWatched(hasUnwatchedInPreviousSeasons = true))

            testDispatcher.scheduler.advanceUntilIdle()

            val dialogState = awaitItem()
            dialogState.dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousSeasonsConfirmation>()

            presenter.dispatch(SecondaryDialogAction)

            testDispatcher.scheduler.advanceUntilIdle()

            val finalState = awaitItem()
            finalState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.target shouldBe WatchDateSelectionTarget.SEASON
            route.param.showId shouldBe 1
            route.param.seasonNumber shouldBe 1
            route.param.markPrevious shouldBe false
            episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
        }
    }

    @Test
    fun `should dismiss mark previous seasons dialog when DismissDialog is dispatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setUnwatchedCountInPreviousSeasons(3)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkSeasonAsWatched(hasUnwatchedInPreviousSeasons = true))

            testDispatcher.scheduler.advanceUntilIdle()

            val dialogState = awaitItem()
            dialogState.dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousSeasonsConfirmation>()

            presenter.dispatch(DismissDialog)

            val dismissedState = awaitItem()
            dismissedState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
        }
    }

    @Test
    fun `should close gallery when DismissDialog is dispatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(ShowGallery)
            awaitItem().dialogState.shouldBeInstanceOf<SeasonDialogState.Gallery>()

            presenter.dispatch(DismissDialog)

            awaitItem().dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()
        }
    }

    @Test
    fun `should dismiss unwatch dialog when DismissDialog is dispatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkEpisodeUnwatched(episodeId = 12345))

            val dialogState = awaitItem()
            dialogState.dialogState.shouldBeInstanceOf<SeasonDialogState.UnwatchEpisodeConfirmation>()

            presenter.dispatch(DismissDialog)

            val dismissedState = awaitItem()
            dismissedState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()

            episodeRepository.lastMarkEpisodeUnwatchedCall shouldBe null
        }
    }

    @Test
    fun `should mark season watched without the sheet given custom watch date is off`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setUnwatchedCountInPreviousSeasons(0L)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkSeasonAsWatched(hasUnwatchedInPreviousSeasons = false))

            awaitItem().dialogState.shouldBeInstanceOf<SeasonDialogState.WatchSeasonConfirmation>()

            presenter.dispatch(ConfirmDialogAction)

            testDispatcher.scheduler.advanceUntilIdle()

            cancelAndIgnoreRemainingEvents()

            episodeRepository.lastMarkSeasonWatchedCall.shouldNotBeNull()
            navigator.activatedOverlays.none { it is WatchDateSelectionRoute } shouldBe true
        }
    }

    @Test
    fun `should mark season watched after confirming dialog when no unwatched previous seasons`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setUnwatchedCountInPreviousSeasons(0L)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(MarkSeasonAsWatched(hasUnwatchedInPreviousSeasons = false))

            awaitItem().dialogState.shouldBeInstanceOf<SeasonDialogState.WatchSeasonConfirmation>()
            episodeRepository.lastMarkSeasonWatchedCall shouldBe null

            presenter.dispatch(ConfirmDialogAction)

            testDispatcher.scheduler.advanceUntilIdle()

            cancelAndIgnoreRemainingEvents()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.target shouldBe WatchDateSelectionTarget.SEASON
            route.param.showId shouldBe 1
            route.param.seasonNumber shouldBe 1
            route.param.markPrevious shouldBe false
            episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
        }
    }

    @Test
    fun `should update watch progress when episode is marked as watched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 0, totalCount = 10),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.watchedEpisodeCount shouldBe 0
            loadedState.watchProgress shouldBe 0f

            episodeRepository.setSeasonWatchProgress(
                SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 1, totalCount = 10),
            )

            presenter.dispatch(
                MarkEpisodeWatched(
                    episodeId = 12345,
                    seasonNumber = 1,
                    episodeNumber = 1,
                    hasPreviousUnwatched = false,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = awaitItem()
            updatedState.watchedEpisodeCount shouldBe 1
            updatedState.watchProgress shouldBe 0.1f

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should update watch progress when episode is marked as unwatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 5, totalCount = 10),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.watchedEpisodeCount shouldBe 5
            loadedState.watchProgress shouldBe 0.5f

            presenter.dispatch(MarkEpisodeUnwatched(episodeId = 12345))
            awaitItem()

            presenter.dispatch(ConfirmDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            val dialogDismissedState = expectMostRecentItem()
            dialogDismissedState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()

            episodeRepository.setSeasonWatchProgress(
                SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 4, totalCount = 10),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = expectMostRecentItem()
            updatedState.watchedEpisodeCount shouldBe 4
            updatedState.watchProgress shouldBe 0.4f
        }
    }

    @Test
    fun `should show season as watched when all episodes are watched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 9, totalCount = 10),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.isSeasonWatched shouldBe false

            episodeRepository.setSeasonWatchProgress(
                SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 10, totalCount = 10),
            )

            presenter.dispatch(
                MarkEpisodeWatched(
                    episodeId = 12345,
                    seasonNumber = 1,
                    episodeNumber = 10,
                    hasPreviousUnwatched = false,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = awaitItem()
            updatedState.isSeasonWatched shouldBe true
            updatedState.watchProgress shouldBe 1.0f

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should update watch progress when season is marked as watched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 3, totalCount = 10),
        )
        episodeRepository.setUnwatchedCountInPreviousSeasons(0L)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.watchedEpisodeCount shouldBe 3
            loadedState.isSeasonWatched shouldBe false

            episodeRepository.setSeasonWatchProgress(
                SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 10, totalCount = 10),
            )

            presenter.dispatch(MarkSeasonAsWatched(hasUnwatchedInPreviousSeasons = false))
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = awaitItem()
            updatedState.watchedEpisodeCount shouldBe 10
            updatedState.isSeasonWatched shouldBe true
            updatedState.watchProgress shouldBe 1.0f

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show season as unwatched when episode is unmarked from fully watched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 10, totalCount = 10),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.isSeasonWatched shouldBe true
            loadedState.watchProgress shouldBe 1.0f

            presenter.dispatch(MarkEpisodeUnwatched(episodeId = 12345))
            awaitItem()

            presenter.dispatch(ConfirmDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            val dialogDismissedState = expectMostRecentItem()
            dialogDismissedState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()

            episodeRepository.setSeasonWatchProgress(
                SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 9, totalCount = 10),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = expectMostRecentItem()
            updatedState.isSeasonWatched shouldBe false
            updatedState.watchProgress shouldBe 0.9f
            updatedState.watchedEpisodeCount shouldBe 9
        }
    }

    @Test
    fun `should update watch progress when season is marked as unwatched`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 10, totalCount = 10),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.isSeasonWatched shouldBe true
            loadedState.watchProgress shouldBe 1.0f

            presenter.dispatch(MarkSeasonAsUnwatched)
            val dialogState = awaitItem()
            dialogState.dialogState.shouldBeInstanceOf<SeasonDialogState.UnwatchSeasonConfirmation>()

            presenter.dispatch(ConfirmDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            val dialogDismissedState = awaitItem()
            dialogDismissedState.dialogState.shouldBeInstanceOf<SeasonDialogState.Hidden>()

            episodeRepository.setSeasonWatchProgress(
                SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 0, totalCount = 10),
            )

            val updatedState = awaitItem()
            updatedState.isSeasonWatched shouldBe false
            updatedState.watchProgress shouldBe 0f
            updatedState.watchedEpisodeCount shouldBe 0
        }
    }

    @Test
    fun `should show unwatch dialog when ToggleEpisodeWatched is dispatched for watched episode`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes(
            episodes = listOf(
                EpisodeDetails(
                    id = 12345,
                    seasonId = 12343,
                    name = "Episode 1",
                    overview = "Episode overview",
                    episodeNumber = 1,
                    runtime = 45,
                    voteAverage = 8.0,
                    voteCount = 100,
                    isWatched = true,
                    seasonNumber = 1,
                    stillPath = "/image.jpg",
                    firstAired = LocalDate(2020, 1, 1).toEpochMillis(),
                    daysUntilAir = null,
                    hasAired = true,
                ),
            ),
        )
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12345))

            val state = awaitItem()
            state.dialogState.shouldBeInstanceOf<SeasonDialogState.UnwatchEpisodeConfirmation>()
        }
    }

    @Test
    fun `should mark episode watched when ToggleEpisodeWatched is dispatched for unwatched episode`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes(
            episodes = listOf(
                EpisodeDetails(
                    id = 12345,
                    seasonId = 12343,
                    name = "Episode 1",
                    overview = "Episode overview",
                    episodeNumber = 1,
                    runtime = 45,
                    voteAverage = 8.0,
                    voteCount = 100,
                    isWatched = false,
                    seasonNumber = 1,
                    stillPath = "/image.jpg",
                    firstAired = LocalDate(2020, 1, 1).toEpochMillis(),
                    daysUntilAir = null,
                    hasAired = true,
                ),
            ),
        )
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12345))

            testDispatcher.scheduler.advanceUntilIdle()

            cancelAndIgnoreRemainingEvents()

            episodeRepository.lastMarkEpisodeWatchedCall shouldBe MarkEpisodeWatchedCall(
                showId = 1,
                episodeId = 12345,
                seasonNumber = 1,
                episodeNumber = 1,
            )
        }
    }

    @Test
    fun `should name the mark watched action given marking an episode watched fails`() = runTest {
        presenter = buildSeasonDetailsPresenter(
            errorToStringMapper = ErrorToStringMapper { _, action -> action?.name ?: "none" },
        )
        seasonDetailsRepository.setSeasonsResult(
            buildSeasonDetailsWithEpisodes(
                episodes = listOf(unwatchedEpisode),
            ),
        )
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("upload failed") }

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            awaitItem()

            presenter.dispatch(ToggleEpisodeWatched(episodeId = 12345))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().message?.message shouldBe ErrorAction.MarkWatched.name
        }
    }

    @Test
    fun `should show unwatch dialog when ToggleSeasonWatched is dispatched for watched season`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 10, totalCount = 10),
        )

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.isSeasonWatched shouldBe true

            presenter.dispatch(ToggleSeasonWatched)

            val state = awaitItem()
            state.dialogState.shouldBeInstanceOf<SeasonDialogState.UnwatchSeasonConfirmation>()
        }
    }

    @Test
    fun `should show watch dialog when ToggleSeasonWatched is dispatched for unwatched season`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 0, totalCount = 10),
        )
        episodeRepository.setUnwatchedCountInPreviousSeasons(0L)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.isSeasonWatched shouldBe false

            presenter.dispatch(ToggleSeasonWatched)

            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem()
            state.dialogState.shouldBeInstanceOf<SeasonDialogState.WatchSeasonConfirmation>()

            presenter.dispatch(ConfirmDialogAction)

            testDispatcher.scheduler.advanceUntilIdle()

            cancelAndIgnoreRemainingEvents()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.target shouldBe WatchDateSelectionTarget.SEASON
            route.param.showId shouldBe 1
            route.param.seasonNumber shouldBe 1
            route.param.markPrevious shouldBe false
            episodeRepository.lastMarkSeasonWatchedCall.shouldBeNull()
        }
    }

    @Test
    fun `should not mark season watched when watch dialog is dismissed`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 0, totalCount = 10),
        )
        episodeRepository.setUnwatchedCountInPreviousSeasons(0L)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.isSeasonWatched shouldBe false

            presenter.dispatch(ToggleSeasonWatched)

            testDispatcher.scheduler.advanceUntilIdle()

            awaitItem().dialogState.shouldBeInstanceOf<SeasonDialogState.WatchSeasonConfirmation>()

            presenter.dispatch(DismissDialog)

            testDispatcher.scheduler.advanceUntilIdle()

            awaitItem().dialogState shouldBe SeasonDialogState.Hidden

            cancelAndIgnoreRemainingEvents()

            episodeRepository.lastMarkSeasonWatchedCall shouldBe null
        }
    }

    @Test
    fun `should show mark previous seasons dialog when ToggleSeasonWatched is dispatched with unwatched previous seasons`() = runTest {
        val initialDetails = buildSeasonDetailsWithEpisodes()
        seasonDetailsRepository.setSeasonsResult(initialDetails)
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setSeasonWatchProgress(
            SeasonWatchProgress(showId = 1, seasonNumber = 1, watchedCount = 0, totalCount = 10),
        )
        episodeRepository.setUnwatchedCountInPreviousSeasons(5)

        presenter.state.test {
            awaitItem() shouldBe SeasonDetailsModel.Empty
            val loadedState = awaitItem()
            loadedState.isSeasonWatched shouldBe false
            loadedState.hasUnwatchedInPreviousSeasons shouldBe true

            presenter.dispatch(ToggleSeasonWatched)

            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem()
            state.dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousSeasonsConfirmation>()
        }
    }

    @Test
    fun `should show the error in place of the episodes given the load fails and the season has an overview`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setFetchError(IllegalStateException("load failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.loadError shouldBe "load failed"
            state.showEpisodesError shouldBe true
            state.showError shouldBe false
            state.message.shouldBeNull()
        }
    }

    @Test
    fun `should show that the season is unaired given it has no episodes and the load succeeds`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(seasonOverview = "", isUnaired = true))
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showUnaired shouldBe true
            state.showError shouldBe false
            state.showEpisodesError shouldBe false
            state.message.shouldBeNull()
        }
    }

    @Test
    fun `should show the load error given the load of an unaired season fails`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(isUnaired = true))
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setFetchError(IllegalStateException("load failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showUnaired shouldBe false
            state.showEpisodesError shouldBe true
        }
    }

    @Test
    fun `should show the full screen error given the load fails and the season has no overview`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(seasonOverview = ""))
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setFetchError(IllegalStateException("load failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showError shouldBe true
            state.showEpisodesError shouldBe false
            state.message.shouldBeNull()
        }
    }

    @Test
    fun `should show the load error in the snackbar given the season has episodes`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = listOf(unwatchedEpisode)))
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setFetchError(IllegalStateException("load failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.message?.message shouldBe "load failed"
            state.showError shouldBe false
            state.showEpisodesError shouldBe false
        }
    }

    @Test
    fun `should show the load error once given two failed loads of a season with episodes`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = listOf(unwatchedEpisode)))
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setFetchError(IllegalStateException("load failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ReloadSeasonDetails)
            testDispatcher.scheduler.advanceUntilIdle()

            val message = expectMostRecentItem().message.shouldNotBeNull()
            presenter.dispatch(SeasonDetailsMessageShown(message.id))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().message.shouldBeNull()
        }
    }

    @Test
    fun `should clear the error and load the episodes given retry after a failed load`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setFetchError(IllegalStateException("load failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().showEpisodesError shouldBe true

            seasonDetailsRepository.setFetchError(null)
            seasonDetailsRepository.setResultAfterFetch(
                buildSeasonDetailsWithEpisodes(episodes = listOf(unwatchedEpisode)),
            )
            presenter.dispatch(ReloadSeasonDetails)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.loadError.shouldBeNull()
            state.showEpisodesError shouldBe false
            state.episodeDetailsList.map { it.id } shouldBe listOf(unwatchedEpisode.id)
            seasonDetailsRepository.isLastFetchForced() shouldBe true
        }
    }

    @Test
    fun `should show the mark watched error in the snackbar given the season has no episodes`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())
        episodeRepository.setMarkSeasonWatchedError(IllegalStateException("upload failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ToggleSeasonWatched)
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ConfirmDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.message?.message shouldBe "upload failed"
            state.showEpisodesError shouldBe false
        }
    }

    @Test
    fun `should show no error given the earlier seasons fail to load`() = runTest {
        presenter = buildSeasonDetailsPresenter(seasonNumber = 2)
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setPreviousSeasonsError(IllegalStateException("earlier seasons failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().message.shouldBeNull()
            logger.recordedErrors.map { it.throwable.message } shouldBe listOf("earlier seasons failed")
        }
    }

    @Test
    fun `should load the season once given a reload while the first load runs`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())

        presenter.state.test {
            presenter.dispatch(ReloadSeasonDetails)
            testDispatcher.scheduler.advanceUntilIdle()

            seasonDetailsRepository.getFetchedSeasons().size shouldBe 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show no error given the episodes arrive after a failed load`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setFetchError(IllegalStateException("load failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().showEpisodesError shouldBe true

            seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = listOf(unwatchedEpisode)))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showEpisodesError shouldBe false
            state.message.shouldBeNull()
        }
    }

    @Test
    fun `should show the mark watched error in the snackbar given the load of the season failed`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes())
        castRepository.setSeasonCast(emptyList())
        seasonDetailsRepository.setFetchError(IllegalStateException("load failed"))
        episodeRepository.setMarkSeasonWatchedError(IllegalStateException("upload failed"))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ToggleSeasonWatched)
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ConfirmDialogAction)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.message?.message shouldBe "upload failed"
            state.loadError shouldBe "load failed"
            state.showEpisodesError shouldBe true

            seasonDetailsRepository.setFetchError(null)
            presenter.dispatch(ReloadSeasonDetails)
            testDispatcher.scheduler.advanceUntilIdle()

            val stateAfterRetry = expectMostRecentItem()
            stateAfterRetry.message shouldBe state.message
            stateAfterRetry.loadError.shouldBeNull()
        }
    }

    @Test
    fun `should show the episode count given a season cast member with episodes`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodeCount = 1))
        castRepository.setSeasonCast(listOf(seasonCastMember(id = 1, episodeCount = 8)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().seasonCast.single().episodeCount shouldBe
                localizer.getPlural(PluralsResourceKey.EpisodeCount, 8)
        }
    }

    @Test
    fun `should show no episode count given a season cast member with no stored count or a count of zero`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodeCount = 1))
        castRepository.setSeasonCast(
            listOf(
                seasonCastMember(id = 1, episodeCount = null),
                seasonCastMember(id = 2, episodeCount = 0),
            ),
        )

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().seasonCast.map { it.episodeCount } shouldBe listOf(null, null)
        }
    }

    @Test
    fun `should keep every season cast member given more than twenty`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodeCount = 1))
        castRepository.setSeasonCast((1L..25L).map { id -> seasonCastMember(id = id, episodeCount = id) })

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().seasonCast.map { it.id } shouldBe (1L..25L).toList()
        }
    }

    @Test
    fun `should keep the stored season cast order given members out of id order`() = runTest {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodeCount = 1))
        castRepository.setSeasonCast(listOf(3L, 1L, 2L).map { id -> seasonCastMember(id = id, episodeCount = id) })

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().seasonCast.map { it.id } shouldBe listOf(3L, 1L, 2L)
        }
    }

    @Test
    fun `should give each row its menu items given a followed show`() = runTest {
        followedShowsRepository.setTrackedShowIds(setOf(1L))
        setEpisodes(listOf(unwatchedEpisode))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().episodeDetailsList.single().menuItems.map { it.item }.shouldContainExactly(
                EpisodeMenuItem.MarkWatched,
                EpisodeMenuItem.MarkUpToHere,
                EpisodeMenuItem.MarkSeason,
                EpisodeMenuItem.OpenShow,
                EpisodeMenuItem.Rate,
                EpisodeMenuItem.StopTracking,
            )
        }
    }

    @Test
    fun `should not offer to stop tracking given the show is not followed`() = runTest {
        setEpisodes(listOf(unwatchedEpisode))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().episodeDetailsList.single().menuItems.map { it.item }.shouldContainExactly(
                EpisodeMenuItem.MarkWatched,
                EpisodeMenuItem.MarkUpToHere,
                EpisodeMenuItem.MarkSeason,
                EpisodeMenuItem.OpenShow,
                EpisodeMenuItem.Rate,
            )
        }
    }

    @Test
    fun `should ask to confirm the episode of the row given mark season watched is chosen`() = runTest {
        setEpisodes(listOf(unwatchedEpisode))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(SeasonDetailsAction.EpisodeMenuItemClicked(episodeId = 12345, item = EpisodeMenuItem.MarkSeason))
            testDispatcher.scheduler.advanceUntilIdle()

            navigator.activatedOverlays.shouldContainExactly(
                MarkConfirmationRoute(
                    MarkConfirmationParam(
                        kind = MarkConfirmationKind.SEASON,
                        showId = 1,
                        episodeId = 12345,
                        seasonNumber = 1,
                        episodeNumber = 1,
                    ),
                ),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should ask about earlier episodes given mark watched is chosen after an unwatched episode`() = runTest {
        setEpisodes(twoUnwatchedEpisodes)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(SeasonDetailsAction.EpisodeMenuItemClicked(episodeId = 12346, item = EpisodeMenuItem.MarkWatched))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().dialogState.shouldBeInstanceOf<SeasonDialogState.MarkPreviousEpisodesConfirmation>()
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        }
    }

    private suspend fun setEpisodes(episodes: List<EpisodeDetails>) {
        seasonDetailsRepository.setSeasonsResult(buildSeasonDetailsWithEpisodes(episodes = episodes))
        castRepository.setSeasonCast(emptyList())
    }

    private fun unwatchedMenu(code: String) = persistentListOf(
        EpisodeMenuItemModel(EpisodeMenuItem.MarkWatched, "Mark $code watched", isDestructive = false, startsGroup = false),
        EpisodeMenuItemModel(EpisodeMenuItem.MarkUpToHere, "Mark up to here", isDestructive = false, startsGroup = false),
        EpisodeMenuItemModel(EpisodeMenuItem.MarkSeason, "Mark season watched", isDestructive = false, startsGroup = false),
        EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = true),
        EpisodeMenuItemModel(EpisodeMenuItem.Rate, "Rate episode", isDestructive = false, startsGroup = true),
    )

    private fun seasonCastMember(id: Long, episodeCount: Long?): SeasonCast =
        SeasonCast(
            cast_id = Id(id),
            trakt_id = null,
            name = "Actor $id",
            profile_path = null,
            character_name = "Character $id",
            episode_count = episodeCount,
        )

    private fun buildSeasonDetailsPresenter(
        seasonNumber: Long = 1,
        errorToStringMapper: ErrorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
    ): SeasonDetailsPresenter {
        return SeasonDetailsPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            param = SeasonDetailsUiParam(
                showId = 1,
                seasonId = 12343,
                seasonNumber = seasonNumber,
            ),
            navigator = navigator,
            observableSeasonDetailsInteractor = ObservableSeasonDetailsInteractor(
                seasonDetailsRepository = seasonDetailsRepository,
                castRepository = castRepository,
            ),
            seasonDetailsInteractor = SeasonDetailsInteractor(
                seasonDetailsRepository = seasonDetailsRepository,
                dispatchers = coroutineDispatcher,
            ),
            markEpisodeWatchedInteractor = MarkEpisodeWatchedInteractor(
                episodeRepository = episodeRepository,
                episodeMarkEvents = DefaultEpisodeMarkEvents(),
            ),
            markEpisodeUnwatchedInteractor = MarkEpisodeUnwatchedInteractor(
                episodeRepository = episodeRepository,
                rewatchRepository = rewatchRepository,
            ),
            markSeasonWatchedInteractor = MarkSeasonWatchedInteractor(
                episodeRepository = episodeRepository,
            ),
            markSeasonUnwatchedInteractor = MarkSeasonUnwatchedInteractor(
                episodeRepository = episodeRepository,
                rewatchRepository = rewatchRepository,
            ),
            fetchPreviousSeasonsInteractor = FetchPreviousSeasonsInteractor(
                seasonDetailsRepository = seasonDetailsRepository,
            ),
            observeSeasonWatchProgressInteractor = ObserveSeasonWatchProgressInteractor(
                episodeRepository = episodeRepository,
            ),
            observeUnwatchedInPreviousSeasonsInteractor = ObserveUnwatchedInPreviousSeasonsInteractor(
                episodeRepository = episodeRepository,
            ),
            observeRatingInteractor = ObserveRatingInteractor(ratingsRepository),
            shouldShowDatePickerInteractor = ShouldShowDatePickerInteractor(datastoreRepository),
            localizer = localizer,
            errorToStringMapper = errorToStringMapper,
            logger = logger,
            followedShowsRepository = followedShowsRepository,
            episodeTrackingFactory = testEpisodeTrackingFactory(
                navigator = navigator,
                episodeRepository = episodeRepository,
                datastoreRepository = datastoreRepository,
                ratingsRepository = ratingsRepository,
                subscriptionManager = FakeSubscriptionManager(),
                followedShowsRepository = followedShowsRepository,
                libraryRepository = FakeLibraryRepository(),
                appScopeLauncher = FakeAppScopeLauncher(scope = CoroutineScope(testDispatcher)),
                localizer = localizer,
                errorToStringMapper = errorToStringMapper,
                logger = logger,
            ),
        )
    }
}
