package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration59Test {

    @Test
    fun `should keep the watches and find the last one without an episode id given migrating from 59 to 60`() {
        openSnapshot(version = 59).use { driver ->
            driver.addShowWithWatches()
            driver.long("SELECT last_watched_abs_number FROM shows_last_watched WHERE show_id = 1") shouldBe 1001L

            migrateToVersion(driver = driver, oldVersion = 59, newVersion = 60)

            driver.long("SELECT last_watched_abs_number FROM shows_last_watched WHERE show_id = 1") shouldBe 1002L
            driver.long("SELECT last_watched_at FROM shows_last_watched WHERE show_id = 1") shouldBe 2000L
            driver.long("SELECT COUNT(*) FROM watched_episodes") shouldBe 2L
        }
    }
}

private fun SqlDriver.addShowWithWatches() {
    run("INSERT INTO tvshow (id, tmdb_id, name, overview, ratings, vote_count) VALUES (1, 100, 'Show', '', 0, 0)")
    run("INSERT INTO season (id, show_id, season_number, title, episode_count) VALUES (2, 1, 1, 'Season 1', 2)")
    listOf(1, 2).forEach { number ->
        run(
            "INSERT INTO episode (id, season_id, show_id, episode_number, title, overview, vote_count, ratings) " +
                "VALUES (${2 + number}, 2, 1, $number, 'Episode $number', '', 0, 0)",
        )
    }
    run(
        "INSERT INTO watched_episodes (show_id, episode_id, season_number, episode_number, watched_at, pending_action) " +
            "VALUES (1, 3, 1, 1, 1000, 'NOTHING'), (1, NULL, 1, 2, 2000, 'NOTHING')",
    )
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
