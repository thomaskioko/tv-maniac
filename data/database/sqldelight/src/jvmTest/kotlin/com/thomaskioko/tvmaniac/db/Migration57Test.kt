package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.enableForeignKeys
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration57Test {

    @Test
    fun `should remove the credits with their person given migrating from 57 to 58`() {
        openSnapshot(version = 57).use { driver ->
            migrateToVersion(driver = driver, oldVersion = 57, newVersion = 58)
            driver.enableForeignKeys()
            driver.run("INSERT INTO person (id, name) VALUES (10, 'Person')")
            driver.run("INSERT INTO person_show_credits (person_id, show_tmdb_id, title) VALUES (10, 1, 'Show')")

            driver.run("DELETE FROM person WHERE id = 10")

            driver.count("person_show_credits") shouldBe 0L
        }
    }

    @Test
    fun `should keep the credits given a stored person is saved again after migrating from 57 to 58`() {
        openSnapshot(version = 57).use { driver ->
            migrateToVersion(driver = driver, oldVersion = 57, newVersion = 58)
            driver.enableForeignKeys()
            val database = DatabaseFactory(driver).createDatabase()
            database.personQueries.upsertPerson(person("First name"))
            driver.run("INSERT INTO person_show_credits (person_id, show_tmdb_id, title) VALUES (10, 1, 'Show')")

            database.personQueries.upsertPerson(person("Second name"))

            database.personQueries.person(Id(10)).executeAsOne().name shouldBe "Second name"
            driver.count("person_show_credits") shouldBe 1L
        }
    }
}

private fun person(name: String) = Person(
    id = Id(10),
    name = name,
    biography = null,
    birthday = null,
    deathday = null,
    place_of_birth = null,
    profile_path = null,
    known_for_department = null,
)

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
