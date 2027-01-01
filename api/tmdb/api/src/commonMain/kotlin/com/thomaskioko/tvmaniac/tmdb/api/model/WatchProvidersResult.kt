package com.thomaskioko.tvmaniac.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class WatchProvidersResult(
    @SerialName("id") val id: Int,
    @SerialName("results") val results: Map<String, CountryWatchProviders> = emptyMap(),
)

@Serializable
public data class CountryWatchProviders(
    @SerialName("link") val link: String? = null,
    @SerialName("flatrate") val flatrate: List<WatchProviderEntry> = emptyList(),
    @SerialName("free") val free: List<WatchProviderEntry> = emptyList(),
    @SerialName("ads") val ads: List<WatchProviderEntry> = emptyList(),
)

@Serializable
public data class WatchProviderEntry(
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("provider_id") val providerId: Int,
    @SerialName("provider_name") val providerName: String,
    @SerialName("display_priority") val displayPriority: Int? = null,
)
