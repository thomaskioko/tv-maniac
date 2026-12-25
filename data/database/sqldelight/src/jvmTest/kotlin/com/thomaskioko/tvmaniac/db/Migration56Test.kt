package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.insertTvshow
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration56Test {

    @Test
    fun `should keep the stored cast with no episode count given migrating from 56 to 57`() {
        openSnapshot(version = 56).use { driver ->
            driver.insertTvshow(traktId = 1L, tmdbId = 1L)
            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO casts (id, show_id, name, character_name)
                    VALUES (10, (SELECT id FROM tvshow WHERE tmdb_id = 1), 'Actor', 'Hero')
                """.trimIndent(),
                parameters = 0,
            )

            migrateToVersion(driver = driver, oldVersion = 56, newVersion = 57)

            driver.strings("SELECT name || ' ' || IFNULL(episode_count, 'none') || ' ' || display_order FROM casts") shouldBe
                listOf("Actor none 0")
        }
    }

    @Test
    fun `should store a person once for each crew department given migrating from 56 to 57`() {
        openSnapshot(version = 56).use { driver ->
            driver.insertTvshow(traktId = 1L, tmdbId = 1L)

            migrateToVersion(driver = driver, oldVersion = 56, newVersion = 57)

            listOf("Directing", "Writing", "Writing").forEach { department ->
                driver.execute(
                    identifier = null,
                    sql = """
                        INSERT OR REPLACE INTO crew (person_id, show_id, department, name, job)
                        VALUES (10, (SELECT id FROM tvshow WHERE tmdb_id = 1), '$department', 'Person', 'Job')
                    """.trimIndent(),
                    parameters = 0,
                )
            }
            driver.strings("SELECT department FROM crew ORDER BY department") shouldBe listOf("Directing", "Writing")
        }
    }
}

private fun SqlDriver.strings(sql: String): List<String> = executeQuery(
    identifier = null,
    sql = sql,
    parameters = 0,
    binders = null,
    mapper = { cursor ->
        val values = mutableListOf<String>()
        while (cursor.next().value) {
            cursor.getString(0)?.let(values::add)
        }
        QueryResult.Value(values.toList())
    },
).value
