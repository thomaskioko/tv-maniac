package com.thomaskioko.tvmaniac.data.featuredshows.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.DbTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.db.Tvshow
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.shows.api.mergeShows
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.CreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.ShowImageResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.ShowImagesResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.VideosResponse
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.trakt.api.TimePeriod
import com.thomaskioko.tvmaniac.trakt.api.TraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.ShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktGenreResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSearchResult
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowPeopleResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktVideosResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedProgressResponse
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class FeaturedShowsStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val traktSource = FakeTrendingShowsSource()
    private val tmdbSource = FakeTmdbShowDetailsNetworkDataSource()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should save the logo and textless poster given TMDB has them`() = runTest(testDispatcher) {
        traktSource.setTrendingShows(FIRST_ID)
        setTmdbImages(FIRST_ID, IMAGES)

        buildStore().fresh(PAGE)

        val show = savedShow(FIRST_ID)
        show.logo_path shouldBe LOGO_URL
        show.textless_poster_path shouldBe TEXTLESS_POSTER_URL
        show.artwork_checked shouldBe 1L
    }

    @Test
    fun `should keep the saved images given the request of a show fails`() = runTest(testDispatcher) {
        insertShowWithSavedImages(SECOND_ID)
        insertShowWithSavedImages(THIRD_ID)
        traktSource.setTrendingShows(FIRST_ID, SECOND_ID, THIRD_ID)
        setTmdbImages(FIRST_ID, IMAGES)
        tmdbSource.setShowDetails(SECOND_ID, ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "Server error"))
        tmdbSource.setShowDetails(THIRD_ID, ApiResponse.Unauthenticated)

        val featuredShows = buildStore().fresh(PAGE)

        featuredShows.map { it.tmdbId } shouldBe listOf(FIRST_ID, SECOND_ID, THIRD_ID)
        savedShow(FIRST_ID).logo_path shouldBe LOGO_URL
        listOf(SECOND_ID, THIRD_ID).forEach { tmdbId ->
            val show = savedShow(tmdbId)
            show.logo_path shouldBe SAVED_LOGO_URL
            show.textless_poster_path shouldBe SAVED_POSTER_URL
        }
    }

    @Test
    fun `should remove the saved images given TMDB no longer has a logo or a poster`() = runTest(testDispatcher) {
        insertShowWithSavedImages(FIRST_ID)
        insertShowWithSavedImages(SECOND_ID)
        traktSource.setTrendingShows(FIRST_ID, SECOND_ID)
        setTmdbImages(FIRST_ID, images = null)
        setTmdbImages(SECOND_ID, ShowImagesResponse())

        buildStore().fresh(PAGE)

        listOf(FIRST_ID, SECOND_ID).forEach { tmdbId ->
            val show = savedShow(tmdbId)
            show.logo_path shouldBe null
            show.textless_poster_path shouldBe null
            show.artwork_checked shouldBe 1L
        }
    }

    @Test
    fun `should keep the saved show given its images cannot be saved`() = runTest(testDispatcher) {
        insertShowWithSavedImages(FIRST_ID)
        traktSource.setTrendingShows(FIRST_ID)
        setTmdbImages(FIRST_ID, IMAGES)
        val failingDao = object : TvShowsDao by DatabaseTvShowsDao() {
            override fun updateArtwork(tmdbId: Long, logoPath: String?, textlessPosterPath: String?) = error("The images cannot be saved")
        }

        shouldThrowAny { buildStore(failingDao, DbTransactionRunner(database)).fresh(PAGE) }

        savedShow(FIRST_ID).name shouldBe SAVED_NAME
    }

    @Test
    fun `should keep the header image given a show has only a poster and its request fails`() = runTest(testDispatcher) {
        insertShowWithSavedPoster(FIRST_ID)
        traktSource.setTrendingShows(FIRST_ID)
        tmdbSource.setShowDetails(FIRST_ID, ApiResponse.Unauthenticated)

        val featuredShows = buildStore().fresh(PAGE)

        featuredShows.single().headerImagePath shouldBe SAVED_POSTER_ONLY_URL
    }

    private fun setTmdbImages(tmdbId: Long, images: ShowImagesResponse?) {
        tmdbSource.setShowDetails(tmdbId, ApiResponse.Success(tmdbShowDetails(tmdbId, images)))
    }

    private fun savedShow(tmdbId: Long): Tvshow = database.tvShowQueries.tvshowByTmdbId(Id(tmdbId)).executeAsOne()

    private fun insertShowWithSavedImages(tmdbId: Long) {
        DatabaseTvShowsDao().upsertMerging(
            ShowToPersist(showId = null, tmdbId = Id(tmdbId), name = SAVED_NAME, overview = "", ratings = 0.0, voteCount = 0L),
        )
        database.tvShowQueries.updateArtwork(logoPath = SAVED_LOGO_URL, textlessPosterPath = SAVED_POSTER_URL, tmdbId = Id(tmdbId))
    }

    private fun insertShowWithSavedPoster(tmdbId: Long) {
        DatabaseTvShowsDao().upsertMerging(
            ShowToPersist(
                showId = null,
                tmdbId = Id(tmdbId),
                name = SAVED_NAME,
                overview = "",
                ratings = 0.0,
                voteCount = 0L,
                posterPath = SAVED_POSTER_ONLY_URL,
            ),
        )
    }

    private fun buildStore(
        tvShowsDao: TvShowsDao = DatabaseTvShowsDao(),
        transactionRunner: DatabaseTransactionRunner = ImmediateTransactionRunner,
    ): FeaturedShowsStore = FeaturedShowsStore(
        traktRemoteDataSource = traktSource,
        tmdbDetailsDataSource = object : TmdbShowDetailsNetworkDataSource by tmdbSource {
            override suspend fun getShowDetails(id: Long): ApiResponse<TmdbShowDetailsResponse> = error("The images are not requested")
        },
        requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false),
        featuredShowsDao = DefaultFeaturedShowsDao(database, showIdResolver, dispatchers),
        tvShowsDao = tvShowsDao,
        showIdResolver = showIdResolver,
        formatterUtil = object : FormatterUtil by FakeFormatterUtil() {
            override fun formatTmdbPosterPath(imageUrl: String): String = "$IMAGE_HOST$imageUrl"
        },
        dateTimeProvider = FakeDateTimeProvider(),
        databaseTransactionRunner = transactionRunner,
        dispatchers = dispatchers,
    )

    private inner class DatabaseTvShowsDao : TvShowsDao by FakeTvShowsDao() {
        override fun upsertMerging(show: ShowToPersist) {
            val merged = mergeShows(database.tvShowQueries.tvshowByTmdbId(show.tmdbId).executeAsOneOrNull(), show)
            database.tvShowQueries.upsert(
                tmdb_id = Id<TmdbId>(merged.tmdbId.id),
                name = merged.name,
                overview = merged.overview,
                language = merged.language,
                year = merged.year,
                ratings = merged.ratings,
                vote_count = merged.voteCount,
                genres = merged.genres,
                status = merged.status,
                episode_numbers = merged.episodeNumbers,
                season_numbers = merged.seasonNumbers,
                poster_path = merged.posterPath,
                backdrop_path = merged.backdropPath,
            )
        }

        override fun updateArtwork(tmdbId: Long, logoPath: String?, textlessPosterPath: String?) {
            database.tvShowQueries.updateArtwork(logoPath = logoPath, textlessPosterPath = textlessPosterPath, tmdbId = Id(tmdbId))
        }
    }

    private companion object {
        private const val PAGE = 1L
        private const val FIRST_ID = 101L
        private const val SECOND_ID = 102L
        private const val THIRD_ID = 103L
        private const val SAVED_NAME = "Saved name"
        private const val IMAGE_HOST = "https://image.tmdb.org"
        private const val LOGO_URL = "$IMAGE_HOST/logo.png"
        private const val TEXTLESS_POSTER_URL = "$IMAGE_HOST/textless.jpg"
        private const val SAVED_LOGO_URL = "$IMAGE_HOST/saved-logo.png"
        private const val SAVED_POSTER_URL = "$IMAGE_HOST/saved-textless.jpg"
        private const val SAVED_POSTER_ONLY_URL = "$IMAGE_HOST/saved-poster.jpg"
        private val IMAGES = ShowImagesResponse(
            logos = listOf(ShowImageResponse(filePath = "/logo.svg", language = "en")),
            posters = listOf(ShowImageResponse(filePath = "/textless.jpg")),
        )
    }
}

private object ImmediateTransactionRunner : DatabaseTransactionRunner {
    override fun <T> invoke(block: () -> T): T = block()
}

private fun tmdbShowDetails(tmdbId: Long, images: ShowImagesResponse?): TmdbShowDetailsResponse = TmdbShowDetailsResponse(
    adult = false,
    backdropPath = "/backdrop.jpg",
    episodeRunTime = arrayListOf(),
    firstAirDate = "2023-01-01",
    genres = arrayListOf(),
    id = tmdbId.toInt(),
    lastAirDate = null,
    lastEpisodeToAir = null,
    name = "Show $tmdbId",
    networks = arrayListOf(),
    numberOfEpisodes = 10,
    numberOfSeasons = 1,
    overview = "An overview",
    popularity = 80.0,
    posterPath = "/poster.jpg",
    seasons = arrayListOf(),
    status = "Ended",
    voteAverage = 8.0,
    voteCount = 500,
    videos = VideosResponse(results = arrayListOf()),
    credits = CreditsResponse(cast = arrayListOf()),
    originalLanguage = "en",
    images = images,
)

private class FakeTrendingShowsSource : TraktShowsRemoteDataSource {
    private var trendingShows: List<TraktShowsResponse> = emptyList()

    fun setTrendingShows(vararg tmdbIds: Long) {
        trendingShows = tmdbIds.map { tmdbId ->
            TraktShowsResponse(show = TraktShowResponse(title = "Show $tmdbId", ids = ShowIds(trakt = tmdbId, tmdb = tmdbId)))
        }
    }

    override suspend fun getTrendingShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowsResponse>> =
        ApiResponse.Success(trendingShows)
    override suspend fun getGenres(): ApiResponse<List<TraktGenreResponse>> = error("not configured")
    override suspend fun getPopularShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowResponse>> = error("not configured")
    override suspend fun getFavoritedShows(page: Int, limit: Int, period: TimePeriod, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getMostWatchedShows(page: Int, limit: Int, period: TimePeriod, genres: String?): ApiResponse<List<TraktShowsResponse>> = error("not configured")
    override suspend fun getShowDetails(showId: Long): ApiResponse<TraktShowResponse> = error("not configured")
    override suspend fun getRelatedShows(showId: Long, page: Int, limit: Int): ApiResponse<List<TraktShowResponse>> = error("not configured")
    override suspend fun getShowByTmdbId(tmdbId: Long): ApiResponse<List<TraktSearchResult>> = error("not configured")
    override suspend fun searchShows(query: String, page: Int, limit: Int): ApiResponse<List<TraktSearchResult>> = error("not configured")
    override suspend fun getShowPeople(showId: Long): ApiResponse<TraktShowPeopleResponse> = error("not configured")
    override suspend fun getShowVideos(showId: Long): ApiResponse<List<TraktVideosResponse>> = error("not configured")
    override suspend fun getWatchedProgress(showId: Long): ApiResponse<TraktWatchedProgressResponse> = error("not configured")
}
