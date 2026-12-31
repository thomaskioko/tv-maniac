package com.thomaskioko.tvmaniac.continuewatching.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.EpisodeBadge
import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.upnext.api.model.NextEpisodeWithShow
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchlistprefs.api.model.WatchlistSortOption
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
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

class ContinueWatchingPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val factory = FakeContinueWatchingPresenterBuilder()

    private lateinit var presenter: ContinueWatchingPresenter

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)

        lifecycle.resume()
        presenter = factory.create(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should open the rating sheet given quick rate is on and an episode is marked watched`() = runTest {
        val navigator = FakeNavigator()
        factory.datastoreRepository.saveQuickRateEnabled(true)
        val presenter = showOnScreen(navigator)

        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 3L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
        route.param.id shouldBe 2L
    }

    @Test
    fun `should open the watch date sheet given the check button is long pressed`() = runTest {
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)

        presenter.dispatch(
            MarkUpNextEpisodeWatchedLongPressed(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 3L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
        route.param.showId shouldBe 1L
        route.param.episodeId shouldBe 2L
        route.param.seasonNumber shouldBe 1L
        route.param.episodeNumber shouldBe 3L
    }

    @Test
    fun `should not open the rating sheet given quick rate is off`() = runTest {
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)

        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 3L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        factory.episodeRepository.lastMarkEpisodeWatchedCall.shouldNotBeNull()
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should mark the episode given a tap while custom watch date is off`() = runTest {
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)

        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 3L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        factory.episodeRepository.lastMarkEpisodeWatchedCall?.episodeId shouldBe 2L
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should open the date sheet given a tap while custom watch date is on`() = runTest {
        factory.datastoreRepository.saveCustomWatchDateEnabled(true)
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)

        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 3L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
        route.param.episodeId shouldBe 2L
        factory.episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should do nothing given a tap and a hold on an episode that left the list`() = runTest {
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)

        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 99L, seasonNumber = 1L, episodeNumber = 4L),
        )
        presenter.dispatch(
            MarkUpNextEpisodeWatchedLongPressed(showId = 1L, episodeId = 99L, seasonNumber = 1L, episodeNumber = 4L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        factory.episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should open the date sheet given a tap on a stale episode while custom watch date is on`() = runTest {
        factory.datastoreRepository.saveCustomWatchDateEnabled(true)
        factory.dateTimeProvider.setCurrentTimeMillis(LocalDate(2023, 11, 14).toEpochMillis())
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator, lastWatchedAt = LocalDate(2023, 10, 28).toEpochMillis())
        presenter.state.value.staleEpisodes.size shouldBe 1

        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 3L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
    }

    @Test
    fun `should clear the mark watched error given the message is shown`() = runTest {
        factory.episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("upload failed") }
        val presenter = showOnScreen(FakeNavigator())

        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 3L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val message = presenter.state.value.message.shouldNotBeNull()
        message.message shouldBe "upload failed"

        presenter.dispatch(ContinueWatchingMessageShown(id = message.id))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.message.shouldBeNull()
    }

    @Test
    fun `should open the episode given an episode row is clicked`() = runTest {
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)

        presenter.dispatch(ContinueWatchingEpisodeClicked(episodeId = 2L))

        navigator.lastNavigatedRoute shouldBe EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = 2L))
    }

    @Test
    fun `should open the show given the show title is clicked`() = runTest {
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)

        presenter.dispatch(ShowTitleClicked(showId = 1L))

        navigator.lastNavigatedRoute shouldBe ShowDetailsRoute(ShowDetailsParam(showId = 1L))
    }

    @Test
    fun `should emit initial state on init`() = runTest(factory.testDispatcher) {
        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()
        }
    }

    @Test
    fun `should show loading until content is available`() = runTest {
        presenter.state.test {
            awaitItem().showLoading shouldBe true

            factory.upNextRepository.setNextEpisodesForWatchlist(
                listOf(createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 101L)),
            )

            val loaded = awaitItem()
            loaded.isEmpty shouldBe false
            loaded.showLoading shouldBe false
        }
    }

    @Test
    fun `should show empty state instead of loading given a search query is active`() = runTest {
        presenter.state.test {
            awaitItem().showLoading shouldBe true

            presenter.onQueryChanged("Zzzzz")

            val searching = awaitItem()
            searching.query shouldBe "Zzzzz"
            searching.isEmpty shouldBe true
            searching.showLoading shouldBe false
        }
    }

    @Test
    fun `should show refresh indicator given syncing but content already present`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.upNextRepository.setNextEpisodesForWatchlist(
                listOf(createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 101L)),
            )

            val loaded = awaitItem()
            loaded.isEmpty shouldBe false
            loaded.showRefreshIndicator shouldBe false

            factory.syncObserver.setSyncing(true)

            val syncing = awaitItem()
            syncing.isSyncing shouldBe true
            syncing.showLoading shouldBe false
            syncing.showRefreshIndicator shouldBe true
        }
    }

    @Test
    fun `should show the refresh indicator on the My Shows page given syncing with episodes already shown`() = runTest {
        factory.upNextRepository.setNextEpisodesForWatchlist(
            listOf(createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 101L)),
        )

        presenter.showRefreshIndicator.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem() shouldBe false

            factory.syncObserver.setSyncing(true)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem() shouldBe true
        }
    }

    @Test
    fun `should emit ContinueWatchingState with content on success`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.upNextRepository.setNextEpisodesForWatchlist(cachedNextEpisodes)

            val state = awaitItem()
            state.query shouldBe ""
            state.listStyle shouldBe ContinueWatchingListStyle.Grid
            state.watchNextItems shouldBe expectedUiResult(cachedNextEpisodes)

            factory.upNextRepository.setNextEpisodesForWatchlist(updatedNextEpisodes)

            val secondUpdate = awaitItem()
            secondUpdate.watchNextItems shouldBe expectedUiResult()
        }
    }

    @Test
    fun `should update query when onQueryChanged is called`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.upNextRepository.setNextEpisodesForWatchlist(cachedNextEpisodes)

            val initialState = awaitItem()
            initialState.query shouldBe ""

            presenter.onQueryChanged("test query")

            val updatedState = awaitItem()
            updatedState.query shouldBe "test query"
        }
    }

    @Test
    fun `should emit watchNextEpisodes when episodes are available`() = runTest {
        val nextEpisodes = listOf(
            createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 101L),
            createNextEpisodeWithShow(showId = 2L, showName = "Wednesday", episodeId = 201L),
        )

        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.upNextRepository.setNextEpisodesForWatchlist(nextEpisodes)

            val state = awaitItem()
            state.watchNextEpisodes.size shouldBe 2
            state.watchNextEpisodes[0].showName shouldBe "Loki"
            state.watchNextEpisodes[1].showName shouldBe "Wednesday"
        }
    }

    @Test
    fun `should sort the episodes like the shows given each sort order`() = runTest {
        val expectedTitles = mapOf(
            WatchlistSortOption.ADDED_DESC to listOf("Beta", "alpha", "Gamma"),
            WatchlistSortOption.ADDED_ASC to listOf("Gamma", "alpha", "Beta"),
            WatchlistSortOption.RELEASED_DESC to listOf("alpha", "Gamma", "Beta"),
            WatchlistSortOption.RELEASED_ASC to listOf("Beta", "Gamma", "alpha"),
            WatchlistSortOption.TITLE_ASC to listOf("alpha", "Beta", "Gamma"),
            WatchlistSortOption.TITLE_DESC to listOf("Gamma", "Beta", "alpha"),
        )
        val now = LocalDate(2100, 1, 1).toEpochMillis()
        fun episodes(firstShowId: Long, watchedAt: Long) = listOf(
            createNextEpisodeWithShow(
                showId = firstShowId,
                showName = "Gamma",
                episodeId = firstShowId,
                lastWatchedAt = watchedAt,
                showYear = "2010",
            ),
            createNextEpisodeWithShow(
                showId = firstShowId + 1,
                showName = "Beta",
                episodeId = firstShowId + 1,
                lastWatchedAt = watchedAt + 2,
                showYear = "2000",
            ),
            createNextEpisodeWithShow(
                showId = firstShowId + 2,
                showName = "alpha",
                episodeId = firstShowId + 2,
                lastWatchedAt = watchedAt + 1,
                showYear = "2020",
            ),
        )

        presenter.state.test {
            factory.upNextRepository.setNextEpisodesForWatchlist(
                episodes(firstShowId = 1L, watchedAt = now) + episodes(firstShowId = 4L, watchedAt = 1L),
            )

            expectedTitles.forEach { (sortOption, titles) ->
                factory.repository.setSortOption(sortOption)
                testDispatcher.scheduler.advanceUntilIdle()
                val state = expectMostRecentItem()
                withClue(sortOption) {
                    state.watchNextEpisodes.map { it.showName } shouldBe titles
                    state.staleEpisodes.map { it.showName } shouldBe titles
                    state.watchNextItems.map { it.title } shouldBe titles
                    state.staleItems.map { it.title } shouldBe titles
                }
            }
        }
    }

    @Test
    fun `should carry the watched and total counts given an episode is available`() = runTest {
        val episode = createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 101L)
            .copy(watchedCount = 4L, totalCount = 10L)

        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.upNextRepository.setNextEpisodesForWatchlist(listOf(episode))

            val item = awaitItem().watchNextEpisodes.single()
            item.watchedCount shouldBe 4L
            item.totalCount shouldBe 10L
        }
    }

    @Test
    fun `should filter watchNextEpisodes by show name when query is active`() = runTest {
        val nextEpisodes = listOf(
            createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 101L),
            createNextEpisodeWithShow(showId = 2L, showName = "Wednesday", episodeId = 201L),
        )

        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.upNextRepository.setNextEpisodesForWatchlist(nextEpisodes)
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.onQueryChanged("Loki")
            testDispatcher.scheduler.advanceUntilIdle()

            val filteredState = expectMostRecentItem()
            filteredState.query shouldBe "Loki"
            filteredState.watchNextEpisodes.size shouldBe 1
            filteredState.watchNextEpisodes[0].showName shouldBe "Loki"
        }
    }

    @Test
    fun `should show PREMIERE badge for episode 1`() = runTest {
        val currentTime = LocalDate(2024, 11, 14).toEpochMillis()
        factory.dateTimeProvider.setCurrentTimeMillis(currentTime)

        val premiereEpisode = createNextEpisodeWithShow(
            showId = 1L,
            showName = "Loki",
            episodeId = 101L,
            episodeNumber = 1L,
            seasonNumber = 2L,
            firstAired = currentTime,
        )

        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.upNextRepository.setNextEpisodesForWatchlist(listOf(premiereEpisode))

            val state = awaitItem()
            state.watchNextEpisodes.size shouldBe 1
            state.watchNextEpisodes[0].badge shouldBe EpisodeBadge.PREMIERE
        }
    }

    @Test
    fun `should group episodes into stale section when last watched over 16 days ago`() = runTest {
        val currentTime = LocalDate(2023, 11, 14).toEpochMillis()
        val seventeenDaysAgo = LocalDate(2023, 10, 28).toEpochMillis()
        val oneDayAgo = LocalDate(2023, 11, 13).toEpochMillis()

        factory.dateTimeProvider.setCurrentTimeMillis(currentTime)

        val staleEpisode = createNextEpisodeWithShow(
            showId = 1L,
            showName = "Stale Show",
            episodeId = 101L,
            lastWatchedAt = seventeenDaysAgo,
        )
        val activeEpisode = createNextEpisodeWithShow(
            showId = 2L,
            showName = "Active Show",
            episodeId = 201L,
            lastWatchedAt = oneDayAgo,
        )

        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.upNextRepository.setNextEpisodesForWatchlist(
                listOf(
                    staleEpisode,
                    activeEpisode,
                ),
            )

            val state = awaitItem()
            state.watchNextEpisodes.size shouldBe 1
            state.watchNextEpisodes[0].showName shouldBe "Active Show"
            state.staleEpisodes.size shouldBe 1
            state.staleEpisodes[0].showName shouldBe "Stale Show"
        }
    }

    @Test
    fun `should emit the free fallback layout when list view types access is revoked`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe ContinueWatchingState()

            factory.repository.setListStyle(ListStyle.COMPACT)
            awaitItem().listStyle shouldBe ContinueWatchingListStyle.Compact

            factory.subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, false)
            awaitItem().listStyle shouldBe ContinueWatchingListStyle.List

            factory.subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, true)
            awaitItem().listStyle shouldBe ContinueWatchingListStyle.Compact
        }
    }

    @Test
    fun `should give each row its menu items given an up next episode`() = runTest {
        val presenter = showOnScreen(FakeNavigator())

        val row = (presenter.state.value.watchNextEpisodes + presenter.state.value.staleEpisodes).single()

        row.menuItems.map { it.item }.shouldContainExactly(
            EpisodeMenuItem.MarkWatched,
            EpisodeMenuItem.MarkUpToHere,
            EpisodeMenuItem.MarkSeason,
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.OpenSeason,
            EpisodeMenuItem.Rate,
            EpisodeMenuItem.StopTracking,
        )
    }

    @Test
    fun `should ask to confirm the episode of the row given mark season watched is chosen`() = runTest {
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)

        presenter.dispatch(ContinueWatchingAction.EpisodeMenuItemClicked(episodeId = 2L, item = EpisodeMenuItem.MarkSeason))

        navigator.activatedOverlays.shouldContainExactly(
            MarkConfirmationRoute(
                MarkConfirmationParam(
                    kind = MarkConfirmationKind.SEASON,
                    showId = 1,
                    episodeId = 2,
                    seasonNumber = 1,
                    episodeNumber = 2,
                ),
            ),
        )
    }

    @Test
    fun `should keep the marked row with a watched label given an episode is marked`() = runTest {
        val presenter = showOnScreen(FakeNavigator())
        factory.episodeRepository.setMarkEpisodeWatchedBehavior { showNextEpisode() }

        tapCheck(presenter)

        val marked = presenter.state.value.rows().single()
        marked.episodeId shouldBe 2L
        marked.watchedLabel shouldBe "Watched S01E02 · Episode Title"
        marked.menuItems.shouldBeEmpty()
        presenter.state.value.updatingEpisodeIds.shouldBeEmpty()

        testDispatcher.scheduler.advanceTimeBy(800)
        testDispatcher.scheduler.runCurrent()

        val next = presenter.state.value.rows().single()
        next.episodeId shouldBe 3L
        next.watchedLabel.shouldBeNull()
    }

    @Test
    fun `should mark one episode given the check button is tapped twice in a row`() = runTest {
        var saves = 0
        val navigator = FakeNavigator()
        val presenter = showOnScreen(navigator)
        factory.episodeRepository.setMarkEpisodeWatchedBehavior {
            saves++
            showNextEpisode()
        }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(150)
        tapCheck(presenter)
        presenter.dispatch(
            MarkUpNextEpisodeWatchedLongPressed(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 2L),
        )
        presenter.dispatch(ContinueWatchingAction.EpisodeMenuItemClicked(episodeId = 2L, item = EpisodeMenuItem.MarkSeason))
        testDispatcher.scheduler.runCurrent()

        saves shouldBe 1
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should keep the watched label until the save ends given a save longer than the wait`() = runTest {
        val save = CompletableDeferred<Unit>()
        val presenter = showOnScreen(FakeNavigator())
        factory.episodeRepository.setMarkEpisodeWatchedBehavior {
            save.await()
            showNextEpisode()
        }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(10_000)

        presenter.state.value.watchNextEpisodes.single().watchedLabel.shouldNotBeNull()

        save.complete(Unit)
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.watchNextEpisodes.single().watchedLabel.shouldBeNull()
    }

    @Test
    fun `should show the search result at once given a row is waiting`() = runTest {
        val presenter = showOnScreen(FakeNavigator())
        factory.episodeRepository.setMarkEpisodeWatchedBehavior { showNextEpisode() }
        tapCheck(presenter)

        presenter.onQueryChanged("Loki")
        testDispatcher.scheduler.runCurrent()

        val row = presenter.state.value.rows().single()
        row.episodeId shouldBe 3L
        row.watchedLabel.shouldBeNull()
    }

    @Test
    fun `should show only the search result given a search during the save`() = runTest {
        factory.upNextRepository.setNextEpisodesForWatchlist(
            listOf(
                createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 2L),
                createNextEpisodeWithShow(showId = 2L, showName = "Andor", episodeId = 20L),
            ),
        )
        factory.episodeRepository.setMarkEpisodeWatchedBehavior { awaitCancellation() }
        val presenter = factory.create(componentContext = DefaultComponentContext(lifecycle = lifecycle))
        testDispatcher.scheduler.advanceUntilIdle()
        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 2L),
        )
        testDispatcher.scheduler.runCurrent()

        presenter.onQueryChanged("Andor")
        testDispatcher.scheduler.runCurrent()
        presenter.state.value.rows().map { it.episodeId }.shouldContainExactly(20L)

        presenter.onQueryChanged("")
        testDispatcher.scheduler.runCurrent()
        presenter.state.value.rows().map { it.episodeId to (it.watchedLabel != null) }
            .shouldContainExactlyInAnyOrder(2L to true, 20L to false)
    }

    @Test
    fun `should sort the waiting rows at once given the sort order changes`() = runTest {
        factory.upNextRepository.setNextEpisodesForWatchlist(
            listOf(
                createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 2L),
                createNextEpisodeWithShow(showId = 2L, showName = "Andor", episodeId = 20L),
            ),
        )
        factory.repository.setSortOption(WatchlistSortOption.TITLE_DESC)
        val presenter = factory.create(componentContext = DefaultComponentContext(lifecycle = lifecycle))
        testDispatcher.scheduler.advanceUntilIdle()
        presenter.dispatch(
            MarkUpNextEpisodeWatched(showId = 1L, episodeId = 2L, seasonNumber = 1L, episodeNumber = 2L),
        )
        testDispatcher.scheduler.runCurrent()

        factory.repository.setSortOption(WatchlistSortOption.TITLE_ASC)
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.rows().map { it.episodeId to (it.watchedLabel != null) }
            .shouldContainExactly(20L to false, 2L to true)
    }

    @Test
    fun `should keep the watched label until the list drops the episode given the list arrives after a slow save`() = runTest {
        val save = CompletableDeferred<Unit>()
        val presenter = showOnScreen(FakeNavigator())
        factory.episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(1_000)
        save.complete(Unit)
        testDispatcher.scheduler.advanceTimeBy(9_000)
        presenter.state.value.rows().single().watchedLabel.shouldNotBeNull()

        showNextEpisode()
        testDispatcher.scheduler.runCurrent()
        presenter.state.value.rows().single().episodeId shouldBe 3L
        presenter.state.value.rows().single().watchedLabel.shouldBeNull()
    }

    @Test
    fun `should show the next episode after 800 milliseconds given the rating check has not ended`() = runTest {
        factory.datastoreRepository.saveQuickRateEnabled(true)
        factory.subscriptionManager.setAccessUnknown(SubscriptionFeature.QuickRate)
        val presenter = showOnScreen(FakeNavigator())
        factory.episodeRepository.setMarkEpisodeWatchedBehavior { showNextEpisode() }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(800)
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.updatingEpisodeIds shouldBe setOf(2L)
        presenter.state.value.rows().single().episodeId shouldBe 3L
    }

    private fun ContinueWatchingState.rows() = watchNextEpisodes + staleEpisodes

    private fun showNextEpisode() {
        factory.upNextRepository.setNextEpisodesForWatchlist(
            listOf(createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 3L, episodeNumber = 3L)),
        )
    }

    private fun tapCheck(presenter: ContinueWatchingPresenter) {
        val row = presenter.state.value.rows().single()
        presenter.dispatch(
            MarkUpNextEpisodeWatched(
                showId = row.showId,
                episodeId = row.episodeId,
                seasonNumber = row.seasonNumber,
                episodeNumber = row.episodeNumber,
            ),
        )
        testDispatcher.scheduler.runCurrent()
    }

    private fun showOnScreen(navigator: FakeNavigator, lastWatchedAt: Long? = null): ContinueWatchingPresenter {
        factory.upNextRepository.setNextEpisodesForWatchlist(
            listOf(createNextEpisodeWithShow(showId = 1L, showName = "Loki", episodeId = 2L, lastWatchedAt = lastWatchedAt)),
        )
        val presenter = factory.create(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            navigator = navigator,
        )
        testDispatcher.scheduler.advanceUntilIdle()
        return presenter
    }

    private fun createNextEpisodeWithShow(
        showId: Long,
        showName: String,
        episodeId: Long,
        episodeNumber: Long = 2L,
        seasonNumber: Long = 1L,
        lastWatchedAt: Long? = null,
        firstAired: Long? = LocalDate(2021, 6, 9).toEpochMillis(),
        showYear: String = "2024",
    ) = NextEpisodeWithShow(
        showId = showId,
        showName = showName,
        showPoster = "/poster.jpg",
        showStatus = "Ended",
        showYear = showYear,
        episodeId = episodeId,
        episodeName = "Episode Title",
        seasonId = seasonNumber,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        runtime = 45L,
        stillPath = "/still.jpg",
        overview = "Episode overview",
        firstAired = firstAired,
        lastWatchedAt = lastWatchedAt,
        seasonCount = 2,
        episodeCount = 12,
        watchedCount = 0,
        totalCount = 10,
    )
}
