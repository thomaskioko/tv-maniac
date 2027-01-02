package com.thomaskioko.tvmaniac.data.upcomingshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsDao
import com.thomaskioko.tvmaniac.data.upcomingshows.implementation.model.UpcomingShowResult
import com.thomaskioko.tvmaniac.data.upcomingshows.implementation.model.UpcomingShowsKey
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.Upcoming_shows
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.UPCOMING_SHOWS
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.shows.api.traktGenreName
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.api.TraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store

@Inject
public class UpcomingShowsStore(
    private val tmdbRemoteDataSource: TmdbShowsNetworkDataSource,
    private val traktRemoteDataSource: TraktShowsRemoteDataSource,
    private val requestManagerRepository: RequestManagerRepository,
    private val upcomingShowsDao: UpcomingShowsDao,
    private val tvShowsDao: TvShowsDao,
    private val showIdResolver: ShowIdResolver,
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
    private val databaseTransactionRunner: DatabaseTransactionRunner,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<UpcomingShowsKey, List<ShowEntity>> by storeBuilder(
    fetcher = Fetcher.of { key: UpcomingShowsKey ->
        val dates = key.list.dates(today = dateTimeProvider.todayAsIsoDate())
        coroutineScope {
            val tmdbResult = tmdbRemoteDataSource.getUpComingShows(
                page = key.page,
                firstAirDate = dates.start,
                lastAirDate = dates.endInclusive,
            ).getOrThrow()

            tmdbResult.results
                .filter { show -> show.firstAirDate?.let { it in dates } == true }
                .map { tmdbShow ->
                    async {
                        val traktResult = runCatching {
                            traktRemoteDataSource.getShowByTmdbId(tmdbShow.id.toLong())
                        }
                        val traktShow = traktResult.getOrNull()?.let {
                            (it as? ApiResponse.Success)?.body?.firstOrNull { result ->
                                result.type == "show"
                            }?.show
                        }
                        UpcomingShowResult(
                            tmdbShow = tmdbShow,
                            traktShow = traktShow,
                        )
                    }
                }
                .awaitAll()
        }
    },
    sourceOfTruth = SourceOfTruth.of<UpcomingShowsKey, List<UpcomingShowResult>, List<ShowEntity>>(
        reader = { key ->
            upcomingShowsDao.observeUpcomingShows(list = key.list, page = key.page, today = dateTimeProvider.todayAsIsoDate())
        },
        writer = { key: UpcomingShowsKey, response ->
            withContext(dispatchers.databaseWrite) {
                databaseTransactionRunner {
                    if (key.page == 1L) {
                        upcomingShowsDao.deleteUpcomingShows(key.list)
                    }
                    requestManagerRepository.upsert(
                        entityId = upcomingShowsRequestId(list = key.list, page = key.page),
                        requestType = UPCOMING_SHOWS.name,
                    )

                    response.forEachIndexed { index, result ->
                        val traktShow = result.traktShow ?: return@forEachIndexed
                        val showId = traktShow.ids.trakt
                        val firstAirDate = result.tmdbShow.firstAirDate ?: return@forEachIndexed
                        val tmdbId = result.tmdbShow.id.toLong()

                        tvShowsDao.upsertMerging(result.toTvshow(showId, tmdbId, formatterUtil, dateTimeProvider))

                        val internalShowId = showIdResolver.showIdForTmdbId(tmdbId) ?: return@forEachIndexed

                        upcomingShowsDao.upsert(
                            Upcoming_shows(
                                list_key = key.list.key,
                                show_id = internalShowId,
                                tmdb_id = Id(tmdbId),
                                page = Id(key.page),
                                name = result.tmdbShow.name,
                                poster_path = result.tmdbShow.posterPath?.let { formatterUtil.formatTmdbPosterPath(it) },
                                overview = result.tmdbShow.overview,
                                first_air_date = firstAirDate,
                                page_order = index.toLong(),
                            ),
                        )
                    }
                }
            }
        },
    ).usingDispatchers(
        readDispatcher = dispatchers.databaseRead,
        writeDispatcher = dispatchers.databaseWrite,
    ),
).build()

private fun UpcomingShowResult.toTvshow(
    showId: Long,
    tmdbId: Long,
    formatterUtil: FormatterUtil,
    dateTimeProvider: DateTimeProvider,
): ShowToPersist {
    val tmdb = tmdbShow
    val trakt = traktShow
    val dateString = tmdb.firstAirDate ?: trakt?.firstAirDate
    return ShowToPersist(
        showId = Id(showId),
        tmdbId = Id(tmdbId),
        name = tmdb.name,
        overview = tmdb.overview,
        language = tmdb.originalLanguage ?: trakt?.language,
        year = dateString?.let { dateTimeProvider.extractYear(it) },
        ratings = tmdb.voteAverage,
        voteCount = tmdb.voteCount.toLong(),
        posterPath = tmdb.posterPath?.let { formatterUtil.formatTmdbPosterPath(it) },
        backdropPath = tmdb.backdropPath?.let { formatterUtil.formatTmdbPosterPath(it) },
        status = trakt?.status,
        genres = trakt?.genres?.map(::traktGenreName),
        episodeNumbers = trakt?.airedEpisodes?.toString(),
        seasonNumbers = null,
    )
}
