package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration63Test {

    @Test
    fun `should keep the same upcoming show in two lists given migrating from 63 to 64`() {
        openSnapshot(version = 63).use { driver ->
            driver.addShows()

            migrateToVersion(driver, oldVersion = 63, newVersion = 64)

            driver.singleValue("SELECT count(*) FROM upcoming_shows") shouldBe "0"
            driver.run(
                "INSERT INTO upcoming_shows (list_key, show_id, tmdb_id, page, first_air_date) " +
                    "VALUES ('NEXT', 1, 100, 1, '2027-01-15'), ('2027-01', 1, 100, 1, '2027-01-15')",
            )
            driver.singleValue("SELECT group_concat(list_key) FROM upcoming_shows WHERE show_id = 1") shouldBe "2027-01,NEXT"
            driver.singleValue(
                "SELECT count(*) FROM sqlite_master WHERE type = 'index' AND name = 'index_upcoming_shows_tmdb_id'",
            ) shouldBe "1"
        }
    }

    @Test
    fun `should keep the shows and the trending list given migrating from 63 to 64`() {
        openSnapshot(version = 63).use { driver ->
            driver.addShows()

            migrateToVersion(driver, oldVersion = 63, newVersion = 64)

            driver.singleValue("SELECT name FROM tvshow") shouldBe "Show"
            driver.singleValue("SELECT name FROM trending_shows") shouldBe "Show"
        }
    }

    @Test
    fun `should forget the upcoming requests given migrating from 63 to 64`() {
        openSnapshot(version = 63).use { driver ->
            driver.run(
                "INSERT INTO last_requests (entity_id, request_type, timestamp) VALUES (9, 'UPCOMING_SHOWS', 1), (9, 'TRENDING_SHOWS', 1)",
            )

            migrateToVersion(driver, oldVersion = 63, newVersion = 64)

            driver.singleValue("SELECT group_concat(request_type) FROM last_requests") shouldBe "TRENDING_SHOWS"
        }
    }

    private fun SqlDriver.addShows() {
        run("INSERT INTO tvshow (id, tmdb_id, name, overview, ratings, vote_count) VALUES (1, 100, 'Show', '', 0, 0)")
        run("INSERT INTO trending_shows (show_id, tmdb_id, page, name, position) VALUES (1, 100, 1, 'Show', 1)")
        run("INSERT INTO upcoming_shows (show_id, tmdb_id, page, name) VALUES (1, 100, 1, 'Show')")
    }

    private fun SqlDriver.run(sql: String) {
        execute(identifier = null, sql = sql, parameters = 0)
    }

    private fun SqlDriver.singleValue(sql: String): String? = executeQuery(
        identifier = null,
        sql = sql,
        parameters = 0,
        binders = null,
        mapper = { cursor ->
            cursor.next()
            QueryResult.Value(cursor.getString(0))
        },
    ).value
}
