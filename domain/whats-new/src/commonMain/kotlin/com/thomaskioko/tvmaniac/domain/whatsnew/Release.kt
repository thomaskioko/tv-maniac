package com.thomaskioko.tvmaniac.domain.whatsnew

import kotlinx.datetime.LocalDate

public enum class ChangeType { New, Improved, Fixed }

public data class Change(val type: ChangeType, val title: String, val description: String)

public data class Release(val version: String, val date: LocalDate, val changes: List<Change>)
