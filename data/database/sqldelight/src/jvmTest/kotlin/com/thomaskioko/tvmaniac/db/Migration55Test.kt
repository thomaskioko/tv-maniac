package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.insertTvshow
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration55Test {

    @Test
    fun `should keep the newest row of each person given duplicate show cast when migrating from 55 to 56`() {
        openSnapshot(version = 55).use { driver ->
            driver.insertTvshow(traktId = 1L, tmdbId = 1L)
            driver.insertTvshow(traktId = 2L, tmdbId = 2L)
            driver.insertShowCast(personId = 10L, showTmdbId = 1L, characterName = "Old")
            driver.insertShowCast(personId = 11L, showTmdbId = 1L, characterName = "Other person")
            driver.insertShowCast(personId = 10L, showTmdbId = 1L, characterName = "New")
            driver.insertShowCast(personId = 10L, showTmdbId = 2L, characterName = "Other show")

            migrateToVersion(driver = driver, oldVersion = 55, newVersion = 56)

            driver.characterNames() shouldBe listOf("New", "Other person", "Other show")
        }
    }

    @Test
    fun `should keep season cast given the same person has duplicate show cast when migrating from 55 to 56`() {
        openSnapshot(version = 55).use { driver ->
            driver.insertTvshow(traktId = 1L, tmdbId = 1L)
            driver.insertShowCast(personId = 10L, showTmdbId = 1L, characterName = "In season", seasonId = 5L)
            driver.insertShowCast(personId = 10L, showTmdbId = 1L, characterName = "Old")
            driver.insertShowCast(personId = 10L, showTmdbId = 1L, characterName = "New")

            migrateToVersion(driver = driver, oldVersion = 55, newVersion = 56)

            driver.characterNames() shouldBe listOf("In season", "New")
        }
    }

    @Test
    fun `should replace a person given their show cast is written again after migrating from 55 to 56`() {
        openSnapshot(version = 55).use { driver ->
            driver.insertTvshow(traktId = 1L, tmdbId = 1L)
            migrateToVersion(driver = driver, oldVersion = 55, newVersion = 56)

            driver.insertShowCast(personId = 10L, showTmdbId = 1L, characterName = "Old")
            driver.insertShowCast(personId = 10L, showTmdbId = 1L, characterName = "New")

            driver.characterNames() shouldBe listOf("New")
        }
    }
}

private fun SqlDriver.insertShowCast(personId: Long, showTmdbId: Long, characterName: String, seasonId: Long? = null) {
    execute(
        identifier = null,
        sql = """
            INSERT OR REPLACE INTO casts (id, show_id, season_id, name, character_name)
            VALUES ($personId, (SELECT id FROM tvshow WHERE tmdb_id = $showTmdbId), $seasonId, 'Actor', '$characterName')
        """.trimIndent(),
        parameters = 0,
    )
}

private fun SqlDriver.characterNames(): List<String> = executeQuery(
    identifier = null,
    sql = "SELECT character_name FROM casts ORDER BY character_name",
    parameters = 0,
    binders = null,
    mapper = { cursor ->
        val names = mutableListOf<String>()
        while (cursor.next().value) {
            cursor.getString(0)?.let(names::add)
        }
        QueryResult.Value(names.toList())
    },
).value
