package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration60Test {

    @Test
    fun `should keep the saved shows with no artwork given migrating from 60 to 61`() {
        openSnapshot(version = 60).use { driver ->
            driver.addShow()

            migrateToVersion(driver = driver, oldVersion = 60, newVersion = 61)

            driver.long("SELECT COUNT(*) FROM tvshow WHERE name = 'Show'") shouldBe 1L
            driver.long("SELECT COUNT(*) FROM tvshow WHERE logo_path IS NULL AND textless_poster_path IS NULL") shouldBe 1L
            driver.long("SELECT artwork_checked FROM tvshow WHERE tmdb_id = 100") shouldBe 0L
        }
    }

    @Test
    fun `should delete only the saved show details requests given migrating from 60 to 61`() {
        openSnapshot(version = 60).use { driver ->
            driver.addRequest(requestType = "SHOW_DETAILS")
            driver.addRequest(requestType = "SEASON_DETAILS")

            migrateToVersion(driver = driver, oldVersion = 60, newVersion = 61)

            driver.long("SELECT COUNT(*) FROM last_requests WHERE request_type = 'SHOW_DETAILS'") shouldBe 0L
            driver.long("SELECT COUNT(*) FROM last_requests WHERE request_type = 'SEASON_DETAILS'") shouldBe 1L
        }
    }
}

private fun SqlDriver.addShow() {
    run("INSERT INTO tvshow (id, tmdb_id, name, overview, ratings, vote_count) VALUES (1, 100, 'Show', '', 0, 0)")
}

private fun SqlDriver.addRequest(requestType: String) {
    run("INSERT INTO last_requests (entity_id, request_type, timestamp) VALUES (100, '$requestType', 1000)")
}

private fun SqlDriver.run(sql: String) {
    execute(identifier = null, sql = sql, parameters = 0)
}

private fun SqlDriver.long(sql: String): Long? = executeQuery(
    identifier = null,
    sql = sql,
    parameters = 0,
    binders = null,
    mapper = { cursor ->
        cursor.next()
        QueryResult.Value(cursor.getLong(0))
    },
).value
