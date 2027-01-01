package com.thomaskioko.tvmaniac.data.featuredshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.featuredshows.api.FeaturedShowsDao
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Featured_shows
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.FEATURED_SHOWS_TODAY
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.shows.api.model.DEFAULT_PAGE_SIZE
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.shows.api.traktGenreName
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.logoFilePath
import com.thomaskioko.tvmaniac.tmdb.api.model.textlessPosterFilePath
import com.thomaskioko.tvmaniac.trakt.api.TraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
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
import org.mobilenativefoundation.store.store5.Validator

@Inject
public class FeaturedShowsStore(
    private val traktRemoteDataSource: TraktShowsRemoteDataSource,
    private val tmdbDetailsDataSource: TmdbShowDetailsNetworkDataSource,
    private val requestManagerRepository: RequestManagerRepository,
    private val featuredShowsDao: FeaturedShowsDao,
    private val tvShowsDao: TvShowsDao,
    private val showIdResolver: ShowIdResolver,
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
    private val databaseTransactionRunner: DatabaseTransactionRunner,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<Long, List<ShowEntity>> by storeBuilder(
    fetcher = Fetcher.of { page: Long ->
        coroutineScope {
            traktRemoteDataSource.getTrendingShows(page = page.toInt(), limit = DEFAULT_PAGE_SIZE).getOrThrow()
                .withIndex()
                .mapNotNull { (index, traktResponse) ->
                    val tmdbId = traktResponse.show.ids.tmdb ?: return@mapNotNull null
                    async {
                        val tmdbDetails = when (val tmdbResponse = tmdbDetailsDataSource.getShowDetailsWithImages(tmdbId)) {
                            is ApiResponse.Success -> tmdbResponse.body

                            is ApiResponse.Unauthenticated,
                            is ApiResponse.Error,
                            -> null
                        }

                        FeaturedShowWithImages(
                            traktShow = traktResponse.show,
                            tmdbId = tmdbId,
                            tmdbDetails = tmdbDetails,
                            pageOrder = index,
                        )
                    }
                }
                .awaitAll()
        }
    },
    sourceOfTruth = SourceOfTruth.of<Long, List<FeaturedShowWithImages>, List<ShowEntity>>(
        reader = { page -> featuredShowsDao.observeFeaturedShows(page) },
        writer = { page, response ->
            withContext(dispatchers.databaseWrite) {
                databaseTransactionRunner {
                    if (page == 1L) {
                        featuredShowsDao.deleteFeaturedShows()
                        requestManagerRepository.upsert(
                            entityId = FEATURED_SHOWS_TODAY.requestId,
                            requestType = FEATURED_SHOWS_TODAY.name,
                        )
                    }

                    response.forEach { showWithImages ->
                        val show = showWithImages.traktShow
                        val showId = show.ids.trakt
                        val tmdbId = showWithImages.tmdbId
                        val posterPath = showWithImages.tmdbDetails?.posterPath?.let {
                            formatterUtil.formatTmdbPosterPath(it)
                        }
                        val backdropPath = showWithImages.tmdbDetails?.backdropPath?.let {
                            formatterUtil.formatTmdbPosterPath(it)
                        }

                        tvShowsDao.upsertMerging(show.toTvshow(showId, tmdbId, posterPath, backdropPath, dateTimeProvider))
                        showWithImages.tmdbDetails?.let { details ->
                            tvShowsDao.updateArtwork(
                                tmdbId = tmdbId,
                                logoPath = details.images?.logoFilePath()?.let { formatterUtil.formatTmdbPosterPath(it) },
                                textlessPosterPath = details.images?.textlessPosterFilePath()?.let { formatterUtil.formatTmdbPosterPath(it) },
                            )
                        }

                        val internalShowId = showIdResolver.showIdForTmdbId(tmdbId) ?: return@forEach

                        featuredShowsDao.upsert(
                            Featured_shows(
                                show_id = internalShowId,
                                tmdb_id = Id(tmdbId),
                                name = show.title,
                                poster_path = posterPath,
                                overview = show.overview,
                                page_order = showWithImages.pageOrder.toLong(),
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
).validator(
    Validator.by {
        withContext(dispatchers.io) {
            requestManagerRepository.isRequestValid(
                requestType = FEATURED_SHOWS_TODAY.name,
                threshold = FEATURED_SHOWS_TODAY.duration,
            )
        }
    },
).build()

private data class FeaturedShowWithImages(
    val traktShow: TraktShowResponse,
    val tmdbId: Long,
    val tmdbDetails: TmdbShowDetailsResponse?,
    val pageOrder: Int,
)

private fun TraktShowResponse.toTvshow(
    showId: Long,
    tmdbId: Long,
    posterPath: String?,
    backdropPath: String?,
    dateTimeProvider: DateTimeProvider,
): ShowToPersist = ShowToPersist(
    showId = Id(showId),
    tmdbId = Id(tmdbId),
    name = title,
    overview = overview ?: "",
    language = language,
    year = firstAirDate?.let { dateTimeProvider.extractYear(it) },
    ratings = rating ?: 0.0,
    voteCount = votes ?: 0L,
    posterPath = posterPath,
    backdropPath = backdropPath,
    status = status,
    genres = genres?.map(::traktGenreName),
    episodeNumbers = airedEpisodes?.toString(),
    seasonNumbers = null,
)
