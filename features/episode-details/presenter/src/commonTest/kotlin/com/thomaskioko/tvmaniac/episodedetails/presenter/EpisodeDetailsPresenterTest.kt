package com.thomaskioko.tvmaniac.episodedetails.presenter

import app.cash.turbine.Event
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.api.EpisodeRating
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.db.EpisodeCreditKind
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.db.ShowSeasons
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeByIdInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeCreditsInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeHistoryInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveEpisodeRatingsInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveRatingInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.WatchAgainInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.ObservableSeasonDetailsInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.SeasonDetailsInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.model.EpisodeWatch
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeUnwatchedCall
import com.thomaskioko.tvmaniac.episodes.testing.MarkEpisodeWatchedCall
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsRepository
import com.thomaskioko.tvmaniac.seasondetails.api.model.EpisodeDetails
import com.thomaskioko.tvmaniac.seasondetails.api.model.SeasonDetailsWithEpisodes
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsRepository
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionIntent
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

internal class EpisodeDetailsPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val appCoroutineScope = CoroutineScope(testDispatcher + SupervisorJob())
    private val episodeRepository = FakeEpisodeRepository()
    private val seasonDetailsRepository = FakeSeasonDetailsRepository()
    private val seasonsRepository = FakeSeasonsRepository()
    private val castRepository = FakeCastRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val localizer = FakeLocalizer()
    private val logger = FakeLogger()
    private val navigator = FakeNavigator()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        lifecycle.resume()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should show the episode of the route given it is saved`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            val state = settled()

            state.isLoading shouldBe false
            state.selectedEpisodeId shouldBe 12L
            state.showName shouldBe "Breaking Bad"
            state.episode.shouldNotBeNull().title shouldBe "Episode 12"
            state.episode?.code shouldBe "S01E02"
        }
    }

    @Test
    fun `should show the new episode given another episode is selected`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            val state = settled()

            state.selectedEpisodeId shouldBe 12L
            state.episode?.title shouldBe "Episode 12"
            state.episode?.code shouldBe "S01E02"
        }
    }

    @Test
    fun `should give every field of the new episode given another episode is selected`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(12L)
        givenWatches(12L, count = 1)
        ratingsRepository.setEpisodeRating(11L, EpisodeRating(userRating = 3, pendingAction = PendingAction.NOTHING))
        ratingsRepository.setEpisodeRating(12L, EpisodeRating(userRating = 9, pendingAction = PendingAction.NOTHING))
        castRepository.setEpisodeCredits(11L, listOf(credit(personId = 1L, role = "Gale", kind = EpisodeCreditKind.GuestStar)))
        castRepository.setEpisodeCredits(
            12L,
            listOf(
                credit(personId = 2L, role = "Gus", kind = EpisodeCreditKind.GuestStar),
                credit(personId = 3L, role = "Writer", kind = EpisodeCreditKind.Crew),
            ),
        )
        dateTimeProvider.setFormatDisplayDateResult("Jan 10, 2008")
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            val first = settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))

            settled() shouldBe EpisodeDetailsState(
                isLoading = false,
                showName = "Breaking Bad",
                selectedEpisodeId = 12L,
                episodes = first.episodes,
                episode = EpisodeInfoModel(
                    code = "S01E02",
                    title = "Episode 12",
                    rating = 8.4,
                    votes = "10 votes",
                    airDate = "Jan 10, 2008",
                    runtime = "45 minutes",
                    overview = "Overview 12",
                    isWatched = true,
                    toggleLabel = "Mark unwatched",
                    userRating = 9,
                    isUpdating = false,
                ),
                watchHistory = persistentListOf(WatchModel(id = "1", label = "First watch", date = "A long time ago", canChangeDate = true)),
                canWatchAgain = true,
                cast = persistentListOf(
                    EpisodeCreditModel(id = 2L, name = "Person 2", role = "Gus", profileUrl = "https://image/person2.jpg"),
                ),
                crew = persistentListOf(
                    EpisodeCreditModel(id = 3L, name = "Person 3", role = "Writer", profileUrl = "https://image/person3.jpg"),
                ),
                seasonLink = "Season 1 episodes",
                labels = first.labels,
            )
        }
    }

    @Test
    fun `should change nothing given the selected episode is selected again`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            settled().episode?.title shouldBe "Episode 11"
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(11L))
            advanceUntilIdle()

            expectNoEvents()
        }
    }

    @Test
    fun `should not show a late value given it belongs to the old episode`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            settled().episode?.title shouldBe "Episode 12"
            episodeRepository.setEpisodeById(11L, episode(season = 1, number = 1).copy(title = "Late title"))
            advanceUntilIdle()

            expectNoEvents()
        }
    }

    @Test
    fun `should never show the old episode under the new id given the new one is still loading`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(99L))
            advanceUntilIdle()
            val states = cancelAndConsumeRemainingEvents().filterIsInstance<Event.Item<EpisodeDetailsState>>().map { it.value }

            states.map { it.selectedEpisodeId to it.episode?.title }.distinct() shouldContainExactly listOf(99L to null)
            states.last().showName shouldBe "Breaking Bad"
            states.last().episodes shouldBe emptyList()
        }
    }

    @Test
    fun `should hold the episodes of the season in order given the selected episode`() = runTest {
        givenSeasons(1L to 2, 2L to 3)
        val presenter = createPresenter(episodeId = 22L)

        presenter.state.test {
            val state = settled()

            state.episodes.map { it.id to it.imageUrl } shouldContainExactly listOf(
                21L to "https://image/21.jpg",
                22L to "https://image/22.jpg",
                23L to "https://image/23.jpg",
            )
            state.adjacentSeason.shouldBeNull()
        }
    }

    @Test
    fun `should hold the texts of the next episode given it is not selected`() = runTest {
        givenSeasons(1L to 2)
        dateTimeProvider.setFormatDisplayDateResult("Jan 10, 2008")
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            settled().episodes.last() shouldBe EpisodePageModel(
                id = 12L,
                imageUrl = "https://image/12.jpg",
                info = EpisodeInfoModel(
                    code = "S01E02",
                    title = "Episode 12",
                    rating = 8.0,
                    votes = "10 votes",
                    airDate = "Jan 10, 2008",
                    runtime = "45 minutes",
                    overview = null,
                    isWatched = false,
                    toggleLabel = "Mark watched",
                    userRating = null,
                    isUpdating = false,
                ),
            )
        }
    }

    @Test
    fun `should hold the votes and the rating of each episode given they differ`() = runTest {
        givenSeasons(1L to 3)
        val saved = season(number = 1, episodeCount = 3)
        seasonDetailsRepository.setSeasonsResult(
            1L,
            saved.copy(episodes = saved.episodes.map { it.copy(voteCount = it.id, isWatched = it.id == 13L) }),
        )
        ratingsRepository.setEpisodeRating(12L, EpisodeRating(userRating = 8, pendingAction = PendingAction.NOTHING))
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            settled().episodes.map { page -> page.info?.let { Triple(it.votes, it.userRating, it.toggleLabel) } } shouldContainExactly listOf(
                Triple("11 votes", null, "Mark watched"),
                Triple("12 votes", 8, "Mark watched"),
                Triple("13 votes", null, "Mark unwatched"),
            )
        }
    }

    @Test
    fun `should hold the texts of three episodes on each side given a long season`() = runTest {
        givenSeasons(1L to 9)
        val presenter = createPresenter(episodeId = 15L)

        presenter.state.test {
            settled().episodes.filter { it.info != null }.map { it.id } shouldContainExactly (12L..18L).toList()

            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(16L))

            settled().episodes.filter { it.info != null }.map { it.id } shouldContainExactly (13L..19L).toList()
        }
    }

    @Test
    fun `should offer the previous season given the first episode`() = runTest {
        givenSeasons(1L to 3, 2L to 3, 3L to 2)
        val presenter = createPresenter(episodeId = 21L)

        presenter.state.test {
            settled().adjacentSeason shouldBe AdjacentSeasonModel(label = "Previous season", episodeId = 13L)
        }
    }

    @Test
    fun `should offer the next season given the last episode`() = runTest {
        givenSeasons(1L to 3, 2L to 3, 3L to 2)
        val presenter = createPresenter(episodeId = 23L)

        presenter.state.test {
            settled().adjacentSeason shouldBe AdjacentSeasonModel(label = "Next season", episodeId = 31L)
        }
    }

    @Test
    fun `should keep showing episodes given the next season cannot be read`() = runTest {
        givenSeasons(1L to 3, 2L to 3)
        val failingRepository = object : SeasonDetailsRepository by seasonDetailsRepository {
            override fun observeSeasonDetails(param: SeasonDetailsParam): Flow<SeasonDetailsWithEpisodes> =
                flow { throw IllegalStateException("Read failed") }
        }
        val presenter = createPresenter(episodeId = 13L, adjacentSeasonRepository = failingRepository)

        presenter.state.test {
            settled().adjacentSeason.shouldBeNull()
            logger.recordedErrors.map { it.throwable.message } shouldContain "Read failed"

            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            settled().episode?.title shouldBe "Episode 12"
        }
    }

    @Test
    fun `should offer no season given there is no other season`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            settled().adjacentSeason.shouldBeNull()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(13L))
            settled().adjacentSeason.shouldBeNull()
        }
    }

    @Test
    fun `should offer the next season given the season has one episode`() = runTest {
        givenSeasons(1L to 2, 2L to 1, 3L to 2)
        val presenter = createPresenter(episodeId = 21L)

        presenter.state.test {
            settled().adjacentSeason shouldBe AdjacentSeasonModel(label = "Next season", episodeId = 31L)
        }
    }

    @Test
    fun `should offer the specials as the previous season given the specials are listed`() = runTest {
        givenSeasons(0L to 2, 1L to 3)
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            val state = settled()

            state.adjacentSeason shouldBe AdjacentSeasonModel(label = "Previous season", episodeId = 2L)
            state.seasonLink shouldBe "Season 1 episodes"
        }
    }

    @Test
    fun `should load the next season given none of its episodes are saved`() = runTest {
        givenSeasons(1L to 3)
        seasonsRepository.setSeasonsResult(listOf(showSeason(1), showSeason(2)))
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled().adjacentSeason.shouldBeNull()
            seasonDetailsRepository.setResultAfterFetch(season(number = 2, episodeCount = 2))
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(13L))

            settled().adjacentSeason shouldBe AdjacentSeasonModel(label = "Next season", episodeId = 21L)
            seasonDetailsRepository.getFetchedSeasons().map { it.seasonNumber } shouldContainExactly listOf(1L, 2L)
        }
    }

    @Test
    fun `should offer no season card given the next season has no episodes`() = runTest {
        givenSeasons(1L to 3)
        seasonsRepository.setSeasonsResult(listOf(showSeason(1), showSeason(2)))
        val presenter = createPresenter(episodeId = 13L)

        presenter.state.test {
            val state = settled()

            state.episode?.title shouldBe "Episode 13"
            state.adjacentSeason.shouldBeNull()
        }
    }

    @Test
    fun `should select the first episode of the next season given its card is clicked`() = runTest {
        givenSeasons(1L to 3, 2L to 3)
        val presenter = createPresenter(episodeId = 13L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.AdjacentSeasonClicked)
            val state = settled()

            state.selectedEpisodeId shouldBe 21L
            state.episode?.title shouldBe "Episode 21"
            state.episodes.map { it.id } shouldContainExactly listOf(21L, 22L, 23L)
        }
    }

    @Test
    fun `should show the facts of the episode given it is saved`() = runTest {
        givenSeasons(1L to 3)
        ratingsRepository.setEpisodeRating(11L, EpisodeRating(userRating = 7, pendingAction = PendingAction.NOTHING))
        dateTimeProvider.setFormatDisplayDateResult("Jan 10, 2008")
        val presenter = createPresenter()

        presenter.state.test {
            settled().episode shouldBe EpisodeInfoModel(
                code = "S01E01",
                title = "Episode 11",
                rating = 8.4,
                votes = "10 votes",
                airDate = "Jan 10, 2008",
                runtime = "45 minutes",
                overview = "Overview 11",
                isWatched = false,
                toggleLabel = "Mark watched",
                userRating = 7,
                isUpdating = false,
            )
        }
    }

    @Test
    fun `should round the score up to one decimal given it is halfway`() = runTest {
        givenSeasons(1L to 3)
        episodeRepository.setEpisodeById(11L, episode(season = 1, number = 1).copy(ratings = 8.05))
        val presenter = createPresenter()

        presenter.state.test {
            settled().episode?.rating shouldBe 8.1
        }
    }

    @Test
    fun `should show the UTC date given the episode aired at midnight UTC`() = runTest {
        givenSeasons(1L to 3)
        givenAiredAt("2008-01-10T00:00:00Z")
        dateTimeProvider.setTimeZone(UtcOffset(hours = -8).asTimeZone())
        val presenter = createPresenter()

        presenter.state.test {
            settled()

            dateTimeProvider.lastFormattedDate shouldBe LocalDate(2008, 1, 10)
        }
    }

    @Test
    fun `should show the date of the device zone given the episode has an exact air time`() = runTest {
        givenSeasons(1L to 3)
        givenAiredAt("2008-01-10T02:00:00Z")
        dateTimeProvider.setTimeZone(UtcOffset(hours = -8).asTimeZone())
        val presenter = createPresenter()

        presenter.state.test {
            settled()

            dateTimeProvider.lastFormattedDate shouldBe LocalDate(2008, 1, 9)
        }
    }

    @Test
    fun `should show no air date and no overview given the episode has none`() = runTest {
        givenSeasons(1L to 3)
        episodeRepository.setEpisodeById(11L, episode(season = 1, number = 1).copy(first_aired = null, runtime = null, overview = ""))
        dateTimeProvider.setFormatDisplayDateResult("Jan 10, 2008")
        val presenter = createPresenter()

        presenter.state.test {
            val info = settled().episode.shouldNotBeNull()

            info.title shouldBe "Episode 11"
            info.airDate.shouldBeNull()
            info.runtime.shouldBeNull()
            info.overview.shouldBeNull()
        }
    }

    @Test
    fun `should show no score and no votes given the score is zero`() = runTest {
        givenSeasons(1L to 3)
        episodeRepository.setEpisodeById(11L, episode(season = 1, number = 1).copy(ratings = 0.0, vote_count = 0L))
        val presenter = createPresenter()

        presenter.state.test {
            val state = settled()

            state.episode.shouldNotBeNull().rating.shouldBeNull()
            state.episode.shouldNotBeNull().votes.shouldBeNull()
        }
    }

    @Test
    fun `should give the texts of the screen given an episode that is not watched`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter()

        presenter.state.test {
            settled().labels shouldBe EpisodeDetailsLabels(
                back = "Back",
                refreshing = "Refreshing",
                rate = "Rate",
                watchHistory = "Watch history",
                watchAgain = "Watch again",
                changeDate = "Change date",
                removeFromHistory = "Remove from history",
                more = "More",
                about = "About this episode",
                cast = "Cast",
                crew = "Crew",
                retry = "Retry",
                previousEpisode = "Previous episode",
                nextEpisode = "Next episode",
                goToEpisode = "Go to episode",
                chooseSeason = "Choose season",
                numbers = "Numbers",
                images = "Images",
                close = "Dismiss",
                seasonUnaired = "This season hasn't aired yet. Episodes will appear here once they're announced.",
                watched = "Watched",
            )
        }
    }

    @Test
    fun `should list every watch with its label and date given the episode was watched twice`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        episodeRepository.setEpisodeWatches(
            11L,
            listOf(
                EpisodeWatch(id = "rewatch", watchedAt = 2_000L, isRewatch = true),
                EpisodeWatch(id = "watch", watchedAt = null, isRewatch = false),
            ),
        )
        dateTimeProvider.setEpochToDisplayDateTimeResult("Jan 1, 2026 at 8:00 PM")
        val presenter = createPresenter()

        presenter.state.test {
            val state = settled()

            state.watchHistory shouldContainExactly listOf(
                WatchModel(id = "rewatch", label = "Watched again", date = "Jan 1, 2026 at 8:00 PM", canChangeDate = false),
                WatchModel(id = "watch", label = "First watch", date = "A long time ago", canChangeDate = false),
            )
            state.episode?.isWatched shouldBe true
            state.episode?.toggleLabel shouldBe "Mark unwatched"
        }
    }

    @Test
    fun `should allow changing the date given the episode has one watch`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        episodeRepository.setEpisodeWatches(11L, listOf(EpisodeWatch(id = "watch", watchedAt = 1_000L, isRewatch = false)))
        dateTimeProvider.setEpochToDisplayDateTimeResult("Jan 1, 2026 at 8:00 PM")
        val presenter = createPresenter()

        presenter.state.test {
            settled().watchHistory shouldContainExactly listOf(
                WatchModel(id = "watch", label = "First watch", date = "Jan 1, 2026 at 8:00 PM", canChangeDate = true),
            )
        }
    }

    @Test
    fun `should offer watching again given the episode is watched and several plays are on`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        val presenter = createPresenter()

        presenter.state.test {
            settled().canWatchAgain shouldBe true
            datastoreRepository.saveMultiplePlaysEnabled(false)
            settled().canWatchAgain shouldBe false
        }
    }

    @Test
    fun `should not offer watching again given the episode is not watched`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter()

        presenter.state.test {
            val state = settled()

            state.episode?.title shouldBe "Episode 11"
            state.canWatchAgain shouldBe false
            datastoreRepository.saveMultiplePlaysEnabled(false)
            advanceUntilIdle()
            expectNoEvents()
        }
    }

    @Test
    fun `should list the guest stars before the season cast and each person once`() = runTest {
        givenSeasons(1L to 3)
        castRepository.setSeasonCast(listOf(seasonCast(id = 2L), seasonCast(id = 4L)))
        castRepository.setEpisodeCredits(
            episodeId = 11L,
            credits = listOf(
                credit(personId = 1L, role = "Gale", kind = EpisodeCreditKind.GuestStar),
                credit(personId = 2L, role = "Gus", kind = EpisodeCreditKind.GuestStar),
                credit(personId = 3L, role = "Director", kind = EpisodeCreditKind.Crew),
                credit(personId = 3L, role = "Writer", kind = EpisodeCreditKind.Crew),
            ),
        )
        val presenter = createPresenter()

        presenter.state.test {
            val state = settled()

            state.cast shouldContainExactly listOf(
                EpisodeCreditModel(id = 1L, name = "Person 1", role = "Gale", profileUrl = "https://image/person1.jpg"),
                EpisodeCreditModel(id = 2L, name = "Person 2", role = "Gus", profileUrl = "https://image/person2.jpg"),
                EpisodeCreditModel(id = 4L, name = "Person 4", role = "Role 4", profileUrl = "https://image/person4.jpg"),
            )
            state.crew shouldContainExactly listOf(
                EpisodeCreditModel(id = 3L, name = "Person 3", role = "Director", profileUrl = "https://image/person3.jpg"),
                EpisodeCreditModel(id = 3L, name = "Person 3", role = "Writer", profileUrl = "https://image/person3.jpg"),
            )
        }
    }

    @Test
    fun `should show the season cast alone given the episode has no credits`() = runTest {
        givenSeasons(1L to 3)
        castRepository.setSeasonCast(listOf(seasonCast(id = 4L)))
        val presenter = createPresenter()

        presenter.state.test {
            val state = settled()

            state.cast.map { it.id } shouldContainExactly listOf(4L)
            state.crew shouldBe emptyList()
        }
    }

    @Test
    fun `should show loading until the season is loaded given no season is saved`() = runTest {
        givenNoSavedSeason()
        seasonDetailsRepository.setResultAfterFetch(season(number = 1, episodeCount = 3))
        val loadDispatcher = StandardTestDispatcher(TestCoroutineScheduler())
        val presenter = createPresenter(loadDispatcher = loadDispatcher)

        presenter.state.test {
            testScheduler.runCurrent()
            val loading = expectMostRecentItem()
            loading.isLoading shouldBe true
            loading.isRefreshing shouldBe false
            loadDispatcher.scheduler.advanceUntilIdle()
            val state = settled()

            state.isLoading shouldBe false
            state.episodes.map { it.id } shouldContainExactly listOf(11L, 12L, 13L)
        }
    }

    @Test
    fun `should show refreshing until the load ends given the season is saved`() = runTest {
        givenSeasons(1L to 3)
        val fetch = CompletableDeferred<Unit>()
        val presenter = createPresenter(seasonFetchRepository = seasonFetching(number = 1L) { fetch.await() })

        presenter.state.test {
            val refreshing = running()
            refreshing.isRefreshing shouldBe true
            refreshing.isLoading shouldBe false
            refreshing.episodes.map { it.id } shouldContainExactly listOf(11L, 12L, 13L)

            fetch.complete(Unit)

            settled().isRefreshing shouldBe false
        }
    }

    @Test
    fun `should stop refreshing given the load of a saved season fails`() = runTest {
        givenSeasons(1L to 3)
        val fetch = CompletableDeferred<Unit>()
        val presenter = createPresenter(seasonFetchRepository = seasonFetching(number = 1L) { fetch.await() })

        presenter.state.test {
            running().isRefreshing shouldBe true

            fetch.completeExceptionally(IllegalStateException("No connection"))
            val failed = settled()

            failed.isRefreshing shouldBe false
            failed.message?.message shouldBe "No connection"
        }
    }

    @Test
    fun `should not show refreshing given a watch is being removed`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 1)
        val removal = CompletableDeferred<Unit>()
        var isRemoving = false
        val presenter = createPresenter(
            removalRepository = object : EpisodeRepository by episodeRepository {
                override suspend fun markEpisodeAsUnwatched(showId: Long, episodeId: Long) {
                    isRemoving = true
                    removal.await()
                }
            },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchClicked)
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchConfirmed)
            val removing = running()

            isRemoving shouldBe true
            removing.isRefreshing shouldBe false
            removal.complete(Unit)
            testDispatcher.scheduler.advanceUntilIdle()
        }
    }

    @Test
    fun `should load the season again given retry is clicked after a failed load`() = runTest {
        givenNoSavedSeason()
        seasonDetailsRepository.setFetchError(IllegalStateException("No connection"))
        val presenter = createPresenter()

        presenter.state.test {
            val failed = settled()

            failed.loadError shouldBe "No connection"
            failed.isLoading shouldBe false
            failed.message.shouldBeNull()

            seasonDetailsRepository.setFetchError(null)
            seasonDetailsRepository.setResultAfterFetch(season(number = 1, episodeCount = 3))
            presenter.dispatch(EpisodeDetailsAction.RetryClicked)
            val loaded = settled()

            loaded.loadError.shouldBeNull()
            loaded.episodes.map { it.id } shouldContainExactly listOf(11L, 12L, 13L)
        }
    }

    @Test
    fun `should keep the saved season and show a message given the load fails`() = runTest {
        givenSeasons(1L to 3)
        seasonDetailsRepository.setFetchError(IllegalStateException("No connection"))
        val presenter = createPresenter()

        presenter.state.test {
            val state = settled()

            state.loadError.shouldBeNull()
            state.episode?.title shouldBe "Episode 11"
            state.episodes.map { it.id } shouldContainExactly listOf(11L, 12L, 13L)
            val message = state.message.shouldNotBeNull()
            message.message shouldBe "No connection"

            presenter.dispatch(EpisodeDetailsAction.MessageShown(message.id))
            settled().message.shouldBeNull()
        }
    }

    @Test
    fun `should show a message given the other season cannot be loaded`() = runTest {
        givenSeasons(1L to 3)
        seasonsRepository.setSeasonsResult(listOf(showSeason(1), showSeason(2)))
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled().message.shouldBeNull()
            seasonDetailsRepository.setFetchError(IllegalStateException("No connection"))
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(13L))
            val state = settled()

            state.message?.message shouldBe "No connection"
            state.loadError.shouldBeNull()
            state.adjacentSeason.shouldBeNull()
            state.episode?.title shouldBe "Episode 13"
        }
    }

    @Test
    fun `should show the selected episode again given the screen is restored`() = runTest {
        givenSeasons(1L to 3)
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(episodeId = 11L, stateKeeper = stateKeeper)
        presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(13L))

        val restored = createPresenter(episodeId = 11L, stateKeeper = StateKeeperDispatcher(stateKeeper.save()))

        restored.state.test {
            val state = settled()

            state.selectedEpisodeId shouldBe 13L
            state.episode?.title shouldBe "Episode 13"
        }
    }

    @Test
    fun `should mark the episode and show the save given the check button is tapped`() = runTest {
        givenSeasons(1L to 3)
        val mark = CompletableDeferred<Unit>()
        episodeRepository.setMarkEpisodeWatchedBehavior { mark.await() }
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            settled()
            presenter.dispatch(EpisodeDetailsAction.CheckClicked)
            testScheduler.runCurrent()
            expectMostRecentItem().episode?.isUpdating shouldBe true
            mark.complete(Unit)

            settled().episode?.isUpdating shouldBe false
            episodeRepository.lastMarkEpisodeWatchedCall shouldBe MarkEpisodeWatchedCall(
                showId = 100L,
                episodeId = 12L,
                seasonNumber = 1L,
                episodeNumber = 2L,
            )
        }
    }

    @Test
    fun `should show the message once given the mark fails`() = runTest {
        givenSeasons(1L to 3)
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("No connection") }
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.CheckClicked)
            val message = settled().message.shouldNotBeNull()

            message.message shouldBe "No connection"
            presenter.dispatch(EpisodeDetailsAction.MessageShown(message.id))
            settled().message.shouldBeNull()
        }
    }

    @Test
    fun `should ask before removing the watch given the check button is tapped on a watched episode`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.CheckClicked)
            advanceUntilIdle()

            navigator.lastActivatedOverlay shouldBe MarkConfirmationRoute(
                MarkConfirmationParam(
                    kind = MarkConfirmationKind.UNWATCH,
                    showId = 100L,
                    episodeId = 11L,
                    seasonNumber = 1L,
                    episodeNumber = 1L,
                ),
            )
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        }
    }

    @Test
    fun `should open the date sheet for a new watch given the check button is held`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.CheckHeld)
            advanceUntilIdle()

            navigator.lastActivatedOverlay shouldBe dateSheet(WatchDateSelectionIntent.MARK)
        }
    }

    @Test
    fun `should open the date sheet for editing given the check button of a watched episode is held`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.CheckHeld)
            advanceUntilIdle()

            navigator.lastActivatedOverlay shouldBe dateSheet(WatchDateSelectionIntent.EDIT)
        }
    }

    @Test
    fun `should open the rating sheet given rate is clicked`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RatingClicked)

            navigator.lastActivatedOverlay shouldBe RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = 11L))
        }
    }

    @Test
    fun `should change the date of the only watch given change date is clicked`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 1)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.ChangeDateClicked)

            navigator.lastActivatedOverlay shouldBe dateSheet(WatchDateSelectionIntent.EDIT)
        }
    }

    @Test
    fun `should not change the date given the episode has two watches`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 2)
        val presenter = createPresenter()

        presenter.state.test {
            settled().watchHistory.size shouldBe 2
            presenter.dispatch(EpisodeDetailsAction.ChangeDateClicked)

            navigator.activatedOverlays.shouldBeEmpty()
        }
    }

    @Test
    fun `should remove the watch after confirmation given remove from history is clicked`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 1)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchClicked)

            settled().removeWatchConfirmation shouldBe RemoveWatchConfirmation(
                title = "Remove from watched?",
                message = "\"Episode 11\" will no longer count as watched.",
                confirmLabel = "Yes",
                dismissLabel = "No",
            )
            episodeRepository.lastMarkEpisodeUnwatchedCall.shouldBeNull()

            presenter.dispatch(EpisodeDetailsAction.RemoveWatchConfirmed)

            settled().removeWatchConfirmation.shouldBeNull()
            episodeRepository.lastMarkEpisodeUnwatchedCall shouldBe MarkEpisodeUnwatchedCall(showId = 100L, episodeId = 11L)
        }
    }

    @Test
    fun `should name every watch in the confirmation given the episode has two watches`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 2)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchClicked)

            settled().removeWatchConfirmation?.message shouldBe "This removes every watch of \"Episode 11\" from your history."
        }
    }

    @Test
    fun `should keep the watch given the confirmation is dismissed`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 1)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchClicked)
            settled().removeWatchConfirmation.shouldNotBeNull()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchDismissed)

            settled().removeWatchConfirmation.shouldBeNull()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchConfirmed)
            advanceUntilIdle()
            episodeRepository.lastMarkEpisodeUnwatchedCall.shouldBeNull()
        }
    }

    @Test
    fun `should drop the confirmation given another episode is selected`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatched(12L)
        givenWatches(11L, count = 1)
        givenWatches(12L, count = 1)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchClicked)
            settled().removeWatchConfirmation.shouldNotBeNull()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            val state = settled()

            state.episode?.title shouldBe "Episode 12"
            state.removeWatchConfirmation.shouldBeNull()
        }
    }

    @Test
    fun `should remove the watch once given the removal is confirmed twice and the screen is closed`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 1)
        val appScopeLauncher = FakeAppScopeLauncher(appCoroutineScope)
        val presenter = createPresenter(appScopeLauncher = appScopeLauncher)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchClicked)
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchConfirmed)
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchConfirmed)
            lifecycle.destroy()
            advanceUntilIdle()

            appScopeLauncher.launches.size shouldBe 1
            episodeRepository.lastMarkEpisodeUnwatchedCall shouldBe MarkEpisodeUnwatchedCall(showId = 100L, episodeId = 11L)
        }
    }

    @Test
    fun `should open the date sheet for a new watch given watch again is clicked and custom watch date is on`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val appScopeLauncher = FakeAppScopeLauncher(appCoroutineScope)
        val presenter = createPresenter(appScopeLauncher = appScopeLauncher)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()

            navigator.lastActivatedOverlay shouldBe dateSheet(WatchDateSelectionIntent.WATCH_AGAIN)
            appScopeLauncher.launches.size shouldBe 1
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
            rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        }
    }

    @Test
    fun `should add one play given watch again is tapped twice quickly`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        dateTimeProvider.setCurrentTimeMillis(5_000L)
        val upload = CompletableDeferred<Unit>()
        var plays = 0
        rewatchRepository.setAddEpisodeToSessionBehavior {
            plays++
            upload.await()
        }
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            testScheduler.runCurrent()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            testScheduler.runCurrent()
            upload.complete(Unit)
            advanceUntilIdle()

            plays shouldBe 1
            rewatchRepository.lastAddEpisodeWatchedAt shouldBe 5_000L
            navigator.activatedOverlays.shouldBeEmpty()
        }
    }

    @Test
    fun `should open the show and the season given their links are clicked`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.ShowClicked)
            presenter.dispatch(EpisodeDetailsAction.SeasonClicked)

            navigator.navigatedRoutes shouldContainExactly listOf(
                ShowDetailsRoute(ShowDetailsParam(showId = 100L)),
                SeasonDetailsRoute(SeasonDetailsUiParam(showId = 100L, seasonId = 101L, seasonNumber = 1L)),
            )
        }
    }

    @Test
    fun `should open the person sheet and go back given they are clicked`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PersonClicked(4L))
            presenter.dispatch(EpisodeDetailsAction.BackClicked)

            navigator.lastActivatedOverlay shouldBe PersonSheetRoute(personId = 4L, showId = 100L)
            navigator.navigateBackCount shouldBe 1
        }
    }

    @Test
    fun `should drop the load error given the season is saved later`() = runTest {
        givenNoSavedSeason()
        seasonDetailsRepository.setFetchError(IllegalStateException("No connection"))
        val presenter = createPresenter()

        presenter.state.test {
            settled().loadError shouldBe "No connection"
            seasonDetailsRepository.setSeasonsResult(season(number = 1, episodeCount = 3))
            val state = settled()

            state.episodes.size shouldBe 3
            state.loadError.shouldBeNull()
        }
    }

    @Test
    fun `should mark no episode given the check button is tapped while the new episode loads`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(99L))
            presenter.dispatch(EpisodeDetailsAction.CheckClicked)
            advanceUntilIdle()

            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
            expectMostRecentItem().episode.shouldBeNull()
        }
    }

    @Test
    fun `should add no play given several plays are turned off`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        datastoreRepository.saveMultiplePlaysEnabled(false)
        val appScopeLauncher = FakeAppScopeLauncher(appCoroutineScope)
        val presenter = createPresenter(appScopeLauncher = appScopeLauncher)

        presenter.state.test {
            settled().episode?.isWatched shouldBe true
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()

            appScopeLauncher.launches.shouldBeEmpty()
            navigator.activatedOverlays.shouldBeEmpty()
        }
    }

    @Test
    fun `should stop loading given the season changes while it loads`() = runTest {
        givenNoSavedSeason()
        episodeRepository.setEpisodeById(21L, episode(season = 2, number = 1))
        val loadDispatcher = StandardTestDispatcher(TestCoroutineScheduler())
        val presenter = createPresenter(loadDispatcher = loadDispatcher)

        presenter.state.test {
            testScheduler.runCurrent()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(21L))
            testScheduler.runCurrent()
            loadDispatcher.scheduler.advanceUntilIdle()
            val state = settled()

            state.episode?.title shouldBe "Episode 21"
            state.isLoading shouldBe false
        }
    }

    @Test
    fun `should stop loading given the episode changes while the next season loads`() = runTest {
        givenSeasons(1L to 3)
        seasonsRepository.setSeasonsResult(listOf(showSeason(1), showSeason(2), showSeason(3)))
        episodeRepository.setEpisodeById(31L, episode(season = 3, number = 1))
        val loadDispatcher = StandardTestDispatcher(TestCoroutineScheduler())
        val presenter = createPresenter(episodeId = 12L, loadDispatcher = loadDispatcher)

        presenter.state.test {
            testScheduler.runCurrent()
            loadDispatcher.scheduler.advanceUntilIdle()
            testScheduler.runCurrent()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(13L))
            testScheduler.runCurrent()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(31L))
            testScheduler.runCurrent()
            loadDispatcher.scheduler.advanceUntilIdle()
            val state = settled()

            state.episode?.title shouldBe "Episode 31"
            state.isLoading shouldBe false
        }
    }

    @Test
    fun `should add a play to a second episode given the first one is still saving`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatched(12L)
        val upload = CompletableDeferred<Unit>()
        var plays = 0
        rewatchRepository.setAddEpisodeToSessionBehavior {
            plays++
            upload.await()
        }
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            testScheduler.runCurrent()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            running().episode?.title shouldBe "Episode 12"
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            testScheduler.runCurrent()

            plays shouldBe 2
            upload.complete(Unit)
            testScheduler.runCurrent()
        }
    }

    @Test
    fun `should show a message and accept the next tap given the date setting cannot be read`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        var reads = 0
        var plays = 0
        rewatchRepository.setAddEpisodeToSessionBehavior { plays++ }
        val presenter = createPresenter(
            dateSettingRepository = dateSettingReading(
                flow {
                    check(reads++ > 0) { "Read failed" }
                    emit(false)
                },
            ),
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            val message = settled().message.shouldNotBeNull()
            message.message shouldBe "Read failed"

            presenter.dispatch(EpisodeDetailsAction.MessageShown(message.id))
            settled().message.shouldBeNull()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()

            plays shouldBe 1
        }
    }

    @Test
    fun `should show no message and accept the next tap given the read of the date setting is cancelled`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        var reads = 0
        var plays = 0
        rewatchRepository.setAddEpisodeToSessionBehavior { plays++ }
        val presenter = createPresenter(
            dateSettingRepository = dateSettingReading(
                flow {
                    if (reads++ == 0) throw CancellationException("Cancelled")
                    emit(false)
                },
            ),
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()
            expectNoEvents()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()

            plays shouldBe 1
        }
    }

    @Test
    fun `should store one play given the screen is closed while the date setting is read`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        val read = CompletableDeferred<Unit>()
        var plays = 0
        rewatchRepository.setAddEpisodeToSessionBehavior { plays++ }
        val presenter = createPresenter(
            dateSettingRepository = dateSettingReading(
                flow {
                    read.await()
                    emit(false)
                },
            ),
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            testScheduler.runCurrent()
            lifecycle.destroy()
            read.complete(Unit)
            advanceUntilIdle()

            plays shouldBe 1
        }
    }

    @Test
    fun `should open no date sheet given the screen is closed while the date setting is read`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        val read = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            dateSettingRepository = dateSettingReading(
                flow {
                    read.await()
                    emit(true)
                },
            ),
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            testScheduler.runCurrent()
            lifecycle.destroy()
            read.complete(Unit)
            advanceUntilIdle()

            navigator.activatedOverlays.shouldBeEmpty()
        }
    }

    @Test
    fun `should show an error given the episode of the route is not saved`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 99L)

        presenter.state.test {
            val state = settled()

            state.loadError shouldBe "Something went wrong. Try again."
            state.isLoading shouldBe false
            state.episode.shouldBeNull()
        }
    }

    @Test
    fun `should show the episode given retry is clicked and it is saved by then`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 99L)

        presenter.state.test {
            settled()
            episodeRepository.setEpisodeById(99L, episode(season = 1, number = 1).copy(episode_id = Id(99), title = "Late episode"))
            presenter.dispatch(EpisodeDetailsAction.RetryClicked)
            val state = settled()

            state.loadError.shouldBeNull()
            state.episode?.title shouldBe "Late episode"
        }
    }

    @Test
    fun `should not load the season of the last episode given retry is clicked on an episode that is not saved`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(99L))
            val state = settled()
            state.loadError shouldBe "Something went wrong. Try again."
            state.isLoading shouldBe false

            seasonDetailsRepository.clearFetchedSeasons()
            presenter.dispatch(EpisodeDetailsAction.RetryClicked)
            advanceUntilIdle()

            seasonDetailsRepository.getFetchedSeasons().shouldBeEmpty()
        }
    }

    @Test
    fun `should show an error and load another episode given the history cannot be read`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(historyRepository = historyFailingForFirstEpisode { true })

        presenter.state.test {
            val failed = settled()
            failed.loadError shouldBe "Something went wrong. Try again."
            failed.isLoading shouldBe false
            failed.episode.shouldBeNull()
            logger.recordedErrors.map { it.throwable.message } shouldContain "Read failed"

            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            val state = settled()

            state.episode?.title shouldBe "Episode 12"
            state.loadError.shouldBeNull()
        }
    }

    @Test
    fun `should read the history again given retry is clicked after it failed`() = runTest {
        givenSeasons(1L to 3)
        var isFailing = true
        val presenter = createPresenter(episodeId = 12L, historyRepository = historyFailingForFirstEpisode { isFailing })

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(11L))
            val failed = settled()
            failed.loadError shouldBe "Something went wrong. Try again."
            failed.episode.shouldBeNull()

            isFailing = false
            presenter.dispatch(EpisodeDetailsAction.RetryClicked)
            val state = settled()

            state.loadError.shouldBeNull()
            state.episode?.title shouldBe "Episode 11"
        }
    }

    @Test
    fun `should show the message given the season refresh fails while another episode of the season loads`() = runTest {
        givenSeasons(1L to 3)
        val fetch = CompletableDeferred<Unit>()
        val history = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            seasonFetchRepository = seasonFetching(number = 1L) { fetch.await() },
            historyRepository = object : EpisodeRepository by episodeRepository {
                override fun observeEpisodeWatches(episodeId: Long): Flow<List<EpisodeWatch>> = flow {
                    if (episodeId == 12L) history.await()
                    emitAll(episodeRepository.observeEpisodeWatches(episodeId))
                }
            },
        )

        presenter.state.test {
            running().episode?.title shouldBe "Episode 11"
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            running().episode.shouldBeNull()
            fetch.completeExceptionally(IllegalStateException("No connection"))
            testScheduler.runCurrent()
            history.complete(Unit)

            val state = running()
            state.episode?.title shouldBe "Episode 12"
            state.message?.message shouldBe "No connection"
        }
    }

    @Test
    fun `should clear the error given retry is clicked after the history of a shown episode fails`() = runTest {
        givenSeasons(1L to 3)
        val failure = CompletableDeferred<Unit>()
        var reads = 0
        val presenter = createPresenter(
            historyRepository = object : EpisodeRepository by episodeRepository {
                override fun observeEpisodeWatches(episodeId: Long): Flow<List<EpisodeWatch>> = flow {
                    reads++
                    if (reads > 1) emitAll(episodeRepository.observeEpisodeWatches(episodeId))
                    emit(emptyList())
                    failure.await()
                    error("Read failed")
                }
            },
        )

        presenter.state.test {
            settled().episode?.title shouldBe "Episode 11"
            failure.complete(Unit)
            settled().loadError shouldBe "Something went wrong. Try again."

            presenter.dispatch(EpisodeDetailsAction.RetryClicked)

            val state = settled()
            state.loadError.shouldBeNull()
            state.episode?.title shouldBe "Episode 11"
            reads shouldBe 2
        }
    }

    @Test
    fun `should show no message given the season refresh fails after the next season card is clicked`() = runTest {
        givenSeasons(1L to 3, 2L to 3)
        val fetch = CompletableDeferred<Unit>()
        val presenter = createPresenter(episodeId = 13L, seasonFetchRepository = seasonFetching(number = 1L) { fetch.await() })

        presenter.state.test {
            running().adjacentSeason?.episodeId shouldBe 21L
            presenter.dispatch(EpisodeDetailsAction.AdjacentSeasonClicked)
            running().episode?.title shouldBe "Episode 21"
            fetch.completeExceptionally(IllegalStateException("No connection"))
            val state = running()

            state.message.shouldBeNull()
            state.loadError.shouldBeNull()
            state.isRefreshing shouldBe false
        }
    }

    @Test
    fun `should show no message given the next season fails to load after a swipe back`() = runTest {
        givenSeasons(1L to 3)
        seasonsRepository.setSeasonsResult(listOf(showSeason(1), showSeason(2)))
        val fetch = CompletableDeferred<Unit>()
        val presenter = createPresenter(episodeId = 13L, seasonFetchRepository = seasonFetching(number = 2L) { fetch.await() })

        presenter.state.test {
            running().episode?.title shouldBe "Episode 13"
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            running().episode?.title shouldBe "Episode 12"
            fetch.completeExceptionally(IllegalStateException("No connection"))
            val state = running()

            state.message.shouldBeNull()
            state.loadError.shouldBeNull()
            state.isRefreshing shouldBe false
        }
    }

    @Test
    fun `should not show the error of one season under an episode of another`() = runTest {
        givenNoSavedSeason()
        episodeRepository.setEpisodeById(21L, episode(season = 2, number = 1))
        val fetch = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            seasonFetchRepository = object : SeasonDetailsRepository by seasonDetailsRepository {
                override suspend fun fetchSeasonDetails(param: SeasonDetailsParam, forceRefresh: Boolean) {
                    if (param.seasonNumber == 1L) throw IllegalStateException("No connection")
                    fetch.await()
                }
            },
        )

        presenter.state.test {
            running().loadError shouldBe "No connection"
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(21L))
            testScheduler.runCurrent()
            val states = cancelAndConsumeRemainingEvents().filterIsInstance<Event.Item<EpisodeDetailsState>>().map { it.value }

            states.filter { it.selectedEpisodeId == 21L }.mapNotNull { it.loadError }.shouldBeEmpty()
            states.last().isLoading shouldBe true
        }
    }

    @Test
    fun `should show the message once given the next season fails to load twice`() = runTest {
        givenSeasons(1L to 3)
        seasonsRepository.setSeasonsResult(listOf(showSeason(1), showSeason(2)))
        var attempts = 0
        val presenter = createPresenter(
            episodeId = 13L,
            seasonFetchRepository = seasonFetching(number = 2L) {
                attempts++
                throw IllegalStateException("No connection")
            },
        )

        presenter.state.test {
            val message = settled().message.shouldNotBeNull()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            advanceUntilIdle()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(13L))
            advanceUntilIdle()
            attempts shouldBe 2
            presenter.dispatch(EpisodeDetailsAction.MessageShown(message.id))

            settled().message.shouldBeNull()
        }
    }

    @Test
    fun `should name all episodes in the season link given the episode is a special`() = runTest {
        givenSeasons(0L to 2, 1L to 3)
        val presenter = createPresenter(episodeId = 1L)

        presenter.state.test {
            settled().seasonLink shouldBe "All Episodes"
        }
    }

    @Test
    fun `should show a message given the watch cannot be removed`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 1)
        val presenter = createPresenter(
            removalRepository = object : EpisodeRepository by episodeRepository {
                override suspend fun markEpisodeAsUnwatched(showId: Long, episodeId: Long): Unit =
                    throw IllegalStateException("No connection")
            },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchClicked)
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchConfirmed)

            settled().message?.message shouldBe "No connection"
        }
    }

    @Test
    fun `should show a message and accept the next tap given the play cannot be saved`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        var attempts = 0
        rewatchRepository.setAddEpisodeToSessionBehavior { check(attempts++ > 0) { "No connection" } }
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            val message = settled().message.shouldNotBeNull()
            message.message shouldBe "No connection"

            presenter.dispatch(EpisodeDetailsAction.MessageShown(message.id))
            settled().message.shouldBeNull()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()

            attempts shouldBe 2
            expectNoEvents()
        }
    }

    @Test
    fun `should add another play given watch again is tapped after the first play is saved`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        var plays = 0
        rewatchRepository.setAddEpisodeToSessionBehavior { plays++ }
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()

            plays shouldBe 2
        }
    }

    @Test
    fun `should open the date sheet again given watch again is tapped after the sheet was opened`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()
            presenter.dispatch(EpisodeDetailsAction.WatchAgainClicked)
            advanceUntilIdle()

            navigator.activatedOverlays shouldContainExactly listOf(
                dateSheet(WatchDateSelectionIntent.WATCH_AGAIN),
                dateSheet(WatchDateSelectionIntent.WATCH_AGAIN),
            )
        }
    }

    @Test
    fun `should keep the confirmation given the shown episode is selected again`() = runTest {
        givenSeasons(1L to 3)
        givenWatched(11L)
        givenWatches(11L, count = 1)
        val presenter = createPresenter()

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.RemoveWatchClicked)
            settled().removeWatchConfirmation.shouldNotBeNull()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(11L))
            advanceUntilIdle()

            expectNoEvents()
        }
    }

    @Test
    fun `should give only the facts of the selected episode given the viewer moves over three episodes`() = runTest {
        givenSeasons(1L to 3, 2L to 3)
        listOf(11L, 12L, 13L).forEach { id ->
            episodeRepository.setEpisodeById(
                id,
                episode(season = 1, number = id % 10).copy(ratings = id - 5.0, vote_count = id, is_watched = 1L),
            )
            episodeRepository.setEpisodeWatches(id, listOf(EpisodeWatch(id = "watch-$id", watchedAt = null, isRewatch = false)))
            castRepository.setEpisodeCredits(
                id,
                listOf(
                    credit(personId = id, role = "Guest $id", kind = EpisodeCreditKind.GuestStar),
                    credit(personId = id + 100, role = "Writer $id", kind = EpisodeCreditKind.Crew),
                ),
            )
            ratingsRepository.setEpisodeRating(id, EpisodeRating(userRating = (id - 10).toInt(), pendingAction = PendingAction.NOTHING))
        }
        val presenter = createPresenter()

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            testScheduler.runCurrent()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(13L))
            advanceUntilIdle()
            val states = cancelAndConsumeRemainingEvents().filterIsInstance<Event.Item<EpisodeDetailsState>>().map { it.value }

            states.forEach { state ->
                val id = state.selectedEpisodeId
                state.episode?.let {
                    listOf(it.title, it.rating, it.votes, it.userRating) shouldBe listOf("Episode $id", id - 5.0, "$id votes", (id - 10).toInt())
                }
                state.watchHistory.forEach { it.id shouldBe "watch-$id" }
                state.cast.forEach { it.role shouldBe "Guest $id" }
                state.crew.forEach { it.role shouldBe "Writer $id" }
                if (state.episodes.isNotEmpty()) state.episodes.map { it.id } shouldContain id
                state.episodes.forEach { it.imageUrl shouldBe "https://image/${it.id}.jpg" }
                state.adjacentSeason?.let { (id to it.episodeId) shouldBe (13L to 21L) }
            }
            states.mapNotNull { it.episode?.title }.distinct() shouldContainExactly listOf("Episode 11", "Episode 12", "Episode 13")
            states.last().adjacentSeason?.episodeId shouldBe 21L
        }
    }

    @Test
    fun `should open the picker on the season of the selected episode given the pill is tapped`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled().picker.shouldBeNull()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)

            settled().picker shouldBe EpisodePickerState(
                seasons = persistentListOf(
                    PickerSeasonModel(seasonNumber = 1L, title = "Season 1", episodeCount = "3 Episodes", isSelected = true),
                    PickerSeasonModel(seasonNumber = 2L, title = "Season 2", episodeCount = "2 Episodes", isSelected = false),
                ),
                isChoosingSeason = false,
                style = EpisodePickerStyle.NUMBERS,
                episodes = persistentListOf(
                    pickerEpisode(11L, isCurrent = false),
                    pickerEpisode(12L, isCurrent = true),
                    pickerEpisode(13L, isCurrent = false),
                ),
                isLoading = false,
                error = null,
            )
        }
    }

    @Test
    fun `should open the picker on the new episode given the viewer swiped before`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        val presenter = createPresenter(episodeId = 13L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(21L))
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            val picker = settled().picker.shouldNotBeNull()

            picker.seasons.single { it.isSelected }.seasonNumber shouldBe 2L
            picker.episodes.map { it.id to it.isCurrent } shouldContainExactly listOf(21L to true, 22L to false)
        }
    }

    @Test
    fun `should open no picker given the episode is not read`() = runTest {
        val presenter = createPresenter(episodeId = 11L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            testScheduler.advanceUntilIdle()
            expectNoEvents()

            givenSeasons(1L to 3)
            episodeRepository.setEpisodeById(episode(season = 1, number = 1))

            settled().picker.shouldBeNull()
        }
    }

    @Test
    fun `should change neither the episodes nor the selected episode given only a season is picked`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            val state = settled()

            state.selectedEpisodeId shouldBe 12L
            state.episodes.map { it.id } shouldContainExactly listOf(11L, 12L, 13L)
            state.episode?.title shouldBe "Episode 12"
            val picker = state.picker.shouldNotBeNull()
            picker.seasons.single { it.isSelected }.seasonNumber shouldBe 2L
            picker.episodes.map { it.id to it.isCurrent } shouldContainExactly listOf(21L to false, 22L to false)
            picker.isLoading shouldBe false
        }
    }

    @Test
    fun `should show the chosen episode and close the picker given an episode of a saved season is chosen`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(22L))
            val state = settled()

            state.picker.shouldBeNull()
            state.selectedEpisodeId shouldBe 22L
            state.episode?.title shouldBe "Episode 22"
            state.episodes.map { it.id } shouldContainExactly listOf(21L, 22L)
        }
    }

    @Test
    fun `should show the chosen episode given its season was loaded by the picker`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        val presenter = createPresenter(
            episodeId = 12L,
            seasonFetchRepository = seasonFetching(2L) { givenSavedEpisodes(season = 2L, episodeCount = 2) },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            settled().picker?.episodes?.map { it.id } shouldBe listOf(21L, 22L)
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(22L))
            val state = settled()

            state.picker.shouldBeNull()
            state.selectedEpisodeId shouldBe 22L
            state.episode?.title shouldBe "Episode 22"
            state.episodes.map { it.id } shouldContainExactly listOf(21L, 22L)
        }
    }

    @Test
    fun `should close the picker given the selected episode is chosen again`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.EpisodeSelected(12L))
            val state = settled()

            state.picker.shouldBeNull()
            state.selectedEpisodeId shouldBe 12L
        }
    }

    @Test
    fun `should show loading and then the episodes given the picked season is not saved`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        val loadDispatcher = StandardTestDispatcher(TestCoroutineScheduler())
        val presenter = createPresenter(
            episodeId = 12L,
            loadDispatcher = loadDispatcher,
            seasonFetchRepository = seasonFetching(2L) { givenSavedEpisodes(season = 2L, episodeCount = 2) },
        )

        presenter.state.test {
            settled()
            loadDispatcher.scheduler.advanceUntilIdle()
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            val loading = running().picker.shouldNotBeNull()

            loading.isLoading shouldBe true
            loading.episodes.shouldBeEmpty()
            loading.error.shouldBeNull()

            loadDispatcher.scheduler.advanceUntilIdle()
            val loaded = settled().picker.shouldNotBeNull()

            loaded.isLoading shouldBe false
            loaded.episodes.map { it.id } shouldContainExactly listOf(21L, 22L)
        }
    }

    @Test
    fun `should show the saved episodes given the read from before the load does not update`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        val presenter = createPresenter(
            episodeId = 12L,
            seasonFetchRepository = seasonFetching(2L) { givenSavedEpisodes(season = 2L, episodeCount = 2) },
            pickerSeasonRepository = object : SeasonDetailsRepository by seasonDetailsRepository {
                override fun observeSeasonDetails(param: SeasonDetailsParam): Flow<SeasonDetailsWithEpisodes> = flow {
                    emit(seasonDetailsRepository.observeSeasonDetails(param).first())
                    awaitCancellation()
                }
            },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))

            settled().picker?.episodes?.map { it.id } shouldBe listOf(21L, 22L)
        }
    }

    @Test
    fun `should load no season given the picked season is saved`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            seasonDetailsRepository.clearFetchedSeasons()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            settled()

            seasonDetailsRepository.getFetchedSeasons().shouldBeEmpty()
        }
    }

    @Test
    fun `should show an error in the picker alone given the picked season cannot be loaded`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        val presenter = createPresenter(
            episodeId = 12L,
            seasonFetchRepository = seasonFetching(2L) { error("No connection") },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            val state = settled()

            val picker = state.picker.shouldNotBeNull()
            picker.error shouldBe "No connection"
            picker.isLoading shouldBe false
            picker.episodes.shouldBeEmpty()
            state.message.shouldBeNull()
            state.loadError.shouldBeNull()
            state.isLoading shouldBe false
        }
    }

    @Test
    fun `should show an error in the picker alone given the next season still loads for the season card`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        val load = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            episodeId = 13L,
            seasonFetchRepository = seasonFetching(2L) {
                load.await()
                error("No connection")
            },
        )

        presenter.state.test {
            running()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            running()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            running().picker?.isLoading shouldBe true
            load.complete(Unit)
            val state = settled()

            state.picker?.error shouldBe "No connection"
            state.message.shouldBeNull()
        }
    }

    @Test
    fun `should show a message given the next season fails while the season list is open`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        val load = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            episodeId = 13L,
            seasonFetchRepository = seasonFetching(2L) {
                load.await()
                error("No connection")
            },
        )

        presenter.state.test {
            running()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            running()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            running()
            presenter.dispatch(EpisodeDetailsAction.SeasonListOpened)
            running()
            load.complete(Unit)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerDismissed)

            settled().message?.message shouldBe "No connection"
        }
    }

    @Test
    fun `should show the error and then the episodes given the season of the selected episode is not saved and retry is clicked`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        episodeRepository.setEpisodeById(21L, episode(season = 2L, number = 1L))
        var isConnected = false
        val presenter = createPresenter(
            episodeId = 21L,
            seasonFetchRepository = seasonFetching(2L) {
                check(isConnected) { "No connection" }
                givenSavedEpisodes(season = 2L, episodeCount = 2)
            },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled().picker?.error shouldBe "No connection"
            isConnected = true
            presenter.dispatch(EpisodeDetailsAction.PickerRetryClicked)
            val picker = settled().picker.shouldNotBeNull()

            picker.error.shouldBeNull()
            picker.episodes.map { it.id to it.isCurrent } shouldContainExactly listOf(21L to true, 22L to false)
        }
    }

    @Test
    fun `should keep loading given another season loads first`() = runTest {
        givenSeasons(1L to 3, 2L to 0, 3L to 0)
        val load = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            episodeId = 12L,
            seasonFetchRepository = object : SeasonDetailsRepository by seasonDetailsRepository {
                override suspend fun fetchSeasonDetails(param: SeasonDetailsParam, forceRefresh: Boolean) {
                    when (param.seasonNumber) {
                        2L -> {
                            load.await()
                            givenSavedEpisodes(season = 2L, episodeCount = 2)
                        }
                        3L -> awaitCancellation()
                    }
                }
            },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            running()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(3L))
            val picker = running().picker.shouldNotBeNull()
            load.complete(Unit)
            testScheduler.runCurrent()

            expectNoEvents()
            picker.isLoading shouldBe true
            picker.episodes.shouldBeEmpty()
        }
    }

    @Test
    fun `should load the picked season again given retry is clicked in the picker`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        var isConnected = false
        val presenter = createPresenter(
            episodeId = 12L,
            seasonFetchRepository = seasonFetching(2L) {
                check(isConnected) { "No connection" }
                givenSavedEpisodes(season = 2L, episodeCount = 2)
            },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            settled().picker?.error shouldBe "No connection"
            isConnected = true
            presenter.dispatch(EpisodeDetailsAction.PickerRetryClicked)
            val picker = settled().picker.shouldNotBeNull()

            picker.error.shouldBeNull()
            picker.episodes.map { it.id } shouldContainExactly listOf(21L, 22L)
        }
    }

    @Test
    fun `should change nothing given a season fails after another one is picked`() = runTest {
        givenSeasons(1L to 3, 2L to 0, 3L to 2)
        val load = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            episodeId = 12L,
            seasonFetchRepository = seasonFetching(2L) {
                load.await()
                error("No connection")
            },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            running().picker?.isLoading shouldBe true
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(3L))
            val picked = running()
            load.complete(Unit)
            testScheduler.advanceUntilIdle()

            expectNoEvents()
            picked.picker?.episodes?.map { it.id } shouldBe listOf(31L, 32L)
            picked.picker?.error.shouldBeNull()
            picked.message.shouldBeNull()
        }
    }

    @Test
    fun `should change nothing given a season loads after another one is picked`() = runTest {
        givenSeasons(1L to 3, 2L to 0, 3L to 2)
        val load = CompletableDeferred<Unit>()
        val presenter = createPresenter(
            episodeId = 12L,
            seasonFetchRepository = seasonFetching(2L) {
                load.await()
                givenSavedEpisodes(season = 2L, episodeCount = 2)
            },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            running().picker?.isLoading shouldBe true
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(3L))
            running().picker?.episodes?.map { it.id } shouldBe listOf(31L, 32L)
            load.complete(Unit)
            testScheduler.advanceUntilIdle()

            expectNoEvents()
        }
    }

    @Test
    fun `should show an error and log it given the saved season cannot be read`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        var isReadable = false
        val presenter = createPresenter(
            episodeId = 12L,
            pickerSeasonRepository = seasonReading(2L) { check(isReadable) { "Read failed" } },
        )

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            val failed = settled()

            failed.picker?.error shouldBe "Read failed"
            failed.picker?.isLoading shouldBe false
            failed.message.shouldBeNull()
            failed.loadError.shouldBeNull()
            logger.recordedErrors.map { it.throwable.message } shouldContain "Read failed"

            isReadable = true
            presenter.dispatch(EpisodeDetailsAction.PickerRetryClicked)
            val picker = settled().picker.shouldNotBeNull()

            picker.error.shouldBeNull()
            picker.episodes.map { it.id } shouldContainExactly listOf(21L, 22L)
        }
    }

    @Test
    fun `should show no spinner and no error given the picked season has no episodes`() = runTest {
        givenSeasons(1L to 3, 2L to 0)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            val picker = settled().picker.shouldNotBeNull()

            picker.episodes.shouldBeEmpty()
            picker.isLoading shouldBe false
            picker.error.shouldBeNull()
        }
    }

    @Test
    fun `should keep the style given the picker is closed and opened again`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerStyleSelected(EpisodePickerStyle.IMAGES))
            settled().picker?.style shouldBe EpisodePickerStyle.IMAGES
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            presenter.dispatch(EpisodeDetailsAction.SeasonListOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerDismissed)
            settled().picker.shouldBeNull()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            val picker = settled().picker.shouldNotBeNull()

            picker.style shouldBe EpisodePickerStyle.IMAGES
            picker.isChoosingSeason shouldBe false
            picker.seasons.single { it.isSelected }.seasonNumber shouldBe 1L
        }
    }

    @Test
    fun `should keep the style given the screen is restored`() = runTest {
        givenSeasons(1L to 3)
        val stateKeeper = StateKeeperDispatcher()
        createPresenter(episodeId = 12L, stateKeeper = stateKeeper)
            .dispatch(EpisodeDetailsAction.PickerStyleSelected(EpisodePickerStyle.IMAGES))

        val restored = createPresenter(episodeId = 12L, stateKeeper = StateKeeperDispatcher(stateKeeper.save()))

        restored.state.test {
            settled()
            restored.dispatch(EpisodeDetailsAction.PickerOpened)

            settled().picker?.style shouldBe EpisodePickerStyle.IMAGES
        }
    }

    @Test
    fun `should keep the picked season given the season list is opened and closed`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            settled()
            presenter.dispatch(EpisodeDetailsAction.SeasonListOpened)
            val choosing = settled().picker.shouldNotBeNull()

            choosing.isChoosingSeason shouldBe true
            choosing.seasons.single { it.isSelected }.seasonNumber shouldBe 2L

            presenter.dispatch(EpisodeDetailsAction.SeasonListClosed)
            val closed = settled().picker.shouldNotBeNull()

            closed shouldBe choosing.copy(isChoosingSeason = false)
        }
    }

    @Test
    fun `should close the picker given another screen covers the episode`() = runTest {
        givenSeasons(1L to 3)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)
            settled().picker.shouldNotBeNull()
            lifecycle.stop()

            settled().picker.shouldBeNull()
        }
    }

    @Test
    fun `should open no picker given an action of the sheet arrives after it closed`() = runTest {
        givenSeasons(1L to 3, 2L to 2)
        val presenter = createPresenter(episodeId = 12L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(2L))
            presenter.dispatch(EpisodeDetailsAction.SeasonListOpened)
            presenter.dispatch(EpisodeDetailsAction.SeasonListClosed)
            testScheduler.advanceUntilIdle()

            expectNoEvents()
        }
    }

    @Test
    fun `should list the hidden specials first given the selected episode is a special`() = runTest {
        givenSeasons(0L to 2, 1L to 3)
        seasonsRepository.setSeasonsResult(listOf(showSeason(1, episodeCount = 3)))
        val presenter = createPresenter(episodeId = 1L)

        presenter.state.test {
            settled()
            presenter.dispatch(EpisodeDetailsAction.PickerOpened)

            settled().picker?.seasons shouldBe persistentListOf(
                PickerSeasonModel(seasonNumber = 0L, title = "Season 0", episodeCount = "2 Episodes", isSelected = true),
                PickerSeasonModel(seasonNumber = 1L, title = "Season 1", episodeCount = "3 Episodes", isSelected = false),
            )
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(1L))
            val other = settled().picker.shouldNotBeNull()

            other.seasons.map { it.seasonNumber to it.isSelected } shouldContainExactly listOf(0L to false, 1L to true)
            presenter.dispatch(EpisodeDetailsAction.PickerSeasonSelected(0L))

            settled().picker?.episodes?.map { it.id } shouldBe listOf(1L, 2L)
        }
    }

    private suspend fun givenSavedEpisodes(season: Long, episodeCount: Int) {
        seasonDetailsRepository.setSeasonsResult(season, season(number = season, episodeCount = episodeCount))
        (1..episodeCount).forEach { episodeNumber ->
            val episode = episode(season = season, number = episodeNumber.toLong())
            episodeRepository.setEpisodeById(episode.episode_id.id, episode)
        }
    }

    private fun pickerEpisode(id: Long, isCurrent: Boolean) = PickerEpisodeModel(
        id = id,
        number = id % 10,
        label = "Episode ${id % 10}",
        title = "Episode $id",
        imageUrl = "https://image/$id.jpg",
        isCurrent = isCurrent,
    )

    private fun dateSettingReading(read: Flow<Boolean>): DatastoreRepository =
        object : DatastoreRepository by datastoreRepository {
            override fun observeCustomWatchDateEnabled(): Flow<Boolean> = read
        }

    private fun historyFailingForFirstEpisode(isFailing: () -> Boolean): EpisodeRepository =
        object : EpisodeRepository by episodeRepository {
            override fun observeEpisodeWatches(episodeId: Long): Flow<List<EpisodeWatch>> = flow {
                check(episodeId != 11L || !isFailing()) { "Read failed" }
                emitAll(episodeRepository.observeEpisodeWatches(episodeId))
            }
        }

    private fun seasonFetching(number: Long, fetch: suspend () -> Unit): SeasonDetailsRepository =
        object : SeasonDetailsRepository by seasonDetailsRepository {
            override suspend fun fetchSeasonDetails(param: SeasonDetailsParam, forceRefresh: Boolean) {
                if (param.seasonNumber == number) fetch()
            }
        }

    private fun seasonReading(number: Long, read: () -> Unit): SeasonDetailsRepository =
        object : SeasonDetailsRepository by seasonDetailsRepository {
            override fun observeSeasonDetails(param: SeasonDetailsParam): Flow<SeasonDetailsWithEpisodes> = flow {
                if (param.seasonNumber == number) read()
                emitAll(seasonDetailsRepository.observeSeasonDetails(param))
            }
        }

    private suspend fun ReceiveTurbine<EpisodeDetailsState>.settled(): EpisodeDetailsState {
        testDispatcher.scheduler.advanceUntilIdle()
        return expectMostRecentItem()
    }

    private fun ReceiveTurbine<EpisodeDetailsState>.running(): EpisodeDetailsState {
        testDispatcher.scheduler.runCurrent()
        return expectMostRecentItem()
    }

    private suspend fun givenSeasons(vararg seasons: Pair<Long, Int>) {
        castRepository.setSeasonCast(emptyList())
        seasonsRepository.setSeasonsResult(seasons.map { (number, episodeCount) -> showSeason(number, episodeCount) })
        seasons.forEach { (number, episodeCount) -> givenSavedEpisodes(season = number, episodeCount = episodeCount) }
    }

    private suspend fun givenNoSavedSeason() {
        castRepository.setSeasonCast(emptyList())
        seasonsRepository.setSeasonsResult(listOf(showSeason(1)))
        episodeRepository.setEpisodeById(11L, episode(season = 1, number = 1))
    }

    private fun givenWatched(episodeId: Long) {
        episodeRepository.setEpisodeById(
            episodeId,
            episode(season = episodeId / 10, number = episodeId % 10).copy(is_watched = 1L),
        )
    }

    private fun givenAiredAt(instant: String) {
        episodeRepository.setEpisodeById(
            11L,
            episode(season = 1, number = 1).copy(first_aired = Instant.parse(instant).toEpochMilliseconds()),
        )
    }

    private fun givenWatches(episodeId: Long, count: Int) {
        episodeRepository.setEpisodeWatches(
            episodeId,
            (1..count).map { EpisodeWatch(id = "$it", watchedAt = null, isRewatch = it < count) },
        )
    }

    private fun dateSheet(intent: WatchDateSelectionIntent) = WatchDateSelectionRoute(
        WatchDateSelectionParam(
            target = WatchDateSelectionTarget.EPISODE,
            showId = 100L,
            episodeId = 11L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            intent = intent,
        ),
    )

    private fun credit(personId: Long, role: String, kind: EpisodeCreditKind) = EpisodeCredit(
        personId = personId,
        name = "Person $personId",
        role = role,
        kind = kind,
        profilePath = "https://image/person$personId.jpg",
    )

    private fun seasonCast(id: Long) = SeasonCast(
        cast_id = Id(id),
        trakt_id = null,
        name = "Person $id",
        profile_path = "https://image/person$id.jpg",
        character_name = "Role $id",
        episode_count = 1L,
    )

    private fun showSeason(number: Long, episodeCount: Int = 0) = ShowSeasons(
        show_id = Id(100),
        season_id = Id(100 + number),
        season_title = "Season $number",
        season_number = number,
        episode_count = episodeCount.toLong(),
    )

    private fun season(number: Long, episodeCount: Int) = SeasonDetailsWithEpisodes(
        seasonId = 100 + number,
        showId = 100,
        name = "Season $number",
        showTitle = "Breaking Bad",
        seasonOverview = "",
        imageUrl = null,
        seasonNumber = number,
        episodeCount = episodeCount.toLong(),
        episodes = (1..episodeCount).map { episodeNumber ->
            val id = number * 10 + episodeNumber
            EpisodeDetails(
                id = id,
                seasonId = 100 + number,
                name = "Episode $id",
                seasonNumber = number,
                episodeNumber = episodeNumber.toLong(),
                runtime = 45,
                overview = "",
                voteAverage = 8.0,
                voteCount = 10,
                stillPath = "https://image/$id.jpg",
                firstAired = AIRED_MILLIS,
                isWatched = false,
                daysUntilAir = null,
                hasAired = true,
            )
        },
    )

    private fun episode(season: Long, number: Long): EpisodeById {
        val id = season * 10 + number
        return EpisodeById(
            episode_id = Id(id),
            season_id = Id(100 + season),
            show_id = Id(100),
            episode_number = number,
            title = "Episode $id",
            overview = "Overview $id",
            vote_count = 10L,
            ratings = 8.4,
            image_url = "https://image/$id.jpg",
            runtime = 45L,
            first_aired = AIRED_MILLIS,
            season_number = season,
            show_name = "Breaking Bad",
            is_watched = 0L,
            watched_at = null,
        )
    }

    private fun createPresenter(
        episodeId: Long = 11L,
        stateKeeper: StateKeeperDispatcher? = null,
        appScopeLauncher: FakeAppScopeLauncher = FakeAppScopeLauncher(appCoroutineScope),
        loadDispatcher: CoroutineDispatcher = testDispatcher,
        dateSettingRepository: DatastoreRepository = datastoreRepository,
        historyRepository: EpisodeRepository = episodeRepository,
        seasonFetchRepository: SeasonDetailsRepository = seasonDetailsRepository,
        removalRepository: EpisodeRepository = episodeRepository,
        adjacentSeasonRepository: SeasonDetailsRepository = seasonDetailsRepository,
        pickerSeasonRepository: SeasonDetailsRepository = seasonDetailsRepository,
    ): EpisodeDetailsPresenter {
        val dispatchers = AppCoroutineDispatchers(
            main = testDispatcher,
            io = loadDispatcher,
            computation = testDispatcher,
            databaseWrite = testDispatcher,
            databaseRead = testDispatcher,
        )
        val errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" }

        return EpisodeDetailsPresenter(
            param = EpisodeDetailsParam(episodeId = episodeId),
            componentContext = DefaultComponentContext(lifecycle = lifecycle, stateKeeper = stateKeeper),
            observeEpisodeByIdInteractor = ObserveEpisodeByIdInteractor(episodeRepository),
            observeEpisodeHistoryInteractor = ObserveEpisodeHistoryInteractor(historyRepository),
            observeEpisodeCreditsInteractor = ObserveEpisodeCreditsInteractor(castRepository),
            observeRatingInteractor = ObserveRatingInteractor(ratingsRepository),
            observeEpisodeRatingsInteractor = ObserveEpisodeRatingsInteractor(ratingsRepository),
            observableSeasonDetailsInteractor = ObservableSeasonDetailsInteractor(seasonDetailsRepository, castRepository),
            seasonDetailsInteractor = SeasonDetailsInteractor(seasonFetchRepository, dispatchers),
            observableAdjacentSeasonInteractor = ObservableSeasonDetailsInteractor(adjacentSeasonRepository, castRepository),
            observablePickerSeasonInteractor = ObservableSeasonDetailsInteractor(pickerSeasonRepository, castRepository),
            seasonsRepository = seasonsRepository,
            datastoreRepository = datastoreRepository,
            episodeTrackingFactory = testEpisodeTrackingFactory(
                navigator = navigator,
                episodeRepository = episodeRepository,
                datastoreRepository = datastoreRepository,
                ratingsRepository = ratingsRepository,
                subscriptionManager = FakeSubscriptionManager(),
                followedShowsRepository = FakeFollowedShowsRepository(),
                libraryRepository = FakeLibraryRepository(),
                appScopeLauncher = appScopeLauncher,
                localizer = localizer,
                errorToStringMapper = errorToStringMapper,
                logger = logger,
            ),
            markEpisodeUnwatchedInteractor = MarkEpisodeUnwatchedInteractor(removalRepository, rewatchRepository),
            markWatchedAtInteractor = MarkWatchedAtInteractor(
                episodeRepository = episodeRepository,
                rewatchRepository = rewatchRepository,
                watchAgainInteractor = WatchAgainInteractor(rewatchRepository),
                dateTimeProvider = dateTimeProvider,
                episodeMarkEvents = DefaultEpisodeMarkEvents(),
            ),
            shouldShowDatePickerInteractor = ShouldShowDatePickerInteractor(dateSettingRepository),
            dateTimeProvider = dateTimeProvider,
            navigator = navigator,
            mapper = EpisodeDetailsStateMapper(localizer, dateTimeProvider),
            errorToStringMapper = errorToStringMapper,
            logger = logger,
            appScopeLauncher = appScopeLauncher,
        )
    }

    private companion object {
        const val AIRED_MILLIS = 1_200_000_000_000L
    }
}
