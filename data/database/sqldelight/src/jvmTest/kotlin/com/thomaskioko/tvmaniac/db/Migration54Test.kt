package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.insertTvshow
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import com.thomaskioko.tvmaniac.db.util.viewNames
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration54Test {

    @Test
    fun `should create the show_tracked view given migrating from 54 to 55`() {
        openSnapshot(version = 54).use { driver ->
            migrateToVersion(driver = driver, oldVersion = 54, newVersion = 55)

            driver.viewNames() shouldContain "show_tracked"
        }
    }

    @Test
    fun `should mark a watched show as tracked and a dropped show as not tracked given migrating from 54 to 55`() {
        openSnapshot(version = 54).use { driver ->
            driver.insertTvshow(traktId = 1L, tmdbId = 1L)
            driver.insertTvshow(traktId = 2L, tmdbId = 2L)
            listOf(1L, 2L).forEach { tmdbId ->
                driver.execute(
                    identifier = null,
                    sql = """
                        INSERT INTO watched_episodes (show_id, season_number, episode_number, watched_at, pending_action)
                        VALUES ((SELECT id FROM tvshow WHERE tmdb_id = $tmdbId), 1, 1, 1000, 'NOTHING')
                    """.trimIndent(),
                    parameters = 0,
                )
            }
            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO dropped_shows (show_id, dropped_at, pending_action)
                    VALUES ((SELECT id FROM tvshow WHERE tmdb_id = 2), 1000, 'NOTHING')
                """.trimIndent(),
                parameters = 0,
            )

            migrateToVersion(driver = driver, oldVersion = 54, newVersion = 55)

            driver.inLibrary(tmdbId = 1L) shouldBe 1L
            driver.inLibrary(tmdbId = 2L) shouldBe 0L
        }
    }
}

private fun SqlDriver.inLibrary(tmdbId: Long): Long = executeQuery(
    identifier = null,
    sql = """
        SELECT show_tracked.in_library FROM show_tracked
        INNER JOIN tvshow ON tvshow.id = show_tracked.show_id
        WHERE tvshow.tmdb_id = $tmdbId
    """.trimIndent(),
    parameters = 0,
    binders = null,
    mapper = { cursor ->
        cursor.next()
        QueryResult.Value(cursor.getLong(0) ?: -1L)
    },
).value
