package com.thomaskioko.tvmaniac.domain.showdetails

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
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
    fun `should load the show before its cast`() = runTest {
        interactor.executeSync(FetchCastInteractor.Param(id = 84958L))

        showDetailsRepository.fetchInvocations().single().id shouldBe 84958L
        castRepository.getFetchedShowIds() shouldBe listOf(84958L)
    }

    @Test
    fun `should not load the cast given the show fails to load`() = runTest {
        showDetailsRepository.setFetchError(IllegalStateException("offline"))

        shouldThrow<IllegalStateException> {
            interactor.executeSync(FetchCastInteractor.Param(id = 84958L))
        }

        castRepository.getFetchedShowIds().shouldBeEmpty()
    }

    @Test
    fun `should not force the show to reload given force refresh`() = runTest {
        interactor.executeSync(FetchCastInteractor.Param(id = 84958L, forceRefresh = true))

        showDetailsRepository.fetchInvocations().single().forceRefresh shouldBe false
    }
}
