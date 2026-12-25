package com.thomaskioko.tvmaniac.domain.people

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.people.testing.FakePersonRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class FetchPersonInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
        main = testDispatcher,
    )
    private val personRepository = FakePersonRepository()
    private lateinit var interactor: FetchPersonInteractor

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        interactor = FetchPersonInteractor(
            personRepository = personRepository,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should fetch the person given an id and a refresh choice`() = runTest(testDispatcher) {
        interactor.executeSync(FetchPersonInteractor.Param(id = 15440L))
        interactor.executeSync(FetchPersonInteractor.Param(id = 1L, forceRefresh = true))

        personRepository.recordedFetches() shouldBe listOf(15440L to false, 1L to true)
    }

    @Test
    fun `should fail given the person cannot be fetched`() = runTest(testDispatcher) {
        personRepository.setFetchResult(Result.failure(IllegalStateException("no connection")))

        val error = shouldThrow<IllegalStateException> {
            interactor.executeSync(FetchPersonInteractor.Param(id = 15440L, forceRefresh = true))
        }

        error.message shouldBe "no connection"
    }
}
