package com.thomaskioko.tvmaniac.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.thomaskioko.tvmaniac.db.util.migrateToVersion
import com.thomaskioko.tvmaniac.db.util.openSnapshot
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class Migration62Test {

    @Test
    fun `should save a watch provider with its country and offers given migrating from 62 to 63`() {
        openSnapshot(version = 62).use { driver ->
            migrateToVersion(driver, oldVersion = 62, newVersion = 63)

            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO watch_providers (id, tmdb_id, show_id, logo_path, name, country, offer_types, display_order)
                    VALUES (8, 1000, 1, NULL, 'Netflix', 'DE', 'FREE,ADS', 2)
                """.trimIndent(),
                parameters = 0,
            )

            driver.singleValue("SELECT country || ' ' || offer_types || ' ' || display_order FROM watch_providers") shouldBe
                "DE FREE,ADS 2"
        }
    }

    @Test
    fun `should forget the watch provider requests given migrating from 62 to 63`() {
        openSnapshot(version = 62).use { driver ->
            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO last_requests (entity_id, request_type, timestamp)
                    VALUES (1000, 'WATCH_PROVIDERS', 1), (1000, 'SHOW_DETAILS', 1)
                """.trimIndent(),
                parameters = 0,
            )

            migrateToVersion(driver, oldVersion = 62, newVersion = 63)

            driver.singleValue("SELECT group_concat(request_type) FROM last_requests") shouldBe "SHOW_DETAILS"
        }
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
