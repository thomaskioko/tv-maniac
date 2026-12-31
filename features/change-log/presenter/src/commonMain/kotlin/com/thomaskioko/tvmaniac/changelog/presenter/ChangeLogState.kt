package com.thomaskioko.tvmaniac.changelog.presenter

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class ChangeLogState(
    val title: String = "",
    val backLabel: String = "",
    val releases: ImmutableList<ChangeLogRelease> = persistentListOf(),
)

public data class ChangeLogRelease(
    val version: String,
    val date: String,
    val latestLabel: String?,
    val changes: ImmutableList<ChangeLogEntry>,
)

public data class ChangeLogEntry(
    val kind: ChangeLogKind,
    val kindLabel: String,
    val title: String,
    val subtitle: String,
)

public enum class ChangeLogKind { New, Improved, Fixed }
