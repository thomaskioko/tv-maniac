package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.columnNames
import com.thomaskioko.tvmaniac.db.util.insertTvshow
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import com.thomaskioko.tvmaniac.db.util.tableNames
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration53Test {

    @Test
    fun `should create the dropped_shows table given migrating from 53 to 54`() {
        openSnapshot(version = 53).use { driver ->
            migrateToVersion(driver, oldVersion = 53, newVersion = 54)

            driver.tableNames() shouldContain "dropped_shows"
            driver.columnNames("dropped_shows") shouldContainAll setOf(
                "id",
                "show_id",
                "dropped_at",
                "pending_action",
            )
        }
    }

    @Test
    fun `should keep a followed show given migrating from 53 to 54`() {
        openSnapshot(version = 53).use { driver ->
            driver.insertTvshow(traktId = 1L, tmdbId = 1L)
            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO followed_shows (show_id, tmdb_id, followed_at, pending_action)
                    VALUES ((SELECT id FROM tvshow WHERE tmdb_id = 1), 1, 1700000000000, 'UPLOAD')
                """.trimIndent(),
                parameters = 0,
            )

            migrateToVersion(driver, oldVersion = 53, newVersion = 54)

            driver.count("SELECT COUNT(*) FROM followed_shows WHERE pending_action = 'UPLOAD'") shouldBe 1L
            driver.count("SELECT COUNT(*) FROM tvshow") shouldBe 1L
        }
    }

    @Test
    fun `should store a dropped show given migrating from 53 to 54`() {
        openSnapshot(version = 53).use { driver ->
            driver.insertTvshow(traktId = 1L, tmdbId = 1L)
            migrateToVersion(driver, oldVersion = 53, newVersion = 54)

            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO dropped_shows (show_id, dropped_at, pending_action)
                    VALUES ((SELECT id FROM tvshow WHERE tmdb_id = 1), 1700000000000, 'UPLOAD')
                """.trimIndent(),
                parameters = 0,
            )

            driver.count("SELECT COUNT(*) FROM dropped_shows WHERE pending_action = 'UPLOAD'") shouldBe 1L
        }
    }
}

private fun SqlDriver.count(sql: String): Long = executeQuery(
    identifier = null,
    sql = sql,
    parameters = 0,
    binders = null,
    mapper = { cursor ->
        cursor.next()
        QueryResult.Value(cursor.getLong(0) ?: 0L)
    },
).value
