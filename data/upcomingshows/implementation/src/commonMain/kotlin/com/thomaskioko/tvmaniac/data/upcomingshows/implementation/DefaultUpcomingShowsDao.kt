package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import androidx.paging.PagingSource
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.paging.QueryPagingSource
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsDao
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.db.Upcoming_shows
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultUpcomingShowsDao(
    database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
    private val dispatchers: AppCoroutineDispatchers,
) : UpcomingShowsDao {
    private val upcomingShowsQueries = database.upcomingShowsQueries

    override fun upsert(show: Upcoming_shows) {
        upcomingShowsQueries.transaction {
            upcomingShowsQueries.insert(
                showId = show.show_id,
                tmdbId = show.tmdb_id,
                page = show.page,
                name = show.name,
                poster_path = show.poster_path,
                overview = show.overview,
                page_order = show.page_order,
            )
        }
    }

    override fun observeUpcomingShows(page: Long): Flow<List<ShowEntity>> =
        upcomingShowsQueries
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

    override fun getPagedUpcomingShows(): PagingSource<Int, ShowEntity> =
        QueryPagingSource(
            countQuery = upcomingShowsQueries.count(),
            transacter = upcomingShowsQueries,
            context = dispatchers.io,
            queryProvider = { limit, offset ->
                upcomingShowsQueries.pagedUpcomingShows(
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
        return upcomingShowsQueries.pageExists(Id(page)).executeAsOne()
    }

    override fun deleteUpcomingShow(id: Long) {
        val showId = showIdResolver.showIdForTmdbId(id) ?: return
        upcomingShowsQueries.delete(showId)
    }

    override fun deleteUpcomingShows() {
        upcomingShowsQueries.transaction { upcomingShowsQueries.deleteAll() }
    }
}
