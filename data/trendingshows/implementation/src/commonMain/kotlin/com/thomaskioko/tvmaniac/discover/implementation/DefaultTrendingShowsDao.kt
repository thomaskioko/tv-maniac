package com.thomaskioko.tvmaniac.discover.implementation

import androidx.paging.PagingSource
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.paging.QueryPagingSource
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.Trending_shows
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsDao
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultTrendingShowsDao(
    database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
    private val dispatchers: AppCoroutineDispatchers,
) : TrendingShowsDao {

    private val trendingShowsQueries = database.trendingShowsQueries

    override fun upsert(show: Trending_shows) {
        trendingShowsQueries.transaction {
            trendingShowsQueries.insert(
                showId = show.show_id,
                tmdbId = show.tmdb_id,
                page = show.page,
                position = show.position,
                name = show.name,
                poster_path = show.poster_path,
                overview = show.overview,
            )
        }
    }

    override fun getPagedTrendingShows(): PagingSource<Int, ShowEntity> =
        QueryPagingSource(
            countQuery = trendingShowsQueries.count(),
            transacter = trendingShowsQueries,
            context = dispatchers.io,
            queryProvider = { limit, offset ->
                trendingShowsQueries.pagedTrendingShows(
                    limit = limit,
                    offset = offset,
                ) { showId, tmdbId, page, title, imageUrl, inLib, year ->
                    ShowEntity(
                        showId = showId.id,
                        tmdbId = tmdbId.id,
                        page = page.id,
                        title = title,
                        posterPath = imageUrl,
                        inLibrary = inLib == 1L,
                        year = year,
                    )
                }
            },
        )

    override fun pageExists(page: Long): Boolean {
        return trendingShowsQueries.pageExists(Id(page)).executeAsOne()
    }

    override fun deleteTrendingShow(id: Long) {
        val showId = showIdResolver.showIdForTmdbId(id) ?: return
        trendingShowsQueries.delete(showId)
    }

    override fun deleteTrendingShows() {
        trendingShowsQueries.transaction { trendingShowsQueries.deleteAll() }
    }

    override fun observeTrendingShows(page: Long): Flow<List<ShowEntity>> =
        trendingShowsQueries
            .entriesInPage(Id(page)) { showId, tmdbId, pageId, name, posterPath, overview, inLibrary, ratings, backdropPath ->
                ShowEntity(
                    showId = showId.id,
                    tmdbId = tmdbId.id,
                    page = pageId.id,
                    title = name,
                    posterPath = posterPath,
                    overview = overview,
                    inLibrary = inLibrary == 1L,
                    voteAverage = ratings,
                    backdropPath = backdropPath,
                )
            }
            .asFlow()
            .mapToList(dispatchers.io)
}
