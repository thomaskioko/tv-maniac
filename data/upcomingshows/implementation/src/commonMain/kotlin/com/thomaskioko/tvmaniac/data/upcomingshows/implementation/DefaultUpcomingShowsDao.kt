package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import androidx.paging.PagingSource
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.paging.QueryPagingSource
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsDao
import com.thomaskioko.tvmaniac.db.Id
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
    private val dispatchers: AppCoroutineDispatchers,
) : UpcomingShowsDao {
    private val upcomingShowsQueries = database.upcomingShowsQueries

    override fun upsert(show: Upcoming_shows) {
        upcomingShowsQueries.transaction {
            upcomingShowsQueries.insert(
                list_key = show.list_key,
                showId = show.show_id,
                tmdbId = show.tmdb_id,
                page = show.page,
                name = show.name,
                poster_path = show.poster_path,
                overview = show.overview,
                first_air_date = show.first_air_date,
                page_order = show.page_order,
            )
        }
    }

    override fun observeUpcomingShows(list: UpcomingList, page: Long, today: String): Flow<List<ShowEntity>> =
        upcomingShowsQueries
            .entriesFromPage(
                list_key = list.key,
                page = Id(page),
                today = today,
            ) { showId, tmdbId, pageId, name, posterPath, overview, inLibrary, ratings, backdropPath, firstAirDate ->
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
                    firstAirDate = firstAirDate,
                )
            }
            .asFlow()
            .mapToList(dispatchers.io)

    override fun getPagedUpcomingShows(list: UpcomingList, today: String): PagingSource<Int, ShowEntity> =
        QueryPagingSource(
            countQuery = upcomingShowsQueries.count(list_key = list.key, today = today),
            transacter = upcomingShowsQueries,
            context = dispatchers.io,
            queryProvider = { limit, offset ->
                upcomingShowsQueries.pagedUpcomingShows(
                    list_key = list.key,
                    today = today,
                    limit = limit,
                    offset = offset,
                ) { showId, tmdbId, page, title, imageUrl, inLib, year, firstAirDate ->
                    ShowEntity(
                        showId = showId.id,
                        tmdbId = tmdbId.id,
                        page = page.id,
                        title = title,
                        posterPath = imageUrl,
                        inLibrary = inLib == 1L,
                        year = year,
                        firstAirDate = firstAirDate,
                    )
                }
            },
        )

    override fun pageExists(list: UpcomingList, page: Long): Boolean =
        upcomingShowsQueries.pageExists(list_key = list.key, page = Id(page)).executeAsOne()

    override fun deleteUpcomingShows(list: UpcomingList, fromPage: Long) {
        upcomingShowsQueries.transaction { upcomingShowsQueries.deleteFromPage(list_key = list.key, page = Id(fromPage)) }
    }
}
