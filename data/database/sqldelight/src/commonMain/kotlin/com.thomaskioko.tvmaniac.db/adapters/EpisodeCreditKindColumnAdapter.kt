package com.thomaskioko.tvmaniac.db.adapters

import app.cash.sqldelight.ColumnAdapter
import com.thomaskioko.tvmaniac.db.EpisodeCreditKind

public object EpisodeCreditKindColumnAdapter : ColumnAdapter<EpisodeCreditKind, String> {
    override fun decode(databaseValue: String): EpisodeCreditKind =
        EpisodeCreditKind.entries.first { it.columnValue == databaseValue }

    override fun encode(value: EpisodeCreditKind): String = value.columnValue
}
