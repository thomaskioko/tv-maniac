package com.thomaskioko.tvmaniac.genre

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.genre.model.GenreShowsStoreKey
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.GENRE_SHOWS
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.shows.api.traktGenreName
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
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

@Inject
public class GenreShowsStore(
    private val traktRemoteDataSource: TraktShowsRemoteDataSource,
    private val tmdbDetailsDataSource: TmdbShowDetailsNetworkDataSource,
    private val traktGenreDao: TraktGenreDao,
    private val tvShowsDao: TvShowsDao,
    private val requestManagerRepository: RequestManagerRepository,
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
    private val databaseTransactionRunner: DatabaseTransactionRunner,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<GenreShowsStoreKey, List<ShowEntity>> by storeBuilder(
    fetcher = Fetcher.of { key: GenreShowsStoreKey ->
        coroutineScope {
            (key.lastPage downTo key.page).flatMap { page ->
                val traktShows: List<TraktShowResponse> = when (key.category) {
                    GenreShowCategory.POPULAR ->
                        traktRemoteDataSource.getPopularShows(page = page.toInt(), limit = GENRE_PAGE_SIZE, genres = key.genreSlug)
                            .getOrThrow()
                    GenreShowCategory.TRENDING ->
                        traktRemoteDataSource.getTrendingShows(page = page.toInt(), limit = GENRE_PAGE_SIZE, genres = key.genreSlug)
                            .getOrThrow()
                            .map { it.show }
                    GenreShowCategory.TOP_RATED ->
                        traktRemoteDataSource.getFavoritedShows(page = page.toInt(), limit = GENRE_PAGE_SIZE, genres = key.genreSlug)
                            .getOrThrow()
                            .map { it.show }
                    GenreShowCategory.MOST_WATCHED ->
                        traktRemoteDataSource.getMostWatchedShows(page = page.toInt(), limit = GENRE_PAGE_SIZE, genres = key.genreSlug)
                            .getOrThrow()
                            .map { it.show }
                }

                traktShows
                    .withIndex()
                    .mapNotNull { (index, show) ->
                        val tmdbId = show.ids.tmdb ?: return@mapNotNull null
                        async {
                            when (val tmdbDetails = tmdbDetailsDataSource.getShowDetails(tmdbId)) {
                                is ApiResponse.Success -> GenreShowWithImages(
                                    traktShow = show,
                                    tmdbId = tmdbId,
                                    tmdbPosterPath = tmdbDetails.body.posterPath,
                                    tmdbBackdropPath = tmdbDetails.body.backdropPath,
                                    page = page,
                                    pageOrder = index,
                                )

                                is ApiResponse.Unauthenticated,
                                is ApiResponse.Error,
                                -> GenreShowWithImages(
                                    traktShow = show,
                                    tmdbId = tmdbId,
                                    tmdbPosterPath = null,
                                    tmdbBackdropPath = null,
                                    page = page,
                                    pageOrder = index,
                                )
                            }
                        }
                    }
                    .awaitAll()
            }
        }
    },
    sourceOfTruth = SourceOfTruth.of<GenreShowsStoreKey, List<GenreShowWithImages>, List<ShowEntity>>(
        reader = { key -> traktGenreDao.observeShowsByGenreSlugCategoryAndPage(key.genreSlug, key.category.name, key.page) },
        writer = { key, response ->
            withContext(dispatchers.databaseWrite) {
                databaseTransactionRunner {
                    val isGenreEmpty = key.page == 1L && response.none { it.page == key.page }
                    (key.page..key.lastPage).forEach { page ->
                        traktGenreDao.deleteShowsByGenreSlugCategoryAndPage(slug = key.genreSlug, category = key.category.name, page = page)
                        requestManagerRepository.upsert(
                            entityId = genreShowsRequestId(slug = key.genreSlug, category = key.category, page = page),
                            requestType = GENRE_SHOWS.name,
                        )
                    }
                    if (key.page == 1L) {
                        traktGenreDao.deleteShowsByGenreSlugCategoryAfterPage(
                            slug = key.genreSlug,
                            category = key.category.name,
                            page = if (isGenreEmpty) key.page else GENRE_REFRESH_PAGES,
                        )
                    }

                    response.filterNot { isGenreEmpty }.forEach { showWithImages ->
                        val show = showWithImages.traktShow
                        val showId = show.ids.trakt
                        val tmdbId = showWithImages.tmdbId
                        val posterPath = showWithImages.tmdbPosterPath?.let {
                            formatterUtil.formatTmdbPosterPath(it)
                        }
                        val backdropPath = showWithImages.tmdbBackdropPath?.let {
                            formatterUtil.formatTmdbPosterPath(it)
                        }

                        tvShowsDao.upsertMerging(
                            show.toTvshow(showId, tmdbId, posterPath, backdropPath, dateTimeProvider),
                        )

                        traktGenreDao.upsertGenreShow(
                            genreSlug = key.genreSlug,
                            showId = tmdbId,
                            pageOrder = showWithImages.pageOrder.toLong(),
                            category = key.category.name,
                            page = showWithImages.page,
                        )
                    }
                }
            }
        },
        delete = { key -> traktGenreDao.deleteShowsByGenreSlugAndCategory(key.genreSlug, key.category.name) },
        deleteAll = { },
    ).usingDispatchers(
        readDispatcher = dispatchers.databaseRead,
        writeDispatcher = dispatchers.databaseWrite,
    ),
).build()

internal data class GenreShowWithImages(
    val traktShow: TraktShowResponse,
    val tmdbId: Long,
    val tmdbPosterPath: String?,
    val tmdbBackdropPath: String?,
    val page: Long,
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
