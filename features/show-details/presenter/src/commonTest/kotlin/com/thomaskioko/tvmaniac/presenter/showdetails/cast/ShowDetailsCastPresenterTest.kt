package com.thomaskioko.tvmaniac.presenter.showdetails.cast

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowCast
import com.thomaskioko.tvmaniac.domain.showdetails.FetchCastInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCastInteractor
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastModel
import com.thomaskioko.tvmaniac.presenter.showdetails.showCast
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class ShowDetailsCastPresenterTest : BaseLocalizerTest() {

    private val localizer = FakeLocalizer()
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val castRepository = FakeCastRepository()
    private val accountManager = FakeAccountManager()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should map cast to state given cast is available`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            castRepository.setShowCast(showCast)

            var state = awaitItem()
            while (state.castsList.isEmpty()) {
                state = awaitItem()
            }

            state.castsList shouldBe listOf(
                CastModel(
                    id = 1L,
                    name = "Tom Hiddleston",
                    profileUrl = "/profile.jpg",
                    characterName = "Loki",
                ),
            )
            state.isRefreshing shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should retain cast given auth state changes to logged in`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            castRepository.setShowCast(showCast)

            var state = awaitItem()
            while (state.castsList.isEmpty()) {
                state = awaitItem()
            }

            accountManager.setActiveProvider(SyncProviderSource.TRAKT)
            testDispatcher.scheduler.advanceUntilIdle()

            val settled = expectMostRecentItem()
            settled.castsList.size shouldBe 1
            settled.isRefreshing shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show the episode count given a cast member with several episodes`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = 30)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.single().episodeCount shouldBe
                localizer.getPlural(PluralsResourceKey.EpisodeCount, 30)
        }
    }

    @Test
    fun `should show the singular episode count given a cast member with one episode`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = 1)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.single().episodeCount shouldBe
                localizer.getPlural(PluralsResourceKey.EpisodeCount, 1)
        }
    }

    @Test
    fun `should show no episode count given no stored count`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = null)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.single().episodeCount.shouldBeNull()
        }
    }

    @Test
    fun `should show no episode count given a stored count of zero`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(castMember(id = 1, episodeCount = 0)))

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.single().episodeCount.shouldBeNull()
        }
    }

    @Test
    fun `should keep only the first twenty cast members given a larger cast`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast((1L..25L).map { id -> castMember(id = id, episodeCount = id) })

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.map { it.id } shouldBe (1L..20L).toList()
        }
    }

    @Test
    fun `should keep the stored cast order given members out of id order`() = runTest {
        val presenter = buildPresenter()
        castRepository.setShowCast(listOf(3L, 1L, 2L).map { id -> castMember(id = id, episodeCount = id) })

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().castsList.map { it.id } shouldBe listOf(3L, 1L, 2L)
        }
    }

    private fun castMember(id: Long, episodeCount: Long?): ShowCast =
        showCast.first().copy(cast_id = Id(id), episode_count = episodeCount)

    private fun buildPresenter(forceRefresh: Boolean = false): ShowDetailsCastPresenter =
        ShowDetailsCastPresenter(
            componentContext = DefaultComponentContext(lifecycle = LifecycleRegistry()),
            showId = SHOW_ID,
            forceRefresh = forceRefresh,
            observeCastInteractor = ObserveCastInteractor(
                castRepository = castRepository,
                dispatchers = dispatchers,
            ),
            fetchCastInteractor = FetchCastInteractor(
                castRepository = castRepository,
                dispatchers = dispatchers,
            ),
            accountManager = accountManager,
            localizer = localizer,
            errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
            logger = FakeLogger(),
        )

    private companion object {
        private const val SHOW_ID = 84958L
    }
}
