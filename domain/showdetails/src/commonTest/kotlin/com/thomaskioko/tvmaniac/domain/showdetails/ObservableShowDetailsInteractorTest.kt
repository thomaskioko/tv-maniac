package com.thomaskioko.tvmaniac.domain.showdetails

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TvshowDetails
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ObservableShowDetailsInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val interactor = ObservableShowDetailsInteractor(
        showDetailsRepository = showDetailsRepository,
        formatterUtil = FakeFormatterUtil(),
        dispatchers = AppCoroutineDispatchers(
            io = testDispatcher,
            computation = testDispatcher,
            databaseWrite = testDispatcher,
            databaseRead = testDispatcher,
            main = testDispatcher,
        ),
    )

    @Test
    fun `should emit the logo and textless poster given a show with checked artwork`() = runTest(testDispatcher) {
        showDetailsRepository.setShowDetailsResult(
            storedShow(logoPath = "/logo.png", textlessPosterPath = "/textless.jpg", artworkChecked = 1L),
        )
        interactor(TMDB_ID)

        interactor.flow.test {
            val details = awaitItem()
            details.logoImageUrl shouldBe "/logo.png"
            details.textlessPosterImageUrl shouldBe "/textless.jpg"
            details.isArtworkChecked shouldBe true
        }
    }

    @Test
    fun `should emit unchecked artwork given a show that was not asked for its artwork`() = runTest(testDispatcher) {
        showDetailsRepository.setShowDetailsResult(storedShow(logoPath = null, textlessPosterPath = null, artworkChecked = 0L))
        interactor(TMDB_ID)

        interactor.flow.test {
            val details = awaitItem()
            details.logoImageUrl shouldBe null
            details.textlessPosterImageUrl shouldBe null
            details.isArtworkChecked shouldBe false
        }
    }

    private fun storedShow(logoPath: String?, textlessPosterPath: String?, artworkChecked: Long) = TvshowDetails(
        trakt_id = 1001L,
        tmdb_id = Id(TMDB_ID),
        name = "Show",
        overview = "",
        language = null,
        year = null,
        ratings = 8.0,
        status = null,
        vote_count = 1L,
        poster_path = null,
        backdrop_path = null,
        logo_path = logoPath,
        textless_poster_path = textlessPosterPath,
        artwork_checked = artworkChecked,
        genres = null,
        season_numbers = null,
        in_library = 0L,
    )

    private companion object {
        private const val TMDB_ID = 9001L
    }
}
