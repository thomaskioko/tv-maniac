package com.thomaskioko.tvmaniac.data.showdetails.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.DatabaseTvShowsDao
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.FakeTmdbShowDetailsSource
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.FakeTraktShowsSource
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.ImmediateTransactionRunner
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.PathKeepingFormatterUtil
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.buildSeasonsResponse
import com.thomaskioko.tvmaniac.data.showdetails.implementation.testing.buildTmdbShowDetailsResponse
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.DbTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsDao
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.tmdb.api.model.ShowImageResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.ShowImagesResponse
import com.thomaskioko.tvmaniac.trakt.api.model.ShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class ShowDetailsStoreTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private lateinit var tvShowsDao: FakeTvShowsDao
    private lateinit var showDetailsDao: DefaultShowDetailsDao
    private lateinit var seasonsDao: FakeSeasonsDao
    private lateinit var requestManager: FakeRequestManagerRepository
    private lateinit var traktSource: FakeTraktShowsSource
    private lateinit var tmdbSource: FakeTmdbShowDetailsSource
    private lateinit var store: ShowDetailsStore

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tvShowsDao = FakeTvShowsDao()
        showDetailsDao = DefaultShowDetailsDao(database = database, dispatchers = dispatchers)
        seasonsDao = FakeSeasonsDao()
        requestManager = FakeRequestManagerRepository(initialRequestValid = false)
        traktSource = FakeTraktShowsSource()
        tmdbSource = FakeTmdbShowDetailsSource()
        store = buildStore()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should persist tvshow and seasons given trakt id is present`() = runTest(testDispatcher) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(TMDB_ID),
            name = SHOW_NAME,
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0L,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        tvShowsDao.setTraktIdForTmdbId(tmdbId = TMDB_ID, traktId = TRAKT_ID)

        traktSource.setShowDetails(
            ApiResponse.Success(
                TraktShowResponse(
                    title = SHOW_NAME,
                    overview = "An overview",
                    language = "en",
                    status = "Ended",
                    firstAirDate = "2019-01-01",
                    rating = 8.1,
                    votes = 5000L,
                    airedEpisodes = 10L,
                    genres = listOf("drama", "comedy"),
                    ids = ShowIds(trakt = TRAKT_ID, tmdb = TMDB_ID),
                ),
            ),
        )
        tmdbSource.setShowDetails(
            ApiResponse.Success(
                buildTmdbShowDetailsResponse(
                    id = TMDB_ID.toInt(),
                    name = SHOW_NAME,
                    seasons = arrayListOf(buildSeasonsResponse(id = 1, seasonNumber = 1, episodeCount = 10)),
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(TMDB_ID)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val tvshow = tvShowsDao.entries().single()
        tvshow.tmdb_id shouldBe Id<TmdbId>(TMDB_ID)
        tvshow.name shouldBe SHOW_NAME
        tvshow.overview shouldBe "An overview"
        tvshow.language shouldBe "en"
        tvshow.status shouldBe "Ended"
        tvshow.ratings shouldBe 8.1
        tvshow.vote_count shouldBe 5000L

        tvShowsDao.getTraktIdByTmdbId(TMDB_ID) shouldBe TRAKT_ID
        tvShowsDao.getTmdbIdByShowId(TRAKT_ID) shouldBe TMDB_ID

        val seasons = seasonsDao.entries()
        seasons.size shouldBe 1
        seasons[0].season_number shouldBe 1L
        seasons[0].show_id shouldBe showIdResolver.showIdForTmdbId(TMDB_ID)
    }

    @Test
    fun `should fail with not found given the trakt show has no tmdb id`() = runTest(testDispatcher) {
        tvShowsDao.setTraktIdForTmdbId(tmdbId = TMDB_ID, traktId = TRAKT_ID)
        traktSource.setShowDetails(
            ApiResponse.Success(
                TraktShowResponse(
                    title = SHOW_NAME,
                    overview = "An overview",
                    language = "en",
                    status = "Ended",
                    firstAirDate = "2019-01-01",
                    rating = 8.1,
                    votes = 5000L,
                    airedEpisodes = 10L,
                    genres = listOf("drama"),
                    ids = ShowIds(trakt = TRAKT_ID, tmdb = null),
                ),
            ),
        )

        val failure = runCatching { store.fresh(TMDB_ID) }.exceptionOrNull()

        failure?.toSyncError().shouldBeInstanceOf<SyncError.Permanent.NotFound>()
    }

    @Test
    fun `should persist tvshow and seasons given no trakt id`() = runTest(testDispatcher) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(TMDB_ID),
            name = SHOW_NAME,
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0L,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )

        tmdbSource.setShowDetails(
            ApiResponse.Success(
                buildTmdbShowDetailsResponse(
                    id = TMDB_ID.toInt(),
                    name = SHOW_NAME,
                    seasons = arrayListOf(
                        buildSeasonsResponse(id = 1, seasonNumber = 1, episodeCount = 6),
                        buildSeasonsResponse(id = 2, seasonNumber = 2, episodeCount = 8),
                    ),
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(TMDB_ID)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val tvshow = tvShowsDao.entries().single()
        tvshow.tmdb_id shouldBe Id<TmdbId>(TMDB_ID)
        tvshow.name shouldBe SHOW_NAME
        tvshow.status shouldBe "Ended"
        tvshow.ratings shouldBe 8.5
        tvshow.vote_count shouldBe 1200L
        tvshow.season_numbers shouldBe "2"
        tvshow.episode_numbers shouldBe "14"

        tvShowsDao.getTraktIdByTmdbId(TMDB_ID) shouldBe null
        tvShowsDao.getTmdbIdByShowId(TRAKT_ID) shouldBe null

        val seasons = seasonsDao.entries()
        seasons.size shouldBe 2
        val internalShowId = showIdResolver.showIdForTmdbId(TMDB_ID).shouldNotBeNull()
        seasons.forEach { it.show_id shouldBe internalShowId }
    }

    @Test
    fun `should persist season poster given tmdb response includes it`() = runTest(testDispatcher) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(TMDB_ID),
            name = SHOW_NAME,
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0L,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )

        tmdbSource.setShowDetails(
            ApiResponse.Success(
                buildTmdbShowDetailsResponse(
                    id = TMDB_ID.toInt(),
                    name = SHOW_NAME,
                    seasons = arrayListOf(
                        buildSeasonsResponse(id = 1, seasonNumber = 1, episodeCount = 10).copy(posterPath = "/season1.jpg"),
                    ),
                ),
            ),
        )

        store.stream(StoreReadRequest.fresh(TMDB_ID)).test {
            awaitItem()
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        val internalShowId = showIdResolver.showIdForTmdbId(TMDB_ID).shouldNotBeNull()
        tvShowsDao.entries().single().tmdb_id shouldBe Id<TmdbId>(TMDB_ID)
        val season = seasonsDao.entries().single { it.season_number == 1L }
        season.show_id shouldBe internalShowId
        season.image_url.shouldNotBeNull()
    }

    @Test
    fun `should save the logo and textless poster given a show with a trakt id`() = runTest(testDispatcher) {
        tvShowsDao.setTraktIdForTmdbId(tmdbId = TMDB_ID, traktId = TRAKT_ID)
        traktSource.setShowDetails(ApiResponse.Success(traktShow()))
        setTmdbImages(IMAGES)

        buildStore(DatabaseTvShowsDao(database, tvShowsDao)).fresh(TMDB_ID)

        val show = showDetailsDao.getTvShow(TMDB_ID)
        show.logo_path shouldBe LOGO_URL
        show.textless_poster_path shouldBe TEXTLESS_POSTER_URL
        show.artwork_checked shouldBe 1L
    }

    @Test
    fun `should save the logo and textless poster given a show with no trakt id`() = runTest(testDispatcher) {
        setTmdbImages(IMAGES)

        buildStore(DatabaseTvShowsDao(database, tvShowsDao)).fresh(TMDB_ID)

        val show = showDetailsDao.getTvShow(TMDB_ID)
        show.logo_path shouldBe LOGO_URL
        show.textless_poster_path shouldBe TEXTLESS_POSTER_URL
        show.artwork_checked shouldBe 1L
    }

    @Test
    fun `should keep the logo and textless poster given a later save from a list`() = runTest(testDispatcher) {
        setTmdbImages(IMAGES)
        val savingDao = DatabaseTvShowsDao(database, tvShowsDao)
        buildStore(savingDao).fresh(TMDB_ID)

        savingDao.upsert(
            listOf(ShowToPersist(showId = null, tmdbId = Id(TMDB_ID), name = "Name from a list", overview = "", ratings = 1.0, voteCount = 1L)),
        )

        val show = showDetailsDao.getTvShow(TMDB_ID)
        show.name shouldBe "Name from a list"
        show.logo_path shouldBe LOGO_URL
        show.textless_poster_path shouldBe TEXTLESS_POSTER_URL
        show.artwork_checked shouldBe 1L
    }

    @Test
    fun `should mark the artwork as checked given TMDB has no logo and no textless poster`() = runTest(testDispatcher) {
        setTmdbImages(ShowImagesResponse())

        buildStore(DatabaseTvShowsDao(database, tvShowsDao)).fresh(TMDB_ID)

        val show = showDetailsDao.getTvShow(TMDB_ID)
        show.logo_path shouldBe null
        show.textless_poster_path shouldBe null
        show.artwork_checked shouldBe 1L
    }

    @Test
    fun `should keep the saved show given its artwork cannot be saved`() = runTest(testDispatcher) {
        val savingDao = DatabaseTvShowsDao(database, tvShowsDao)
        savingDao.upsert(ShowToPersist(showId = null, tmdbId = Id(TMDB_ID), name = "Saved name", overview = "", ratings = 1.0, voteCount = 1L))
        val failingDao = object : TvShowsDao by savingDao {
            override fun updateArtwork(tmdbId: Long, logoPath: String?, textlessPosterPath: String?) = error("The artwork cannot be saved")
        }
        setTmdbImages(IMAGES)

        shouldThrowAny { buildStore(failingDao, DbTransactionRunner(database)).fresh(TMDB_ID) }

        showDetailsDao.getTvShow(TMDB_ID).name shouldBe "Saved name"
    }

    private fun setTmdbImages(images: ShowImagesResponse) {
        tmdbSource.setShowDetails(
            ApiResponse.Success(buildTmdbShowDetailsResponse(id = TMDB_ID.toInt(), name = SHOW_NAME, images = images)),
        )
    }

    private fun traktShow() = TraktShowResponse(
        title = SHOW_NAME,
        overview = "An overview",
        language = "en",
        status = "Ended",
        firstAirDate = "2019-01-01",
        rating = 8.1,
        votes = 5000L,
        airedEpisodes = 10L,
        genres = listOf("drama"),
        ids = ShowIds(trakt = TRAKT_ID, tmdb = TMDB_ID),
    )

    private fun buildStore(
        dao: TvShowsDao = tvShowsDao,
        transactionRunner: DatabaseTransactionRunner = ImmediateTransactionRunner,
    ): ShowDetailsStore = ShowDetailsStore(
        traktRemoteDataSource = traktSource,
        tmdbRemoteDataSource = tmdbSource,
        tvShowsDao = dao,
        showDetailsDao = showDetailsDao,
        seasonDao = seasonsDao,
        showIdResolver = showIdResolver,
        formatterUtil = PathKeepingFormatterUtil(),
        dateTimeProvider = FakeDateTimeProvider(),
        requestManagerRepository = requestManager,
        databaseTransactionRunner = transactionRunner,
        dispatchers = dispatchers,
    )

    private companion object {
        private const val TMDB_ID = 9001L
        private const val TRAKT_ID = 1001L
        private const val SHOW_NAME = "Simkl Show"
        private const val LOGO_URL = "https://image.tmdb.org/logo.png"
        private const val TEXTLESS_POSTER_URL = "https://image.tmdb.org/textless.jpg"
        private val IMAGES = ShowImagesResponse(
            logos = listOf(ShowImageResponse(filePath = "/logo.svg", language = "en")),
            posters = listOf(ShowImageResponse(filePath = "/textless.jpg")),
        )
    }
}
