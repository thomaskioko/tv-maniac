package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.enableForeignKeys
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration58Test {

    @Test
    fun `should keep the stored rows given migrating from 58 to 59`() {
        openSnapshot(version = 58).use { driver ->
            driver.addEpisode()

            migrateToVersion(driver = driver, oldVersion = 58, newVersion = 59)

            driver.count("tvshow") shouldBe 1L
            driver.count("season") shouldBe 1L
            driver.count("episode") shouldBe 1L
            driver.count("episode_credit") shouldBe 0L
        }
    }

    @Test
    fun `should remove the credits with their episode given migrating from 58 to 59`() {
        openSnapshot(version = 58).use { driver ->
            migrateToVersion(driver = driver, oldVersion = 58, newVersion = 59)
            driver.enableForeignKeys()
            driver.addEpisode()
            driver.run("INSERT INTO episode_credit (episode_id, person_id, kind, name, role) VALUES (3, 10, 'CREW', 'Person', 'Director')")

            driver.run("DELETE FROM episode WHERE id = 3")

            driver.count("episode_credit") shouldBe 0L
        }
    }
}

private fun SqlDriver.addEpisode() {
    run("INSERT INTO tvshow (id, tmdb_id, name, overview, ratings, vote_count) VALUES (1, 100, 'Show', '', 0, 0)")
    run("INSERT INTO season (id, show_id, season_number, title, episode_count) VALUES (2, 1, 1, 'Season 1', 1)")
    run(
        "INSERT INTO episode (id, season_id, show_id, episode_number, title, overview, vote_count, ratings) " +
            "VALUES (3, 2, 1, 1, 'Pilot', '', 0, 0)",
    )
}

private fun SqlDriver.run(sql: String) {
    execute(identifier = null, sql = sql, parameters = 0)
}

private fun SqlDriver.count(table: String): Long = executeQuery(
    identifier = null,
    sql = "SELECT COUNT(*) FROM $table",
    parameters = 0,
    binders = null,
    mapper = { cursor ->
        cursor.next()
        QueryResult.Value(cursor.getLong(0) ?: 0L)
    },
).value
