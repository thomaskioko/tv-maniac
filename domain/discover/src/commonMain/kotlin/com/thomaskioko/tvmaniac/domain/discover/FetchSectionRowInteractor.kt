package com.thomaskioko.tvmaniac.domain.discover

import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsRepository
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsRepository
import com.thomaskioko.tvmaniac.domain.discover.model.SectionKind
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRowKey
import com.thomaskioko.tvmaniac.genre.GenreRepository
import com.thomaskioko.tvmaniac.topratedshows.data.api.TopRatedShowsRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.withContext

@Inject
public class FetchSectionRowInteractor(
    private val trendingShowsRepository: TrendingShowsRepository,
    private val popularShowsRepository: PopularShowsRepository,
    private val topRatedShowsRepository: TopRatedShowsRepository,
    private val genreRepository: GenreRepository,
    private val dispatchers: AppCoroutineDispatchers,
) : Interactor<FetchSectionRowInteractor.Params>() {

    override suspend fun doWork(params: Params) {
        withContext(dispatchers.io) {
            when (val key = params.key) {
                SectionRowKey.All -> fetchAllShows(params.kind, params.forceRefresh)
                is SectionRowKey.Genre -> genreRepository.fetchGenreShows(
                    slug = key.slug,
                    category = params.kind.toGenreShowCategory(),
                    forceRefresh = params.forceRefresh,
                )
            }
        }
    }

    private suspend fun fetchAllShows(kind: SectionKind, forceRefresh: Boolean) {
        when (kind) {
            SectionKind.TRENDING -> trendingShowsRepository.fetchTrendingShows(forceRefresh)
            SectionKind.POPULAR -> popularShowsRepository.fetchPopularShows(forceRefresh)
            SectionKind.TOP_RATED -> topRatedShowsRepository.fetchTopRatedShows(forceRefresh)
        }
    }

    public data class Params(
        val kind: SectionKind,
        val key: SectionRowKey,
        val forceRefresh: Boolean = false,
    )
}
