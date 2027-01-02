package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration64Test {

    @Test
    fun `should keep the calendar rows with an air time given migrating from 64 to 65`() {
        openSnapshot(version = 64).use { driver ->
            driver.run(
                "INSERT INTO calendar_entry (show_id, season_number, episode_number, air_date, show_title, network) " +
                    "VALUES (1, 2, 3, 500, 'Show', 'AMC')",
            )

            migrateToVersion(driver, oldVersion = 64, newVersion = 65)

            driver.singleValue(
                "SELECT show_id || season_number || episode_number || air_date || show_title || network || has_air_time FROM calendar_entry",
            ) shouldBe "123500ShowAMC1"
            driver.singleValue("SELECT group_concat(name) FROM pragma_index_info('idx_calendar_air_date')") shouldBe "air_date"
        }
    }

    @Test
    fun `should clear only the calendar requests given migrating from 64 to 65`() {
        openSnapshot(version = 64).use { driver ->
            driver.run(
                "INSERT INTO last_requests (entity_id, request_type, timestamp) VALUES (9, 'CALENDAR_SHOWS', 1), (9, 'TRENDING_SHOWS', 1)",
            )

            migrateToVersion(driver, oldVersion = 64, newVersion = 65)

            driver.singleValue("SELECT group_concat(request_type) FROM last_requests") shouldBe "TRENDING_SHOWS"
        }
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
