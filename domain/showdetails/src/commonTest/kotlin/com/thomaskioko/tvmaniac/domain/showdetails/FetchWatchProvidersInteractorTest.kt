package com.thomaskioko.tvmaniac.domain.showdetails

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.data.watchproviders.testing.FakeWatchProviderRepository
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

class FetchWatchProvidersInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
        main = testDispatcher,
    )
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val watchProviderRepository = FakeWatchProviderRepository()
    private lateinit var interactor: FetchWatchProvidersInteractor

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        interactor = FetchWatchProvidersInteractor(
            showDetailsRepository = showDetailsRepository,
            watchProviderRepository = watchProviderRepository,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should fetch watch providers given valid show id`() = runTest {
        interactor.executeSync(FetchWatchProvidersInteractor.Param(id = 84958L))
        watchProviderRepository.fetchInvocations().single().showId shouldBe 84958L
    }

    @Test
    fun `should propagate force refresh to repository`() = runTest {
        interactor.executeSync(FetchWatchProvidersInteractor.Param(id = 84958L, forceRefresh = true))
        watchProviderRepository.fetchInvocations().single().forceRefresh shouldBe true
    }

    @Test
    fun `should load the watch providers after the show is saved given the show is missing`() = runTest(testDispatcher) {
        showDetailsRepository.setShowStored(false)

        val fetch = launch { interactor.executeSync(FetchWatchProvidersInteractor.Param(id = 84958L, forceRefresh = true)) }
        testScheduler.advanceUntilIdle()
        watchProviderRepository.fetchInvocations().shouldBeEmpty()

        showDetailsRepository.setShowStored(true)
        fetch.join()

        val invocation = watchProviderRepository.fetchInvocations().single()
        invocation.showId shouldBe 84958L
        invocation.forceRefresh shouldBe true
    }

    @Test
    fun `should not load the watch providers given a missing show fails to load`() = runTest(testDispatcher) {
        showDetailsRepository.setShowStored(false)
        showDetailsRepository.setFetchError(IllegalStateException("offline"))

        shouldThrow<IllegalStateException> {
            interactor.executeSync(FetchWatchProvidersInteractor.Param(id = 84958L))
        }

        watchProviderRepository.fetchInvocations().shouldBeEmpty()
    }
}
