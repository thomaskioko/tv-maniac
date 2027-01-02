package com.thomaskioko.tvmaniac.domain.discover

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.data.popularshows.testing.FakePopularShowsRepository
import com.thomaskioko.tvmaniac.data.topratedshows.testing.FakeTopRatedShowsRepository
import com.thomaskioko.tvmaniac.data.trendingshows.testing.FakeTrendingShowsRepository
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.testing.FakeUpcomingShowsRepository
import com.thomaskioko.tvmaniac.domain.discover.model.SectionKind
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRow
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRowKey
import com.thomaskioko.tvmaniac.genre.FakeGenreRepository
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.genre.model.TraktGenreEntity
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

internal class ObserveSectionRowsInteractorTest {

    private val trendingRepository = FakeTrendingShowsRepository()
    private val popularRepository = FakePopularShowsRepository()
    private val topRatedRepository = FakeTopRatedShowsRepository()
    private val upcomingRepository = FakeUpcomingShowsRepository()
    private val genreRepository = FakeGenreRepository()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val interactor = ObserveSectionRowsInteractor(
        trendingShowsRepository = trendingRepository,
        popularShowsRepository = popularRepository,
        topRatedShowsRepository = topRatedRepository,
        upcomingShowsRepository = upcomingRepository,
        genreRepository = genreRepository,
        dateTimeProvider = dateTimeProvider,
    )

    @Test
    fun `should put All first and then the chosen genres in alphabetical order given the names are stored in another order`() = runTest {
        trendingRepository.setTrendingShows(listOf(show(1L)))
        genreRepository.setGenres(
            listOf(
                TraktGenreEntity(slug = "drama", name = "Drama"),
                TraktGenreEntity(slug = "game-show", name = "Game Show"),
                TraktGenreEntity(slug = "action", name = "Action"),
            ),
        )
        genreRepository.setGenreShows("drama", GenreShowCategory.TRENDING, listOf(show(2L)))

        rowsOf(SectionKind.TRENDING) shouldBe listOf(
            SectionRow(key = SectionRowKey.All, shows = listOf(show(1L))),
            SectionRow(key = SectionRowKey.Genre(slug = "action", name = "Action"), shows = emptyList()),
            SectionRow(key = SectionRowKey.Genre(slug = "drama", name = "Drama"), shows = listOf(show(2L))),
        )
    }

    @Test
    fun `should use the category of the section given Search saved another category`() = runTest {
        genreRepository.setGenreShowCategory(GenreShowCategory.MOST_WATCHED)
        genreRepository.setGenres(listOf(TraktGenreEntity(slug = "drama", name = "Drama")))
        genreRepository.setGenreShows("drama", GenreShowCategory.MOST_WATCHED, listOf(show(1L)))
        genreRepository.setGenreShows("drama", GenreShowCategory.POPULAR, listOf(show(2L)))
        genreRepository.setGenreShows("drama", GenreShowCategory.TOP_RATED, listOf(show(3L)))

        rowsOf(SectionKind.POPULAR).last().shows shouldBe listOf(show(2L))
        rowsOf(SectionKind.TOP_RATED).last().shows shouldBe listOf(show(3L))
    }

    @Test
    fun `should show only All given no genre names are stored`() = runTest {
        popularRepository.setPopularShows(listOf(show(4L)))

        rowsOf(SectionKind.POPULAR) shouldBe listOf(SectionRow(key = SectionRowKey.All, shows = listOf(show(4L))))
    }

    @Test
    fun `should give five months that go into the next year given a day in November`() = runTest {
        dateTimeProvider.setFakeToday(year = 2026, month = 11, day = 30)
        upcomingRepository.setUpcomingShows(listOf(show(1L)), UpcomingList.Month("2026-11"))
        upcomingRepository.setUpcomingShows(listOf(show(2L)), UpcomingList.Month("2027-03"))

        rowsOf(SectionKind.COMING_SOON) shouldBe listOf(
            SectionRow(key = SectionRowKey.Month("2026-11"), shows = listOf(show(1L))),
            SectionRow(key = SectionRowKey.Month("2026-12"), shows = emptyList()),
            SectionRow(key = SectionRowKey.Month("2027-01"), shows = emptyList()),
            SectionRow(key = SectionRowKey.Month("2027-02"), shows = emptyList()),
            SectionRow(key = SectionRowKey.Month("2027-03"), shows = listOf(show(2L))),
        )
    }

    private suspend fun TestScope.rowsOf(kind: SectionKind): List<SectionRow> {
        interactor(kind)
        var rows = emptyList<SectionRow>()
        interactor.flow.test {
            advanceUntilIdle()
            rows = expectMostRecentItem()
        }
        return rows
    }

    private fun show(id: Long) = ShowEntity(showId = id, tmdbId = id, title = "Show $id", posterPath = null, inLibrary = false)
}
