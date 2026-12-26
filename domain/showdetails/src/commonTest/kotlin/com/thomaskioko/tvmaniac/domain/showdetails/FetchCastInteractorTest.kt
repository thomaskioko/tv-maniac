package com.thomaskioko.tvmaniac.domain.showdetails

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class FetchCastInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
        main = testDispatcher,
    )
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val castRepository = FakeCastRepository()
    private lateinit var interactor: FetchCastInteractor

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        interactor = FetchCastInteractor(
            showDetailsRepository = showDetailsRepository,
            castRepository = castRepository,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should complete given valid show id`() = runTest {
        interactor.executeSync(FetchCastInteractor.Param(id = 84958L))
    }

    @Test
    fun `should complete given force refresh`() = runTest {
        interactor.executeSync(FetchCastInteractor.Param(id = 84958L, forceRefresh = true))
    }

    @Test
    fun `should load the cast after the show is saved given the show is missing`() = runTest(testDispatcher) {
        showDetailsRepository.setShowStored(false)

        val fetch = launch { interactor.executeSync(FetchCastInteractor.Param(id = 84958L, forceRefresh = true)) }
        testScheduler.advanceUntilIdle()
        castRepository.fetchInvocations().shouldBeEmpty()

        showDetailsRepository.setShowStored(true)
        fetch.join()

        val invocation = castRepository.fetchInvocations().single()
        invocation.showId shouldBe 84958L
        invocation.forceRefresh shouldBe true
    }

    @Test
    fun `should not load the cast given a missing show fails to load`() = runTest(testDispatcher) {
        showDetailsRepository.setShowStored(false)
        showDetailsRepository.setFetchError(IllegalStateException("offline"))

        shouldThrow<IllegalStateException> {
            interactor.executeSync(FetchCastInteractor.Param(id = 84958L))
        }

        castRepository.fetchInvocations().shouldBeEmpty()
    }
}
