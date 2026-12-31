package com.thomaskioko.tvmaniac.watchdateselection.presenter

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.InstanceKeeperDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import com.arkivanov.essenty.statekeeper.StateKeeper
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.ratings.api.EpisodeRating
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TvshowDetails
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.GetMarkCountInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeByIdInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.ObserveEpisodeRewatchesInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.WatchAgainInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObservableShowDetailsInteractor
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodes.api.model.PreviousEpisodeWatch
import com.thomaskioko.tvmaniac.episodes.testing.CountEpisodesToMarkCall
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionIntent
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

internal class WatchDateSelectionPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val appCoroutineScope = CoroutineScope(testDispatcher + SupervisorJob())
    private val episodeRepository = FakeEpisodeRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val navigator = FakeNavigator()
    private val localizer = FakeLocalizer()
    private val logger = FakeLogger()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val echoingDateTimeProvider = object : DateTimeProvider by dateTimeProvider {
        override fun epochToDisplayDateTime(epochMillis: Long, timeZone: TimeZone): String = "$epochMillis in ${timeZone.id}"
    }
    private val appScopeLauncher = FakeAppScopeLauncher(appCoroutineScope)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dateTimeProvider.setCurrentTimeMillis(NOW_MILLIS)
        lifecycle.resume()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        navigator.reset()
    }

    @Test
    fun `should write the current time given just now is selected`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        val call = episodeRepository.lastMarkEpisodeWatchedCall
        call?.watchedAt shouldBe NOW_MILLIS
        call?.useReleaseDate shouldBe false
    }

    @Test
    fun `should ask for the release date given release date is selected`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(firstAired = AIR_DATE_MILLIS))

        val presenter = createPresenter()
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.ReleaseDate)

        val call = episodeRepository.lastMarkEpisodeWatchedCall
        call?.useReleaseDate shouldBe true
        call?.watchedAt.shouldBeNull()
    }

    @Test
    fun `should write the unknown sentinel given unknown date is selected`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.Unknown)

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
    }

    @Test
    fun `should compose the picked date and time in the system zone`() = runTest {
        dateTimeProvider.setTimeZone(BERLIN)
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        pickAndConfirm(presenter, date = LocalDate(2026, 1, 15), time = LocalTime(20, 30))

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe
            LocalDateTime(2026, 1, 15, 20, 30).toInstant(BERLIN).toEpochMilliseconds()
    }

    @Test
    fun `should compose the picked date and time given the zone is on summer time`() = runTest {
        dateTimeProvider.setTimeZone(BERLIN)
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        pickAndConfirm(presenter, date = LocalDate(2026, 7, 15), time = LocalTime(20, 30))

        val summer = LocalDateTime(2026, 7, 15, 20, 30).toInstant(BERLIN).toEpochMilliseconds()
        val winter = LocalDateTime(2026, 1, 15, 20, 30).toInstant(BERLIN).toEpochMilliseconds()
        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe summer
        (winter - summer) % HOUR_MILLIS shouldBe 0L
        summer shouldBe winter + DAYS_JAN_TO_JUL * DAY_MILLIS - HOUR_MILLIS
    }

    @Test
    fun `should clamp to the current time given a date in the future is picked`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        pickAndConfirm(presenter, date = LocalDate(2030, 1, 1), time = LocalTime(12, 0))

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe NOW_MILLIS
    }

    @Test
    fun `should disable the release date option given the episode has no air date`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(firstAired = null))

        val presenter = createPresenter()
        settle(presenter)

        presenter.state.value.option(WatchDateOption.ReleaseDate)?.isEnabled shouldBe false
    }

    @Test
    fun `should enable the release date option given the episode has an air date`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(firstAired = AIR_DATE_MILLIS))

        val presenter = createPresenter()
        settle(presenter)

        presenter.state.value.option(WatchDateOption.ReleaseDate)?.isEnabled shouldBe true
    }

    @Test
    fun `should show the current date given the sheet is correcting a dated mark`() = runTest {
        dateTimeProvider.setEpochToDisplayDateTimeResult("12 Jan 2026 20:30")
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)

        presenter.state.value.currentWatchedAtLabel shouldBe "12 Jan 2026 20:30"
    }

    @Test
    fun `should show the unknown label given the sheet is correcting an undated mark`() = runTest {
        dateTimeProvider.setEpochToDisplayDateTimeResult("1 Jan 1970 00:00")
        episodeRepository.setEpisodeById(
            testEpisode(isWatched = true, watchedAt = WatchedDate.UNKNOWN_MILLIS),
        )

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)

        presenter.state.value.currentWatchedAtLabel shouldBe
            localizer.getString(StringResourceKey.LabelWatchedDateUnknownDisplay)
    }

    @Test
    fun `should dismiss the sheet given the watch date is saved`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should open the rating sheet given quick rate is on and the episode was unwatched`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))

        val presenter = createPresenter()
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>().param.id shouldBe EPISODE_ID
    }

    @Test
    fun `should not open the rating sheet given the episodes up to here are marked`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))

        val presenter = createPresenter(param = episodeParam(episodeNumber = 2L, markPrevious = true))
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.activatedOverlays.shouldBeEmpty()
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should not open the rating sheet given an edit is confirmed before the episode loads`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should not open the rating sheet given the episode is watched again`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true))

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN))
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should treat a singly watched episode as a correction`() = runTest {
        dateTimeProvider.setEpochToDisplayDateTimeResult("12 Jan 2026 20:30")
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 0L)

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)

        presenter.state.value.title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateEditTitle)
        presenter.state.value.currentWatchedAtLabel shouldBe "12 Jan 2026 20:30"

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe NOW_MILLIS
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should treat a rewatched episode as another viewing rather than a correction`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 1L)

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)

        presenter.state.value.title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateTitle)
        presenter.state.value.currentWatchedAtLabel.shouldBeNull()

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        rewatchRepository.lastAddEpisodeWatchedAt shouldBe NOW_MILLIS
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should dismiss the sheet given the provider has not answered for another viewing`() = runTest {
        val providerAnswer = CompletableDeferred<Unit>()
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 1L)
        rewatchRepository.setAddEpisodeToSessionUploadBehavior { providerAnswer.await() }

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)

        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.runCurrent()

        rewatchRepository.lastAddEpisodeWatchedAt shouldBe NOW_MILLIS
        navigator.overlayDismissCount shouldBe 1

        providerAnswer.complete(Unit)
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.overlayDismissCount shouldBe 1
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should keep the sheet open given a sync adds a viewing while the save waits`() = runTest {
        val save = CompletableDeferred<Unit>()
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 1L)
        rewatchRepository.setAddEpisodeToSessionBehavior { save.await() }

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)
        confirmWhileSaveWaits(presenter)

        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 2L)
        testDispatcher.scheduler.runCurrent()

        navigator.overlayDismissCount shouldBe 0

        save.complete(Unit)
        testDispatcher.scheduler.runCurrent()

        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should close once and save one viewing given the save fails after it is stored`() = runTest {
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 1L)
        rewatchRepository.setAddEpisodeToSessionBehavior { saveCount++ }
        rewatchRepository.setAddEpisodeToSessionUploadBehavior { throw IllegalStateException("Disk is full") }

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
        settle(presenter).error.shouldBeNull()
        logger.recordedErrors.map { it.throwable.message } shouldBe listOf("Disk is full")
    }

    @Test
    fun `should save on a second confirm given the episode cannot be read the first time`() = runTest {
        var isReadFailing = false
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(
            episodeRepository = object : EpisodeRepository by episodeRepository {
                override fun observeEpisodeById(episodeId: Long): Flow<EpisodeById?> =
                    if (isReadFailing) flow { error("Read failed") } else episodeRepository.observeEpisodeById(episodeId)
            },
        )
        settle(presenter)
        isReadFailing = true
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        settle(presenter).error?.message shouldBe "Read failed"
        navigator.overlayDismissCount shouldBe 0

        isReadFailing = false
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe NOW_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should leave the next overlay open given the sheet is dismissed before the viewing is saved`() = runTest {
        val save = CompletableDeferred<Unit>()
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 1L)
        rewatchRepository.setAddEpisodeToSessionBehavior {
            save.await()
            saveCount++
        }

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)
        confirmWhileSaveWaits(presenter)

        presenter.dispatch(WatchDateSelectionAction.Dismissed)
        lifecycle.destroy()
        navigator.navigateTo(RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = EPISODE_ID)))
        save.complete(Unit)
        testDispatcher.scheduler.runCurrent()

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should show the error and still save given the episodes cannot be counted`() = runTest {
        val presenter = createPresenter(
            param = seasonParam(),
            episodeRepository = object : EpisodeRepository by episodeRepository {
                override suspend fun countEpisodesToMark(
                    target: WatchedDateTarget,
                    showId: Long,
                    seasonNumber: Long,
                    episodeNumber: Long,
                    markPrevious: Boolean,
                ): Int = error("Count failed")
            },
        )

        settle(presenter).error?.message shouldBe "Count failed"

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        episodeRepository.lastMarkSeasonWatchedCall?.watchedAt shouldBe NOW_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should save on a second confirm given the account is signed out while the save waits`() = runTest {
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            saveCount++
            if (saveCount == 1) awaitCancellation()
        }

        val presenter = createPresenter()
        settle(presenter)
        confirmWhileSaveWaits(presenter)

        appCoroutineScope.coroutineContext.cancelChildren()
        testDispatcher.scheduler.runCurrent()

        settle(presenter).error.shouldBeNull()
        navigator.overlayDismissCount shouldBe 0

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        saveCount shouldBe 2
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should not save a second viewing given the account is signed out after the viewing is stored`() = runTest {
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 1L)
        rewatchRepository.setAddEpisodeToSessionBehavior { saveCount++ }
        rewatchRepository.setAddEpisodeToSessionUploadBehavior { awaitCancellation() }

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)
        confirmWhileSaveWaits(presenter)

        appCoroutineScope.coroutineContext.cancelChildren()
        testDispatcher.scheduler.runCurrent()
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should correct the date given the account is signed out after a first watch is stored`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
            awaitCancellation()
        }

        val presenter = createPresenter()
        settle(presenter)
        confirmWhileSaveWaits(presenter)

        appCoroutineScope.coroutineContext.cancelChildren()
        testDispatcher.scheduler.runCurrent()
        selectAndConfirm(presenter, WatchDateOption.Unknown)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should correct the date given a first watch fails after it is stored`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
            throw IllegalStateException("Disk is full")
        }

        val presenter = createPresenter()
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)
        selectAndConfirm(presenter, WatchDateOption.Unknown)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should correct the date given the sheet is created again after a first watch fails once stored`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
            throw IllegalStateException("Disk is full")
        }
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        val restoredPresenter = createPresenter(stateKeeper = StateKeeperDispatcher(stateKeeper.save()))
        settle(restoredPresenter)
        selectAndConfirm(restoredPresenter, WatchDateOption.Unknown)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should correct the date given the sheet is created again while a first watch is saved`() = runTest {
        dateTimeProvider.setEpochToDisplayDateTimeResult("12 Jan 2026 20:30")
        val save = CompletableDeferred<Unit>()
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            save.await()
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
        }
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        settle(presenter)
        confirmWhileSaveWaits(presenter)
        val savedState = stateKeeper.save()
        lifecycle.destroy()
        save.complete(Unit)
        testDispatcher.scheduler.advanceUntilIdle()

        val restoredPresenter = createPresenter(
            stateKeeper = StateKeeperDispatcher(savedState),
            lifecycle = LifecycleRegistry().apply { resume() },
        )
        settle(restoredPresenter).title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateEditTitle)
        settle(restoredPresenter).currentWatchedAtLabel shouldBe "12 Jan 2026 20:30"
        selectAndConfirm(restoredPresenter, WatchDateOption.Unknown)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should save one viewing given the sheet is created again before a first watch starts to save`() = runTest {
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            saveCount++
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
        }
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        settle(presenter)
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        val savedState = stateKeeper.save()
        lifecycle.destroy()
        testDispatcher.scheduler.advanceUntilIdle()

        val restoredPresenter = createPresenter(
            stateKeeper = StateKeeperDispatcher(savedState),
            lifecycle = LifecycleRegistry().apply { resume() },
        )
        settle(restoredPresenter)
        selectAndConfirm(restoredPresenter, WatchDateOption.Unknown)

        saveCount shouldBe 1
        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
    }

    @Test
    fun `should keep the synced date given a sync stores a viewing after the first mark is confirmed`() = runTest {
        var addedViewings = 0
        rewatchRepository.setAddEpisodeToSessionBehavior { addedViewings++ }
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastUpdateWatchedDateCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt shouldBe NOW_MILLIS
        navigator.overlayDismissCount shouldBe 1
        addedViewings shouldBe 1
    }

    @Test
    fun `should keep the synced date given the sheet is created again after a first watch fails and a sync stores a viewing`() = runTest {
        var addedViewings = 0
        rewatchRepository.setAddEpisodeToSessionBehavior { addedViewings++ }
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("Disk is full") }
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        val restoredPresenter = createPresenter(stateKeeper = StateKeeperDispatcher(stateKeeper.save()))
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        settle(restoredPresenter).title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateTitle)
        settle(restoredPresenter).currentWatchedAtLabel.shouldBeNull()
        selectAndConfirm(restoredPresenter, WatchDateOption.Unknown)

        episodeRepository.lastUpdateWatchedDateCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
        navigator.overlayDismissCount shouldBe 1
        addedViewings shouldBe 1
    }

    @Test
    fun `should correct the date given the sheet is created again while an earlier correction is saved`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
            throw IllegalStateException("Disk is full")
        }
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)
        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown))
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        val savedState = stateKeeper.save()
        lifecycle.destroy()
        testDispatcher.scheduler.advanceUntilIdle()
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = WatchedDate.UNKNOWN_MILLIS))

        val restoredPresenter = createPresenter(
            stateKeeper = StateKeeperDispatcher(savedState),
            lifecycle = LifecycleRegistry().apply { resume() },
        )
        settle(restoredPresenter)
        selectAndConfirm(restoredPresenter, WatchDateOption.JustNow)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe NOW_MILLIS
    }

    @Test
    fun `should correct the date given an earlier correction fails before it is stored and the sheet is created again`() = runTest {
        var isUpdateFailing = true
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
            throw IllegalStateException("Disk is full")
        }
        val failingRepository = object : EpisodeRepository by episodeRepository {
            override suspend fun updateWatchedDate(
                showId: Long,
                seasonNumber: Long,
                episodeNumber: Long,
                watchedAt: Long?,
                useReleaseDate: Boolean,
            ) {
                if (isUpdateFailing) error("Disk is full")
                episodeRepository.updateWatchedDate(
                    showId = showId,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    watchedAt = watchedAt,
                    useReleaseDate = useReleaseDate,
                )
            }
        }
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper, episodeRepository = failingRepository)
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)
        selectAndConfirm(presenter, WatchDateOption.Unknown)
        isUpdateFailing = false

        val restoredPresenter = createPresenter(
            stateKeeper = StateKeeperDispatcher(stateKeeper.save()),
            episodeRepository = failingRepository,
        )
        settle(restoredPresenter)
        selectAndConfirm(restoredPresenter, WatchDateOption.ReleaseDate)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.useReleaseDate shouldBe true
    }

    @Test
    fun `should correct the date given a first watch at the release date fails after it is stored`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS + RUNTIME_MILLIS))
            throw IllegalStateException("Disk is full")
        }

        val presenter = createPresenter()
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.ReleaseDate)
        selectAndConfirm(presenter, WatchDateOption.Unknown)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
    }

    @Test
    fun `should correct the date given the first confirm comes before the episode loads and the sheet is created again`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
        }
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        val savedState = stateKeeper.save()
        lifecycle.destroy()
        testDispatcher.scheduler.advanceUntilIdle()

        val restoredPresenter = createPresenter(
            stateKeeper = StateKeeperDispatcher(savedState),
            lifecycle = LifecycleRegistry().apply { resume() },
        )
        settle(restoredPresenter)
        selectAndConfirm(restoredPresenter, WatchDateOption.Unknown)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
    }

    @Test
    fun `should correct the date given an unwatched episode is confirmed again before it loads and the sheet is created again`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
            throw IllegalStateException("Disk is full")
        }
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        val secondLifecycle = LifecycleRegistry().apply { resume() }
        val secondStateKeeper = StateKeeperDispatcher(stateKeeper.save())
        val secondPresenter = createPresenter(
            stateKeeper = secondStateKeeper,
            lifecycle = secondLifecycle,
        )
        secondPresenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown))
        secondPresenter.dispatch(WatchDateSelectionAction.Confirmed)
        val savedState = secondStateKeeper.save()
        secondLifecycle.destroy()
        testDispatcher.scheduler.advanceUntilIdle()
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = WatchedDate.UNKNOWN_MILLIS))

        val thirdPresenter = createPresenter(
            stateKeeper = StateKeeperDispatcher(savedState),
            lifecycle = LifecycleRegistry().apply { resume() },
        )
        settle(thirdPresenter)
        selectAndConfirm(thirdPresenter, WatchDateOption.JustNow)

        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe NOW_MILLIS
    }

    @Test
    fun `should keep the earlier date given another viewing with that date fails before the episode loads`() = runTest {
        var isSaveFailing = true
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = WatchedDate.UNKNOWN_MILLIS))
        rewatchRepository.setAddEpisodeToSessionBehavior { if (isSaveFailing) error("Disk is full") }

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN))
        selectAndConfirm(presenter, WatchDateOption.Unknown)
        isSaveFailing = false

        settle(presenter).title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateTitle)
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        episodeRepository.lastUpdateWatchedDateCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt shouldBe NOW_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should keep the earlier date given the sheet is created again before another viewing with that date is saved`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = WatchedDate.UNKNOWN_MILLIS))
        val param = episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN)
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(param = param, stateKeeper = stateKeeper)
        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown))
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        val savedState = stateKeeper.save()
        lifecycle.destroy()
        appCoroutineScope.coroutineContext.cancelChildren()

        val restoredPresenter = createPresenter(
            param = param,
            stateKeeper = StateKeeperDispatcher(savedState),
            lifecycle = LifecycleRegistry().apply { resume() },
        )
        settle(restoredPresenter)
        selectAndConfirm(restoredPresenter, WatchDateOption.JustNow)

        episodeRepository.lastUpdateWatchedDateCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt shouldBe NOW_MILLIS
    }

    @Test
    fun `should keep the earlier date given another viewing fails and the sheet is created again`() = runTest {
        var isSaveFailing = true
        var addedViewings = 0
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = WatchedDate.UNKNOWN_MILLIS))
        rewatchRepository.setAddEpisodeToSessionBehavior { if (isSaveFailing) error("Disk is full") else addedViewings++ }
        val param = episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN)
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(param = param, stateKeeper = stateKeeper)
        selectAndConfirm(presenter, WatchDateOption.Unknown)
        settle(presenter).error?.message shouldBe "Disk is full"
        navigator.overlayDismissCount shouldBe 0
        isSaveFailing = false

        val restoredPresenter = createPresenter(param = param, stateKeeper = StateKeeperDispatcher(stateKeeper.save()))
        settle(restoredPresenter)
        selectAndConfirm(restoredPresenter, WatchDateOption.JustNow)

        episodeRepository.lastUpdateWatchedDateCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt shouldBe NOW_MILLIS
        addedViewings shouldBe 1
    }

    @Test
    fun `should keep the synced date given an edit fails after its viewing is removed and a sync stores another`() = runTest {
        val param = episodeParam(intent = WatchDateSelectionIntent.EDIT)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
        episodeRepository.setMarkEpisodeWatchedBehavior { error("Disk is full") }

        val presenter = createPresenter(param = param)
        settle(presenter).title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateEditTitle)
        episodeRepository.setEpisodeById(testEpisode())
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))

        settle(presenter).title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateTitle)
        settle(presenter).currentWatchedAtLabel.shouldBeNull()
        selectAndConfirm(presenter, WatchDateOption.Unknown)

        episodeRepository.lastUpdateWatchedDateCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
    }

    @Test
    fun `should add a viewing given a watched episode with the same date is confirmed before it loads`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = WatchedDate.UNKNOWN_MILLIS))

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN))
        selectAndConfirm(presenter, WatchDateOption.Unknown)

        episodeRepository.lastUpdateWatchedDateCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
    }

    @Test
    fun `should add a viewing given a sync stores the chosen date after the first mark is confirmed`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastUpdateWatchedDateCall.shouldBeNull()
        rewatchRepository.lastAddEpisodeWatchedAt shouldBe NOW_MILLIS
    }

    @Test
    fun `should save on a second confirm given the account is signed out before the save starts`() = runTest {
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { saveCount++ }

        val presenter = createPresenter()
        settle(presenter)
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        appCoroutineScope.coroutineContext.cancelChildren()
        testDispatcher.scheduler.advanceUntilIdle()

        saveCount shouldBe 0
        navigator.overlayDismissCount shouldBe 0

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should close with no rating sheet given the rating cannot be read after a save`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(
            ratingsRepository = object : RatingsRepository by ratingsRepository {
                override fun observeEpisodeRating(episodeId: Long): Flow<EpisodeRating> = flow { error("Read failed") }
            },
        )
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 1
        navigator.activatedOverlays.shouldBeEmpty()
        logger.recordedErrors.map { it.throwable.message } shouldBe listOf("Read failed")
    }

    @Test
    fun `should keep the title and date line given the held episode is stored while the sheet closes`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
        }

        val presenter = createPresenter()
        val beforeConfirm = settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 1
        settle(presenter) shouldBe beforeConfirm
    }

    @Test
    fun `should follow the episode again given the save fails after it is stored`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = NOW_MILLIS))
            throw IllegalStateException("Disk is full")
        }

        val presenter = createPresenter()
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        settle(presenter).title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateEditTitle)
        settle(presenter).currentWatchedAtLabel.shouldNotBeNull()
    }

    @Test
    fun `should correct the date given mark watched is tapped before the episode loads`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastUpdateWatchedDateCall?.watchedAt shouldBe NOW_MILLIS
        rewatchRepository.lastAddEpisodeWatchedAt.shouldBeNull()
    }

    @Test
    fun `should keep the sheet open with the error given the watch date fails to save`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("Disk is full") }

        val presenter = createPresenter()
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 0
        settle(presenter).error?.message shouldBe "Disk is full"

        episodeRepository.setMarkEpisodeWatchedBehavior {}
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should keep the sheet open with the error given another viewing cannot be saved`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 1L)
        rewatchRepository.setAddEpisodeToSessionBehavior { throw IllegalStateException("Disk is full") }

        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.EDIT))
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 0
        settle(presenter).error?.message shouldBe "Disk is full"

        rewatchRepository.setAddEpisodeToSessionBehavior { rewatchRepository.setRewatchesForEpisode(EPISODE_ID, 2L) }
        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should clear the error given it has been shown`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("Disk is full") }

        val presenter = createPresenter()
        settle(presenter)
        selectAndConfirm(presenter, WatchDateOption.JustNow)
        val error = settle(presenter).error.shouldNotBeNull()

        presenter.dispatch(WatchDateSelectionAction.MessageShown(error.id))

        settle(presenter).error.shouldBeNull()
    }

    @Test
    fun `should not open the rating sheet given the watch date fails to save`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("Disk is full") }

        val presenter = createPresenter()
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 0
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should open the rating sheet given an unwatched episode is confirmed before it loads`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode(isWatched = false))

        val presenter = createPresenter()
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>().param.id shouldBe EPISODE_ID
    }

    @Test
    fun `should save the current time given nothing else is selected`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        presenter.state.value.selected shouldBe WatchDateOption.JustNow

        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe NOW_MILLIS
    }

    @Test
    fun `should save the time of the tap on mark watched given just now is selected`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)
        dateTimeProvider.setCurrentTimeMillis(NOW_MILLIS + HOUR_MILLIS)

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe NOW_MILLIS + HOUR_MILLIS
    }

    @Test
    fun `should save nothing given an option is selected and a date is picked`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown))
        settle(presenter)

        presenter.state.value.selected shouldBe WatchDateOption.Unknown

        presenter.dispatch(
            WatchDateSelectionAction.DatePicked(date = LocalDate(2026, 1, 15), time = LocalTime(20, 30)),
        )
        settle(presenter)

        presenter.state.value.selected shouldBe WatchDateOption.Picked
        appScopeLauncher.launches.shouldBeEmpty()
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        navigator.overlayDismissCount shouldBe 0
    }

    @Test
    fun `should save once given mark watched is tapped twice`() = runTest {
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { saveCount++ }

        val presenter = createPresenter()
        settle(presenter)

        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown))
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        saveCount shouldBe 1
        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should keep just now given pick a date is selected before a date is picked`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Picked))
        settle(presenter)

        presenter.state.value.selected shouldBe WatchDateOption.JustNow
    }

    @Test
    fun `should save the picked date given pick a date is selected again after another option`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        settle(presenter)

        presenter.dispatch(
            WatchDateSelectionAction.DatePicked(date = LocalDate(2026, 1, 15), time = LocalTime(20, 30)),
        )
        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown))
        selectAndConfirm(presenter, WatchDateOption.Picked)

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe
            LocalDateTime(2026, 1, 15, 20, 30).toInstant(TimeZone.UTC).toEpochMilliseconds()
    }

    @Test
    fun `should save the picked date given the sheet is created again after the pick`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        settle(presenter)
        presenter.dispatch(
            WatchDateSelectionAction.DatePicked(date = LocalDate(2026, 1, 15), time = LocalTime(20, 30)),
        )

        val restoredPresenter = createPresenter(stateKeeper = StateKeeperDispatcher(stateKeeper.save()))

        restoredPresenter.state.value.selected shouldBe WatchDateOption.Picked

        restoredPresenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe
            LocalDateTime(2026, 1, 15, 20, 30).toInstant(TimeZone.UTC).toEpochMilliseconds()
    }

    @Test
    fun `should save nothing given the sheet is created again and the previous watch has not loaded`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())
        setPreviousWatch(episodeNumber = 1L)
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(stateKeeper = stateKeeper)
        settle(presenter)
        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.SameAsPrevious))

        val restoredPresenter = createPresenter(stateKeeper = StateKeeperDispatcher(stateKeeper.save()))
        restoredPresenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()

        restoredPresenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe PREVIOUS_WATCHED_AT_MILLIS
    }

    @Test
    fun `should keep the selected option given the disabled air date is selected`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(firstAired = null))

        val presenter = createPresenter()
        settle(presenter)

        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown))
        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.ReleaseDate))
        settle(presenter)

        presenter.state.value.selected shouldBe WatchDateOption.Unknown
    }

    @Test
    fun `should list the options of an episode with their dates`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(firstAired = AIR_DATE_MILLIS))

        val presenter = createPresenter(dateTimeProvider = echoingDateTimeProvider)
        val state = settle(presenter)

        state.options shouldBe listOf(
            justNowOption(detail = echo(NOW_MILLIS)),
            releaseDateOption(detail = echo(AIR_DATE_MILLIS + RUNTIME_MILLIS)),
            unknownOption(),
            pickedOption(detail = null),
        )
        presenter.stateValue.value shouldBe state
    }

    @Test
    fun `should list the options before the episode is loaded`() = runTest {
        val presenter = createPresenter()

        presenter.stateValue.value.options.map { it.option } shouldBe listOf(
            WatchDateOption.JustNow,
            WatchDateOption.ReleaseDate,
            WatchDateOption.Unknown,
            WatchDateOption.Picked,
        )
        presenter.stateValue.value.selected shouldBe WatchDateOption.JustNow
    }

    @Test
    fun `should show no date on the air date option given the episode has no air date`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(firstAired = null))

        val presenter = createPresenter(dateTimeProvider = echoingDateTimeProvider)
        val state = settle(presenter)

        state.option(WatchDateOption.ReleaseDate) shouldBe releaseDateOption(detail = null, isEnabled = false)
    }

    @Test
    fun `should show the picked date and time given a date is picked`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(dateTimeProvider = echoingDateTimeProvider)
        settle(presenter)
        presenter.dispatch(
            WatchDateSelectionAction.DatePicked(date = LocalDate(2026, 1, 15), time = LocalTime(20, 30)),
        )

        settle(presenter).option(WatchDateOption.Picked) shouldBe pickedOption(
            detail = echo(LocalDateTime(2026, 1, 15, 20, 30).toInstant(TimeZone.UTC).toEpochMilliseconds()),
        )
    }

    @Test
    fun `should offer the time of the episode before after the air date`() = runTest {
        setPreviousWatch(episodeNumber = 2L)
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(param = episodeParam(episodeNumber = 2L), dateTimeProvider = echoingDateTimeProvider)
        val state = settle(presenter)

        state.options.map { it.option } shouldBe listOf(
            WatchDateOption.JustNow,
            WatchDateOption.ReleaseDate,
            WatchDateOption.SameAsPrevious,
            WatchDateOption.Unknown,
            WatchDateOption.Picked,
        )
        state.option(WatchDateOption.SameAsPrevious) shouldBe WatchDateOptionModel(
            option = WatchDateOption.SameAsPrevious,
            label = localizer.getString(StringResourceKey.LabelWatchedDateSameAsPrevious, "S02E01"),
            detail = echo(PREVIOUS_WATCHED_AT_MILLIS),
            isEnabled = true,
        )
    }

    @Test
    fun `should save the exact instant of the episode before given same time is selected`() = runTest {
        setPreviousWatch(episodeNumber = 2L)
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(param = episodeParam(episodeNumber = 2L))
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.SameAsPrevious)

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe PREVIOUS_WATCHED_AT_MILLIS
        episodeRepository.lastMarkEpisodeWatchedCall?.useReleaseDate shouldBe false
    }

    @Test
    fun `should not offer the time of the episode before given a season`() = runTest {
        setPreviousWatch(episodeNumber = 0L)

        val presenter = createPresenter(param = seasonParam())

        settle(presenter).options.map { it.option } shouldBe OPTIONS_WITHOUT_SAME_TIME
    }

    @Test
    fun `should not offer the time of the episode before given a show`() = runTest {
        setPreviousWatch(seasonNumber = 0L, episodeNumber = 0L)

        val presenter = createPresenter(param = showParam())

        settle(presenter).options.map { it.option } shouldBe OPTIONS_WITHOUT_SAME_TIME
    }

    @Test
    fun `should not offer the time of the episode before given the episodes up to here`() = runTest {
        setPreviousWatch(episodeNumber = 2L)
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(param = episodeParam(episodeNumber = 2L, markPrevious = true))

        settle(presenter).options.map { it.option } shouldBe OPTIONS_WITHOUT_SAME_TIME
    }

    @Test
    fun `should show no air date given the episodes up to here`() = runTest {
        episodeRepository.setEpisodeById(testEpisode(firstAired = AIR_DATE_MILLIS))

        val presenter = createPresenter(param = episodeParam(episodeNumber = 2L, markPrevious = true))

        settle(presenter).option(WatchDateOption.ReleaseDate) shouldBe releaseDateOption(detail = null)
    }

    @Test
    fun `should not offer the time of the episode before given its date is unknown`() = runTest {
        setPreviousWatch(episodeNumber = 2L, watchedAt = WatchedDate.UNKNOWN_MILLIS)
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(param = episodeParam(episodeNumber = 2L))

        settle(presenter).options.map { it.option } shouldBe OPTIONS_WITHOUT_SAME_TIME
    }

    @Test
    fun `should not offer the time of the episode before given it has no watch`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(param = episodeParam(episodeNumber = 2L))
        settle(presenter)
        presenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.SameAsPrevious))
        val state = settle(presenter)

        state.options.map { it.option } shouldBe OPTIONS_WITHOUT_SAME_TIME
        state.selected shouldBe WatchDateOption.JustNow
    }

    @Test
    fun `should name the show and the episode given one episode`() = runTest {
        setShow(name = "Slow Horses")
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter(param = episodeParam(seasonNumber = 6L, episodeNumber = 1L))
        val state = settle(presenter)

        state.subtitle shouldBe "Slow Horses · S06E01"
        state.posterUrl shouldBe POSTER_URL
        state.confirmLabel shouldBe localizer.getString(StringResourceKey.LabelEpisodeActionMarkWatched)
    }

    @Test
    fun `should take the show name from the episode given the show is unknown`() = runTest {
        episodeRepository.setEpisodeById(testEpisode())

        val presenter = createPresenter()
        val state = settle(presenter)

        state.subtitle shouldBe "Breaking Bad · S01E01"
        state.posterUrl.shouldBeNull()
    }

    @Test
    fun `should save without a title or poster given nothing is known about the show`() = runTest {
        val presenter = createPresenter()
        val state = settle(presenter)

        state.subtitle shouldBe "S01E01"
        state.posterUrl.shouldBeNull()

        selectAndConfirm(presenter, WatchDateOption.JustNow)

        episodeRepository.lastMarkEpisodeWatchedCall?.watchedAt shouldBe NOW_MILLIS
    }

    @Test
    fun `should show the season title with its count given a season`() = runTest {
        setShow(name = "The Terminal List")
        setEpisodesToMark(target = WatchedDateTarget.SEASON, seasonNumber = 1L, count = 4)

        val presenter = createPresenter(param = seasonParam())
        val state = settle(presenter)

        state.title shouldBe localizer.getString(StringResourceKey.LabelWatchedDateTitle)
        state.subtitle shouldBe "The Terminal List · ${localizer.getPlural(PluralsResourceKey.EpisodeCount, 4, 4)}"
        state.posterUrl shouldBe POSTER_URL
        state.confirmLabel shouldBe localizer.getPlural(PluralsResourceKey.BtnMarkEpisodesWatched, 4, 4)
    }

    @Test
    fun `should count every episode left given a show`() = runTest {
        setShow(name = "The Terminal List")
        setEpisodesToMark(target = WatchedDateTarget.SHOW, count = 8)

        val presenter = createPresenter(param = showParam())
        val state = settle(presenter)

        state.subtitle shouldBe "The Terminal List · ${localizer.getPlural(PluralsResourceKey.EpisodeCount, 8, 8)}"
        state.confirmLabel shouldBe localizer.getPlural(PluralsResourceKey.BtnMarkEpisodesWatched, 8, 8)
    }

    @Test
    fun `should count the episodes before given the episodes up to here`() = runTest {
        setShow(name = "The Terminal List")
        episodeRepository.setEpisodeById(testEpisode())
        setEpisodesToMark(
            target = WatchedDateTarget.EPISODE,
            seasonNumber = 1L,
            episodeNumber = 4L,
            markPrevious = true,
            count = 4,
        )

        val presenter = createPresenter(param = episodeParam(episodeNumber = 4L, markPrevious = true))
        val state = settle(presenter)

        state.subtitle shouldBe "The Terminal List · ${localizer.getPlural(PluralsResourceKey.EpisodeCount, 4, 4)}"
        state.confirmLabel shouldBe localizer.getPlural(PluralsResourceKey.BtnMarkEpisodesWatched, 4, 4)
    }

    @Test
    fun `should say mark watched given the count is not loaded yet`() = runTest {
        setEpisodesToMark(target = WatchedDateTarget.SEASON, seasonNumber = 1L, count = 4)

        val presenter = createPresenter(param = seasonParam())

        presenter.stateValue.value.confirmLabel shouldBe
            localizer.getString(StringResourceKey.LabelEpisodeActionMarkWatched)
        presenter.stateValue.value.subtitle shouldBe ""
    }

    @Test
    fun `should say mark watched given no episode is left to mark`() = runTest {
        setEpisodesToMark(target = WatchedDateTarget.SEASON, seasonNumber = 1L, count = 0)

        val presenter = createPresenter(param = seasonParam())

        settle(presenter).confirmLabel shouldBe localizer.getString(StringResourceKey.LabelEpisodeActionMarkWatched)
    }

    @Test
    fun `should save the season with the selected option given a season`() = runTest {
        val presenter = createPresenter(param = seasonParam())
        settle(presenter)

        selectAndConfirm(presenter, WatchDateOption.Unknown)

        episodeRepository.lastMarkSeasonWatchedCall?.watchedAt shouldBe WatchedDate.UNKNOWN_MILLIS
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should dismiss the sheet given the sheet is dismissed`() = runTest {
        val presenter = createPresenter()

        presenter.dispatch(WatchDateSelectionAction.Dismissed)

        navigator.overlayDismissCount shouldBe 1
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should close and save one viewing given the screen rotates while another viewing is saved`() = runTest {
        val save = CompletableDeferred<Unit>()
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setAddEpisodeToSessionBehavior {
            save.await()
            saveCount++
        }
        val rotatedPresenter = rotateWhileSaveRuns(episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN))

        rotatedPresenter.dispatch(WatchDateSelectionAction.OptionSelected(WatchDateOption.Unknown))
        confirmWhileSaveWaits(rotatedPresenter)
        navigator.overlayDismissCount shouldBe 0
        save.complete(Unit)
        testDispatcher.scheduler.advanceUntilIdle()

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should open the rating sheet given the screen rotates while a first watch is saved`() = runTest {
        val save = CompletableDeferred<Unit>()
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }
        rotateWhileSaveRuns(episodeParam())

        save.complete(Unit)
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.overlayDismissCount shouldBe 1
        navigator.activatedOverlays shouldBe listOf(
            RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = EPISODE_ID)),
        )
    }

    @Test
    fun `should show the error and save on a second confirm given the screen rotates while a save fails`() = runTest {
        val save = CompletableDeferred<Unit>()
        var isSaveFailing = true
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setAddEpisodeToSessionBehavior {
            save.await()
            if (isSaveFailing) error("Disk is full") else saveCount++
        }
        val rotatedPresenter = rotateWhileSaveRuns(episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN))

        save.complete(Unit)
        settle(rotatedPresenter).error?.message shouldBe "Disk is full"
        navigator.overlayDismissCount shouldBe 0

        isSaveFailing = false
        selectAndConfirm(rotatedPresenter, WatchDateOption.JustNow)

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should save on a second confirm given the screen rotates and the account is signed out`() = runTest {
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior {
            saveCount++
            if (saveCount == 1) awaitCancellation()
        }
        val rotatedPresenter = rotateWhileSaveRuns(episodeParam())

        appCoroutineScope.coroutineContext.cancelChildren()
        settle(rotatedPresenter)
        selectAndConfirm(rotatedPresenter, WatchDateOption.JustNow)

        saveCount shouldBe 2
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should close once given another viewing is saved before the rotated sheet exists`() = runTest {
        val save = CompletableDeferred<Unit>()
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setAddEpisodeToSessionBehavior {
            save.await()
            saveCount++
        }

        rotateWhileSaveRuns(episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN)) {
            save.complete(Unit)
            testDispatcher.scheduler.advanceUntilIdle()
            navigator.overlayDismissCount shouldBe 0
        }

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should close when the app is open again given a viewing is saved in the background`() = runTest {
        val save = CompletableDeferred<Unit>()
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setAddEpisodeToSessionBehavior { save.await() }
        val presenter = createPresenter(param = episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN))
        settle(presenter)
        confirmWhileSaveWaits(presenter)

        lifecycle.stop()
        save.complete(Unit)
        testDispatcher.scheduler.advanceUntilIdle()
        navigator.overlayDismissCount shouldBe 0

        lifecycle.resume()
        testDispatcher.scheduler.advanceUntilIdle()
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should ask for the rating of the next episode given the sheet is dismissed before a first watch is saved`() = runTest {
        val save = CompletableDeferred<Unit>()
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }
        val shouldPromptForRating = shouldPromptForRatingInteractor()
        val presenter = createPresenter(shouldPromptForRatingInteractor = shouldPromptForRating)
        settle(presenter)
        confirmWhileSaveWaits(presenter)
        lifecycle.destroy()
        save.complete(Unit)
        testDispatcher.scheduler.advanceUntilIdle()

        val nextPresenter = createPresenter(
            param = episodeParam().copy(episodeId = NEXT_EPISODE_ID),
            lifecycle = LifecycleRegistry().apply { resume() },
            shouldPromptForRatingInteractor = shouldPromptForRating,
        )
        settle(nextPresenter)
        navigator.overlayDismissCount shouldBe 0
        selectAndConfirm(nextPresenter, WatchDateOption.JustNow)

        navigator.overlayDismissCount shouldBe 1
        navigator.activatedOverlays shouldBe listOf(
            RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = NEXT_EPISODE_ID)),
        )
    }

    @Test
    fun `should close once given the account is signed out while the rating is read`() = runTest {
        val rating = CompletableDeferred<EpisodeRating>()
        var saveCount = 0
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { saveCount++ }
        val presenter = createPresenter(
            ratingsRepository = object : RatingsRepository by ratingsRepository {
                override fun observeEpisodeRating(episodeId: Long): Flow<EpisodeRating> = flow { emit(rating.await()) }
            },
        )
        settle(presenter)
        confirmWhileSaveWaits(presenter)

        appCoroutineScope.coroutineContext.cancelChildren()
        testDispatcher.scheduler.runCurrent()
        confirmWhileSaveWaits(presenter)
        rating.complete(ratingsRepository.observeEpisodeRating(EPISODE_ID).first())
        testDispatcher.scheduler.advanceUntilIdle()

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should open the rating sheet given a first watch is saved before the rotated sheet exists`() = runTest {
        val save = CompletableDeferred<Unit>()
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode())
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }

        rotateWhileSaveRuns(episodeParam()) {
            save.complete(Unit)
            testDispatcher.scheduler.advanceUntilIdle()
        }

        navigator.overlayDismissCount shouldBe 1
        navigator.activatedOverlays shouldBe listOf(
            RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = EPISODE_ID)),
        )
    }

    @Test
    fun `should show the error and save on a second confirm given a save fails before the rotated sheet exists`() = runTest {
        val save = CompletableDeferred<Unit>()
        var isSaveFailing = true
        var saveCount = 0
        episodeRepository.setEpisodeById(testEpisode(isWatched = true, watchedAt = AIR_DATE_MILLIS))
        rewatchRepository.setAddEpisodeToSessionBehavior {
            save.await()
            if (isSaveFailing) error("Disk is full") else saveCount++
        }
        val rotatedPresenter = rotateWhileSaveRuns(episodeParam(intent = WatchDateSelectionIntent.WATCH_AGAIN)) {
            save.complete(Unit)
            testDispatcher.scheduler.runCurrent()
        }
        rotatedPresenter.state.value.error?.message shouldBe "Disk is full"
        navigator.overlayDismissCount shouldBe 0

        isSaveFailing = false
        selectAndConfirm(rotatedPresenter, WatchDateOption.JustNow)

        saveCount shouldBe 1
        navigator.overlayDismissCount shouldBe 1
    }

    @Test
    fun `should open the rating sheet after a rotation given the app is in the background while the rating is read`() = runTest {
        val rating = CompletableDeferred<EpisodeRating>()
        datastoreRepository.saveQuickRateEnabled(true)
        episodeRepository.setEpisodeById(testEpisode())
        val shouldPromptForRating = shouldPromptForRatingInteractor(
            object : RatingsRepository by ratingsRepository {
                override fun observeEpisodeRating(episodeId: Long): Flow<EpisodeRating> = flow { emit(rating.await()) }
            },
        )
        val instanceKeeper = InstanceKeeperDispatcher()
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(
            stateKeeper = stateKeeper,
            instanceKeeper = instanceKeeper,
            shouldPromptForRatingInteractor = shouldPromptForRating,
        )
        settle(presenter)
        confirmWhileSaveWaits(presenter)

        lifecycle.stop()
        val savedState = stateKeeper.save()
        rating.complete(ratingsRepository.observeEpisodeRating(EPISODE_ID).first())
        testDispatcher.scheduler.advanceUntilIdle()
        navigator.overlayDismissCount shouldBe 0
        lifecycle.destroy()

        val rotatedPresenter = createPresenter(
            stateKeeper = StateKeeperDispatcher(savedState),
            instanceKeeper = instanceKeeper,
            lifecycle = LifecycleRegistry().apply { resume() },
            shouldPromptForRatingInteractor = shouldPromptForRating,
        )
        settle(rotatedPresenter)

        navigator.overlayDismissCount shouldBe 1
        navigator.activatedOverlays shouldBe listOf(
            RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = EPISODE_ID)),
        )
    }

    private fun rotateWhileSaveRuns(
        param: WatchDateSelectionParam,
        beforeNewSheet: () -> Unit = {},
    ): WatchDateSelectionPresenter {
        val instanceKeeper = InstanceKeeperDispatcher()
        val stateKeeper = StateKeeperDispatcher()
        val presenter = createPresenter(param = param, stateKeeper = stateKeeper, instanceKeeper = instanceKeeper)
        settle(presenter)
        confirmWhileSaveWaits(presenter)
        val savedState = stateKeeper.save()
        lifecycle.destroy()
        beforeNewSheet()

        val rotatedPresenter = createPresenter(
            param = param,
            stateKeeper = StateKeeperDispatcher(savedState),
            instanceKeeper = instanceKeeper,
            lifecycle = LifecycleRegistry().apply { resume() },
        )
        testDispatcher.scheduler.runCurrent()
        return rotatedPresenter
    }

    private fun settle(presenter: WatchDateSelectionPresenter): WatchDateSelectionState {
        testDispatcher.scheduler.advanceUntilIdle()
        return presenter.state.value
    }

    private fun selectAndConfirm(presenter: WatchDateSelectionPresenter, option: WatchDateOption) {
        presenter.dispatch(WatchDateSelectionAction.OptionSelected(option))
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    private fun confirmWhileSaveWaits(presenter: WatchDateSelectionPresenter) {
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.runCurrent()
    }

    private fun pickAndConfirm(presenter: WatchDateSelectionPresenter, date: LocalDate, time: LocalTime) {
        presenter.dispatch(WatchDateSelectionAction.DatePicked(date = date, time = time))
        presenter.dispatch(WatchDateSelectionAction.Confirmed)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    private fun WatchDateSelectionState.option(option: WatchDateOption): WatchDateOptionModel? =
        options.firstOrNull { it.option == option }

    private fun setPreviousWatch(
        episodeNumber: Long,
        seasonNumber: Long = 1L,
        watchedAt: Long = PREVIOUS_WATCHED_AT_MILLIS,
    ) {
        episodeRepository.setPreviousEpisodeWatch(
            showId = SHOW_ID,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            watch = PreviousEpisodeWatch(seasonNumber = 2L, episodeNumber = 1L, watchedAt = watchedAt),
        )
    }

    private fun setShow(name: String) {
        showDetailsRepository.setShowDetailsResult(
            TvshowDetails(
                trakt_id = SHOW_ID,
                tmdb_id = Id(SHOW_ID),
                name = name,
                overview = "A team of misfits.",
                language = "en",
                year = "2022",
                ratings = 8.0,
                status = "Ended",
                vote_count = 1L,
                poster_path = POSTER_URL,
                backdrop_path = null,
                logo_path = null,
                textless_poster_path = null,
                artwork_checked = 0,
                genres = emptyList(),
                season_numbers = "1",
                in_library = 0L,
            ),
        )
    }

    private fun setEpisodesToMark(
        target: WatchedDateTarget,
        count: Int,
        seasonNumber: Long = 0L,
        episodeNumber: Long = 0L,
        markPrevious: Boolean = false,
    ) {
        episodeRepository.setEpisodesToMarkCount(
            call = CountEpisodesToMarkCall(
                target = target,
                showId = SHOW_ID,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                markPrevious = markPrevious,
            ),
            count = count,
        )
    }

    private fun echo(epochMillis: Long): String = "$epochMillis in UTC"

    private fun justNowOption(detail: String) = WatchDateOptionModel(
        option = WatchDateOption.JustNow,
        label = localizer.getString(StringResourceKey.LabelWatchedDateJustNow),
        detail = detail,
        isEnabled = true,
    )

    private fun releaseDateOption(detail: String?, isEnabled: Boolean = true) = WatchDateOptionModel(
        option = WatchDateOption.ReleaseDate,
        label = localizer.getString(StringResourceKey.LabelWatchedDateReleaseDate),
        detail = detail,
        isEnabled = isEnabled,
    )

    private fun unknownOption() = WatchDateOptionModel(
        option = WatchDateOption.Unknown,
        label = localizer.getString(StringResourceKey.LabelWatchedDateUnknown),
        detail = localizer.getString(StringResourceKey.LabelWatchedDateUnknownDetail),
        isEnabled = true,
    )

    private fun pickedOption(detail: String?) = WatchDateOptionModel(
        option = WatchDateOption.Picked,
        label = localizer.getString(StringResourceKey.LabelWatchedDateOther),
        detail = detail,
        isEnabled = true,
    )

    private fun createPresenter(
        param: WatchDateSelectionParam = episodeParam(),
        dateTimeProvider: DateTimeProvider = this.dateTimeProvider,
        stateKeeper: StateKeeper = StateKeeperDispatcher(),
        instanceKeeper: InstanceKeeper = InstanceKeeperDispatcher(),
        episodeRepository: EpisodeRepository = this.episodeRepository,
        ratingsRepository: RatingsRepository = this.ratingsRepository,
        lifecycle: LifecycleRegistry = this.lifecycle,
        shouldPromptForRatingInteractor: ShouldPromptForRatingInteractor = shouldPromptForRatingInteractor(ratingsRepository),
    ): WatchDateSelectionPresenter = WatchDateSelectionPresenter(
        param = param,
        componentContext = DefaultComponentContext(
            lifecycle = lifecycle,
            stateKeeper = stateKeeper,
            instanceKeeper = instanceKeeper,
        ),
        observeEpisodeByIdInteractor = ObserveEpisodeByIdInteractor(episodeRepository),
        observeEpisodeRewatchesInteractor = ObserveEpisodeRewatchesInteractor(rewatchRepository),
        observableShowDetailsInteractor = ObservableShowDetailsInteractor(
            showDetailsRepository = showDetailsRepository,
            formatterUtil = FakeFormatterUtil(),
            dispatchers = AppCoroutineDispatchers(
                io = testDispatcher,
                computation = testDispatcher,
                databaseWrite = testDispatcher,
                databaseRead = testDispatcher,
                main = testDispatcher,
            ),
        ),
        getMarkCountInteractor = GetMarkCountInteractor(episodeRepository),
        episodeRepository = episodeRepository,
        markWatchedAtInteractor = MarkWatchedAtInteractor(
            episodeRepository = episodeRepository,
            rewatchRepository = rewatchRepository,
            watchAgainInteractor = WatchAgainInteractor(rewatchRepository),
            dateTimeProvider = dateTimeProvider,
            episodeMarkEvents = DefaultEpisodeMarkEvents(),
        ),
        shouldPromptForRatingInteractor = shouldPromptForRatingInteractor,
        dateTimeProvider = dateTimeProvider,
        navigator = navigator,
        localizer = localizer,
        errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
        logger = logger,
        appScopeLauncher = appScopeLauncher,
    )

    private fun shouldPromptForRatingInteractor(
        ratingsRepository: RatingsRepository = this.ratingsRepository,
    ) = ShouldPromptForRatingInteractor(
        datastoreRepository = datastoreRepository,
        subscriptionManager = FakeSubscriptionManager(),
        ratingsRepository = ratingsRepository,
    )

    private fun episodeParam(
        intent: WatchDateSelectionIntent = WatchDateSelectionIntent.MARK,
        seasonNumber: Long = 1L,
        episodeNumber: Long = 1L,
        markPrevious: Boolean = false,
    ) = WatchDateSelectionParam(
        target = WatchDateSelectionTarget.EPISODE,
        showId = SHOW_ID,
        episodeId = EPISODE_ID,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        markPrevious = markPrevious,
        intent = intent,
    )

    private fun seasonParam() = WatchDateSelectionParam(
        target = WatchDateSelectionTarget.SEASON,
        showId = SHOW_ID,
        seasonNumber = 1L,
    )

    private fun showParam() = WatchDateSelectionParam(
        target = WatchDateSelectionTarget.SHOW,
        showId = SHOW_ID,
    )

    private fun testEpisode(
        isWatched: Boolean = false,
        firstAired: Long? = AIR_DATE_MILLIS,
        watchedAt: Long? = null,
    ) = EpisodeById(
        episode_id = Id(EPISODE_ID),
        season_id = Id(10L),
        show_id = Id(SHOW_ID),
        episode_number = 1L,
        title = "The Pilot",
        overview = "A chemistry teacher begins cooking meth.",
        vote_count = 1000L,
        ratings = 9.5,
        image_url = "https://image.url/episode.jpg",
        runtime = RUNTIME_MINUTES,
        first_aired = firstAired,
        season_number = 1L,
        show_name = "Breaking Bad",
        is_watched = if (isWatched) 1L else 0L,
        watched_at = watchedAt,
    )

    private companion object {
        private const val NEXT_EPISODE_ID = 9_999L
        private const val SHOW_ID = 100L
        private const val EPISODE_ID = 1L
        private const val HOUR_MILLIS = 3_600_000L
        private const val RUNTIME_MINUTES = 45L
        private const val RUNTIME_MILLIS = RUNTIME_MINUTES * 60_000L
        private const val DAY_MILLIS = 86_400_000L
        private const val DAYS_JAN_TO_JUL = 181L
        private val NOW_MILLIS = Instant.parse("2026-08-15T10:00:00Z").toEpochMilliseconds()
        private val AIR_DATE_MILLIS = Instant.parse("2026-01-12T18:00:00Z").toEpochMilliseconds()
        private const val POSTER_URL = "https://image.url/poster.jpg"
        private val BERLIN = TimeZone.of("Europe/Berlin")
        private val PREVIOUS_WATCHED_AT_MILLIS = Instant.parse("2026-03-02T21:15:42.123Z").toEpochMilliseconds()
        private val OPTIONS_WITHOUT_SAME_TIME = listOf(
            WatchDateOption.JustNow,
            WatchDateOption.ReleaseDate,
            WatchDateOption.Unknown,
            WatchDateOption.Picked,
        )
    }
}
