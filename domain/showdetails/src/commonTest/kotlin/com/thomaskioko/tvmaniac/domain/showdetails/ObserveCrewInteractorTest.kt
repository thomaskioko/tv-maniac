package com.thomaskioko.tvmaniac.domain.showdetails

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.db.CastId
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowCrew
import com.thomaskioko.tvmaniac.domain.showdetails.model.CrewMember
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ObserveCrewInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val castRepository = FakeCastRepository()
    private val interactor = ObserveCrewInteractor(
        castRepository = castRepository,
        dispatchers = AppCoroutineDispatchers(
            io = testDispatcher,
            computation = testDispatcher,
            databaseWrite = testDispatcher,
            databaseRead = testDispatcher,
            main = testDispatcher,
        ),
    )

    @Test
    fun `should emit every crew member in the stored order given show crew data`() = runTest(testDispatcher) {
        castRepository.setShowCrew(
            listOf(
                ShowCrew(
                    person_id = Id<CastId>(2L),
                    department = "Writing",
                    name = "Test Writer",
                    job = "Writer",
                    profile_path = null,
                    episode_count = 3L,
                ),
                ShowCrew(
                    person_id = Id<CastId>(1L),
                    department = "Directing",
                    name = "Test Director",
                    job = "Director",
                    profile_path = "/path.jpg",
                    episode_count = 12L,
                ),
            ),
        )
        interactor(84958L)

        interactor.flow.test {
            awaitItem() shouldBe listOf(
                CrewMember(id = 2L, name = "Test Writer", profileUrl = null, job = "Writer", department = "Writing"),
                CrewMember(id = 1L, name = "Test Director", profileUrl = "/path.jpg", job = "Director", department = "Directing"),
            )
        }
    }

    @Test
    fun `should emit empty list given no crew data`() = runTest(testDispatcher) {
        interactor(84958L)

        interactor.flow.test {
            awaitItem() shouldBe emptyList()
        }
    }
}
