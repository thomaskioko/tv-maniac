package com.thomaskioko.tvmaniac.data.recommendedshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.recommendedshows.api.RecommendedShowsDao
import com.thomaskioko.tvmaniac.data.recommendedshows.api.RecommendedShowsParams
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.RecommendedShows
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.RECOMMENDED_SHOWS
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResponse
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.Validator

@Inject
@SingleIn(AppScope::class)
public class RecommendedShowsStore(
    private val tmdbDataSource: TmdbShowDetailsNetworkDataSource,
    private val tvShowsDao: TvShowsDao,
    private val recommendedShowsDao: RecommendedShowsDao,
    private val requestManagerRepository: RequestManagerRepository,
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
    private val databaseTransactionRunner: DatabaseTransactionRunner,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<RecommendedShowsParams, List<RecommendedShows>> by storeBuilder(
    fetcher = Fetcher.of { param: RecommendedShowsParams ->
        tmdbDataSource.getRecommendedShows(id = param.showId, page = param.page).getOrThrow().results.toList()
    },
    sourceOfTruth = SourceOfTruth.of<RecommendedShowsParams, List<TmdbShowResponse>, List<RecommendedShows>>(
        reader = { param: RecommendedShowsParams -> recommendedShowsDao.observeRecommendedShows(param.showId) },
        writer = { param: RecommendedShowsParams, shows ->
            withContext(dispatchers.databaseWrite) {
                databaseTransactionRunner {
                    recommendedShowsDao.delete(param.showId)
                    shows.forEachIndexed { index, show ->
                        tvShowsDao.upsertMerging(show.toShowToPersist(formatterUtil, dateTimeProvider))
                        recommendedShowsDao.upsert(
                            parentTmdbId = param.showId,
                            tmdbId = show.id.toLong(),
                            pageOrder = index,
                        )
                    }
                }

                requestManagerRepository.upsert(
                    entityId = param.showId,
                    requestType = RECOMMENDED_SHOWS.name,
                )
            }
        },
        delete = { param -> recommendedShowsDao.delete(param.showId) },
        deleteAll = recommendedShowsDao::deleteAll,
    ).usingDispatchers(
        readDispatcher = dispatchers.databaseRead,
        writeDispatcher = dispatchers.databaseWrite,
    ),
).validator(
    Validator.by { savedShows ->
        withContext(dispatchers.io) {
            val parentTmdbId = savedShows.firstOrNull()?.parent_tmdb_id?.id ?: return@withContext false
            !requestManagerRepository.isRequestExpired(
                entityId = parentTmdbId,
                requestType = RECOMMENDED_SHOWS.name,
                threshold = RECOMMENDED_SHOWS.duration,
            )
        }
    },
).build()

private fun TmdbShowResponse.toShowToPersist(
    formatterUtil: FormatterUtil,
    dateTimeProvider: DateTimeProvider,
): ShowToPersist = ShowToPersist(
    showId = null,
    tmdbId = Id(id.toLong()),
    name = name,
    overview = overview,
    language = originalLanguage,
    year = firstAirDate?.let { dateTimeProvider.extractYear(it) },
    ratings = voteAverage,
    voteCount = voteCount.toLong(),
    posterPath = posterPath?.let { formatterUtil.formatTmdbPosterPath(it) },
    backdropPath = backdropPath?.let { formatterUtil.formatTmdbPosterPath(it) },
)
