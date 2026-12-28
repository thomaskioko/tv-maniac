package com.thomaskioko.tvmaniac.db

import android.app.Application
import android.os.Build
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.requery.android.database.sqlite.RequerySQLiteOpenHelperFactory

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class AndroidDatabaseDriverBuilder(
    private val application: Application,
) : DatabaseDriverBuilder {

    override fun build(): SqlDriver = AndroidSqliteDriver(
        schema = TvManiacDatabase.Schema,
        context = application,
        name = DATABASE_NAME,
        factory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            FrameworkSQLiteOpenHelperFactory()
        } else {
            RequerySQLiteOpenHelperFactory()
        },
        callback = object : AndroidSqliteDriver.Callback(TvManiacDatabase.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.enableWriteAheadLogging()
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                db.setForeignKeyConstraintsEnabled(true)
            }
        },
    )

    override fun deleteDatabase() {
        application.deleteDatabase(DATABASE_NAME)
    }
}
