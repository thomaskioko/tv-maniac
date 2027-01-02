package com.thomaskioko.tvmaniac.domain.discover

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsRepository
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsRepository
import com.thomaskioko.tvmaniac.domain.discover.model.SectionKind
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRow
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRowKey
import com.thomaskioko.tvmaniac.domain.genre.CURATED_GENRE_SLUGS
import com.thomaskioko.tvmaniac.genre.GenreRepository
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.topratedshows.data.api.TopRatedShowsRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Inject
public class ObserveSectionRowsInteractor(
    private val trendingShowsRepository: TrendingShowsRepository,
    private val popularShowsRepository: PopularShowsRepository,
    private val topRatedShowsRepository: TopRatedShowsRepository,
    private val genreRepository: GenreRepository,
) : SubjectInteractor<SectionKind, List<SectionRow>>() {

    override fun createObservable(params: SectionKind): Flow<List<SectionRow>> = combine(
        observeAllShows(params),
        observeGenreRows(params.toGenreShowCategory()),
    ) { shows, genreRows ->
        listOf(SectionRow(key = SectionRowKey.All, shows = shows)) + genreRows
    }

    private fun observeAllShows(kind: SectionKind): Flow<List<ShowEntity>> = when (kind) {
        SectionKind.TRENDING -> trendingShowsRepository.observeTrendingShows()
        SectionKind.POPULAR -> popularShowsRepository.observePopularShows()
        SectionKind.TOP_RATED -> topRatedShowsRepository.observeTopRatedShows()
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
}
