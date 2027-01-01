package com.thomaskioko.tvmaniac.data.featuredshows.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.featuredshows.api.FeaturedShowsDao
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Featured_shows
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultFeaturedShowsDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private lateinit var dao: FeaturedShowsDao

    private var showId1: Id<ShowId> = Id(0L)
    private var showId2: Id<ShowId> = Id(0L)

    private val featuredShowsQueries
        get() = database.featuredShowsQueries

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        dao = DefaultFeaturedShowsDao(database, showIdResolver, coroutineDispatcher)
        insertTestShows()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should insert featured shows`() = runTest {
        val showId = addShow(showId = 999, name = "New Test Show", posterPath = "/new_test.jpg")

        val featuredShow = Featured_shows(
            show_id = showId,
            tmdb_id = Id<TmdbId>(999),
            name = "New Test Show",
            poster_path = "/new_test.jpg",
            overview = "New test overview",
            page_order = 0,
        )

        dao.upsert(featuredShow)

        dao.observeFeaturedShows(page = 1).test {
            val shows = awaitItem()
            shows.size shouldBe 3
            shows.any { it.showId == 999L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should observe featured shows using method`() = runTest {
        dao.observeFeaturedShows(1).test {
            val shows = awaitItem()
            shows.size shouldBe 2

            val show1 = shows.find { it.showId == 1L }
            show1?.title shouldBe "Test Show 1"
            show1?.posterPath shouldBe "/test1.jpg"
            show1?.overview shouldBe "Test overview 1"
            show1?.inLibrary shouldBe false

            val show2 = shows.find { it.showId == 2L }
            show2?.title shouldBe "Test Show 2"
            show2?.posterPath shouldBe "/test2.jpg"
            show2?.overview shouldBe "Test overview 2"
            show2?.inLibrary shouldBe false

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should not return shows with null names`() = runTest {
        val showId = addShow(showId = 999, name = "Null Name Show", posterPath = "/test999.jpg")
        featuredShowsQueries.insert(
            showId = showId,
            tmdbId = Id<TmdbId>(999),
            name = null,
            poster_path = "/test999.jpg",
            overview = "Test overview 999",
            page_order = 0,
        )

        dao.observeFeaturedShows(1).test {
            val shows = awaitItem()
            shows.size shouldBe 2
            shows.none { it.showId == 999L } shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should handle empty results`() = runTest {
        dao.deleteFeaturedShows()

        dao.observeFeaturedShows(1).test {
            val shows = awaitItem()
            shows.size shouldBe 0
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should be reactive to data changes`() = runTest {
        dao.observeFeaturedShows(1).test {
            val initialShows = awaitItem()
            initialShows.size shouldBe 2

            val showId = addShow(showId = 999, name = "New Reactive Show", posterPath = "/reactive.jpg")
            val newShow = Featured_shows(
                show_id = showId,
                tmdb_id = Id<TmdbId>(999),
                name = "New Reactive Show",
                poster_path = "/reactive.jpg",
                overview = "Reactive overview",
                page_order = 2,
            )
            dao.upsert(newShow)

            val updatedShows = awaitItem()
            updatedShows.size shouldBe 3
            updatedShows.any { it.showId == 999L && it.title == "New Reactive Show" } shouldBe true

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should delete featured shows`() = runTest {
        dao.observeFeaturedShows(1).test {
            val initialShows = awaitItem()
            initialShows.size shouldBe 2

            dao.deleteFeaturedShows()

            val emptyShows = awaitItem()
            emptyShows.size shouldBe 0

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should delete featured show by id`() = runTest {
        dao.observeFeaturedShows(1).test {
            val initialShows = awaitItem()
            initialShows.size shouldBe 2

            dao.deleteFeaturedShows(1L)

            val updatedShows = awaitItem()
            updatedShows.size shouldBe 1
            updatedShows.none { it.showId == 1L } shouldBe true

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should return the logo and textless poster given a show has them`() = runTest {
        database.tvShowQueries.updateArtwork(logoPath = "/logo.png", textlessPosterPath = "/textless.jpg", tmdbId = Id<TmdbId>(1))

        dao.observeFeaturedShows(1).test {
            val show = awaitItem().first()
            show.logoPath shouldBe "/logo.png"
            show.headerImagePath shouldBe "/textless.jpg"
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should use the backdrop as the header image given a show has no textless poster`() = runTest {
        dao.observeFeaturedShows(1).test {
            val show = awaitItem().first()
            show.logoPath shouldBe null
            show.headerImagePath shouldBe "/backdrop1.jpg"
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should use the poster as the header image given a show has no textless poster and no backdrop`() = runTest {
        val showId = addShow(showId = 999, name = "Poster Only Show", posterPath = "/show_poster.jpg", backdropPath = null)
        featuredShowsQueries.insert(
            showId = showId,
            tmdbId = Id<TmdbId>(999),
            name = "Poster Only Show",
            poster_path = "/featured_poster.jpg",
            overview = "Poster only overview",
            page_order = 2,
        )

        dao.observeFeaturedShows(1).test {
            awaitItem().last().headerImagePath shouldBe "/featured_poster.jpg"
            cancelAndConsumeRemainingEvents()
        }
    }

    private fun addShow(showId: Long, name: String, posterPath: String, backdropPath: String? = "/new_backdrop.jpg"): Id<ShowId> {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(showId),
            name = name,
            overview = "$name overview",
            language = "en",
            year = "2023-03-01",
            ratings = 9.0,
            vote_count = 300,
            genres = listOf("Drama", "Action"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = posterPath,
            backdrop_path = backdropPath,
        )
        return showIdForTraktId(showId)
    }

    private fun insertTestShows() {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(1),
            name = "Test Show 1",
            overview = "Test overview 1",
            language = "en",
            year = "2023-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama", "Action"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test1.jpg",
            backdrop_path = "/backdrop1.jpg",
        )

        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(2),
            name = "Test Show 2",
            overview = "Test overview 2",
            language = "en",
            year = "2023-02-01",
            ratings = 7.5,
            vote_count = 200,
            genres = listOf("Comedy", "Drama"),
            status = "Ended",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test2.jpg",
            backdrop_path = "/backdrop2.jpg",
        )

        showId1 = showIdForTraktId(1)
        showId2 = showIdForTraktId(2)

        featuredShowsQueries.insert(
            showId = showId1,
            tmdbId = Id<TmdbId>(1),
            name = "Test Show 1",
            poster_path = "/test1.jpg",
            overview = "Test overview 1",
            page_order = 0,
        )

        featuredShowsQueries.insert(
            showId = showId2,
            tmdbId = Id<TmdbId>(2),
            name = "Test Show 2",
            poster_path = "/test2.jpg",
            overview = "Test overview 2",
            page_order = 1,
        )
    }
}
