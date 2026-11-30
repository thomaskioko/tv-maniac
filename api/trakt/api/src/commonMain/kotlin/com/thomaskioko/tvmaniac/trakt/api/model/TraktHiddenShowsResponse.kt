package com.thomaskioko.tvmaniac.trakt.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class TraktAddHiddenShowsResponse(
    @SerialName("added") val added: TraktAddedShowsResponse,
    @SerialName("not_found") val notFound: TraktNotFoundShowsResponse,
)

@Serializable
public data class TraktRemoveHiddenShowsResponse(
    @SerialName("deleted") val deleted: TraktDeletedShowsResponse,
    @SerialName("not_found") val notFound: TraktNotFoundShowsResponse,
)
