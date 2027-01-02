package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.thomaskioko.tvmaniac.db.util.enableForeignKeys
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

class PosterTrackedMarkTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).apply {
        TvManiacDatabase.Schema.create(this)
        enableForeignKeys()
    }
    private val database = DatabaseFactory(driver).createDatabase()

    init {
        insertShow(id = 1L, tmdbId = 101L, name = "Watched Show")
        insertShow(id = 2L, tmdbId = 102L, name = "Dropped Show")
        insertWatchedEpisode(showId = 1L)
        insertWatchedEpisode(showId = 2L)
        driver.execute(
            identifier = null,
            sql = "INSERT INTO dropped_shows (show_id, dropped_at, pending_action) VALUES (2, 1000, 'NOTHING')",
            parameters = 0,
        )
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given the first trending page`() {
        insertIntoPagedList(table = "trending_shows", hasPosition = true)

        database.trendingShowsQueries.entriesInPage(Id(1L)).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given the first upcoming page`() {
        insertIntoPagedList(table = "upcoming_shows", extraColumns = mapOf("list_key" to "NEXT", "first_air_date" to TODAY))

        database.upcomingShowsQueries.entriesFromPage(list_key = "NEXT", page = Id(1L), today = TODAY).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given the first popular page`() {
        insertIntoPagedList(table = "popular_shows")

        database.popularShowsQueries.entriesInPage(Id(1L)).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given the first top rated page`() {
        insertIntoPagedList(table = "toprated_shows")

        database.topratedShowsQueries.entriesInPage(Id(1L)).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given featured shows`() {
        listOf(1L to 101L, 2L to 102L).forEach { (showId, tmdbId) ->
            driver.execute(
                identifier = null,
                sql = "INSERT INTO featured_shows (show_id, tmdb_id, name, page_order) VALUES ($showId, $tmdbId, 'Show $showId', $showId)",
                parameters = 0,
            )
        }

        database.featuredShowsQueries.entriesInPage().executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given search results`() {
        listOf(1L, 2L).forEach { showId ->
            driver.execute(
                identifier = null,
                sql = "INSERT INTO search_results (query, show_id, position) VALUES ('show', $showId, $showId)",
                parameters = 0,
            )
        }

        database.searchResultsQueries.resultsByQuery("show").executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given shows of a genre`() {
        listOf(1L, 2L).forEach { showId ->
            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO genre_shows (genre_slug, show_id, page_order, category, page)
                    VALUES ('drama', $showId, $showId, 'POPULAR', 1)
                """.trimIndent(),
                parameters = 0,
            )
        }

        database.genreShowsQueries.pagedShowsByGenreSlugAndCategory(slug = "drama", category = "POPULAR", limit = 10L, offset = 0L)
            .executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given similar shows`() {
        insertShow(id = 3L, tmdbId = 103L, name = "Open Show")
        driver.execute(
            identifier = null,
            sql = "INSERT INTO tvshow_external_id (show_id, provider, external_id) VALUES (3, 'TRAKT', '900')",
            parameters = 0,
        )
        listOf(1L to 101L, 2L to 102L).forEach { (showId, tmdbId) ->
            driver.execute(
                identifier = null,
                sql = "INSERT INTO similar_shows (show_id, tmdb_id, trakt_id, page_order) VALUES ($showId, $tmdbId, 900, $showId)",
                parameters = 0,
            )
        }

        database.similarShowsQueries.similarShows(Id(103L)).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given the popular shows of More Shows`() {
        insertIntoPagedList(table = "popular_shows")

        database.popularShowsQueries.pagedPopularShows(limit = 10L, offset = 0L).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given the top rated shows of More Shows`() {
        insertIntoPagedList(table = "toprated_shows")

        database.topratedShowsQueries.pagedTopRatedShows(limit = 10L, offset = 0L).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given the trending shows of More Shows`() {
        insertIntoPagedList(table = "trending_shows", hasPosition = true)

        database.trendingShowsQueries.pagedTrendingShows(limit = 10L, offset = 0L).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given the upcoming shows of More Shows`() {
        insertIntoPagedList(table = "upcoming_shows", extraColumns = mapOf("list_key" to "NEXT", "first_air_date" to TODAY))

        database.upcomingShowsQueries.pagedUpcomingShows(list_key = "NEXT", today = TODAY, limit = 10L, offset = 0L).executeAsList()
            .associate { it.show_id.id to it.in_library } shouldBe expectedMarks
    }

    private val expectedMarks = mapOf(101L to 1L, 102L to 0L)

    private fun insertShow(id: Long, tmdbId: Long, name: String) {
        driver.execute(
            identifier = null,
            sql = """
                INSERT INTO tvshow (id, tmdb_id, name, overview, ratings, vote_count)
                VALUES ($id, $tmdbId, '$name', 'overview', 8.0, 1000)
            """.trimIndent(),
            parameters = 0,
        )
    }

    private fun insertWatchedEpisode(showId: Long) {
        driver.execute(
            identifier = null,
            sql = """
                INSERT INTO watched_episodes (show_id, season_number, episode_number, watched_at, pending_action)
                VALUES ($showId, 1, 1, 1000, 'NOTHING')
            """.trimIndent(),
            parameters = 0,
        )
    }

    private fun insertIntoPagedList(table: String, hasPosition: Boolean = false, extraColumns: Map<String, String> = emptyMap()) {
        listOf(1L to 101L, 2L to 102L).forEach { (showId, tmdbId) ->
            val columns = extraColumns.keys + if (hasPosition) setOf("position") else emptySet()
            val values = extraColumns.values.map { "'$it'" } + if (hasPosition) listOf("$showId") else emptyList()
            driver.execute(
                identifier = null,
                sql = "INSERT INTO $table (${(listOf("show_id", "tmdb_id", "page", "name") + columns).joinToString()}) " +
                    "VALUES (${(listOf("$showId", "$tmdbId", "1", "'Show $showId'") + values).joinToString()})",
                parameters = 0,
            )
        }
    }
}

private const val TODAY = "2026-12-29"
