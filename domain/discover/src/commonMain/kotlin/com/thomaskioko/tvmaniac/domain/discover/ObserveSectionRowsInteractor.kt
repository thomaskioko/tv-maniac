package com.thomaskioko.tvmaniac.domain.discover

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsRepository
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsRepository
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsRepository
import com.thomaskioko.tvmaniac.domain.discover.model.SectionKind
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRow
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRowKey
import com.thomaskioko.tvmaniac.domain.genre.CURATED_GENRE_SLUGS
import com.thomaskioko.tvmaniac.genre.GenreRepository
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.topratedshows.data.api.TopRatedShowsRepository
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

@Inject
public class ObserveSectionRowsInteractor(
    private val trendingShowsRepository: TrendingShowsRepository,
    private val popularShowsRepository: PopularShowsRepository,
    private val topRatedShowsRepository: TopRatedShowsRepository,
    private val upcomingShowsRepository: UpcomingShowsRepository,
    private val genreRepository: GenreRepository,
    private val dateTimeProvider: DateTimeProvider,
) : SubjectInteractor<SectionKind, List<SectionRow>>() {

    override fun createObservable(params: SectionKind): Flow<List<SectionRow>> = when (params) {
        SectionKind.COMING_SOON -> observeMonthRows()
        else -> combine(
            observeAllShows(params),
            observeGenreRows(params.toGenreShowCategory()),
        ) { shows, genreRows ->
            listOf(SectionRow(key = SectionRowKey.All, shows = shows)) + genreRows
        }
    }

    private fun observeMonthRows(): Flow<List<SectionRow>> {
        val today = LocalDate.parse(dateTimeProvider.todayAsIsoDate())
        val firstMonth = LocalDate(today.year, today.month, 1)
        val rows = List(MONTH_COUNT) { index ->
            val isoMonth = firstMonth.plus(index, DateTimeUnit.MONTH).toString().substringBeforeLast('-')
            upcomingShowsRepository.observeUpcomingShows(UpcomingList.Month(isoMonth)).map { shows ->
                SectionRow(key = SectionRowKey.Month(isoMonth), shows = shows)
            }
        }
        return combine(rows) { it.toList() }
    }

    private fun observeAllShows(kind: SectionKind): Flow<List<ShowEntity>> = when (kind) {
        SectionKind.TRENDING -> trendingShowsRepository.observeTrendingShows()
        SectionKind.POPULAR -> popularShowsRepository.observePopularShows()
        SectionKind.TOP_RATED -> topRatedShowsRepository.observeTopRatedShows()
        SectionKind.COMING_SOON -> upcomingShowsRepository.observeUpcomingShows()
    }

    private fun observeGenreRows(category: GenreShowCategory): Flow<List<SectionRow>> =
        genreRepository.observeGenres()
            .map { genres -> genres.filter { it.slug in CURATED_GENRE_SLUGS }.sortedBy { it.name } }
            .distinctUntilChanged()
            .flatMapLatest { genres ->
                if (genres.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(genres.map { genreRepository.observeGenreShows(slug = it.slug, category = category) }) { showsByGenre ->
                        genres.mapIndexed { index, genre ->
                            SectionRow(
                                key = SectionRowKey.Genre(slug = genre.slug, name = genre.name),
                                shows = showsByGenre[index],
                            )
                        }
                    }
                }
            }

    private companion object {
        private const val MONTH_COUNT = 5
    }
}
