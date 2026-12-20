package com.thomaskioko.tvmaniac.genreshows.nav.model

import kotlinx.serialization.Serializable

@Serializable
public enum class GenreShowsListType {
    POPULAR,
    TRENDING,
    TOP_RATED,
    MOST_WATCHED,
}

@Serializable
public data class GenreShowsParam(
    val slug: String,
    val name: String,
    val category: GenreShowsListType,
)
