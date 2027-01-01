package com.thomaskioko.tvmaniac.tmdb.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class ShowImagesResponse(
    @SerialName("logos") val logos: List<ShowImageResponse> = emptyList(),
    @SerialName("posters") val posters: List<ShowImageResponse> = emptyList(),
)

@Serializable
public data class ShowImageResponse(
    @SerialName("file_path") val filePath: String,
    @SerialName("iso_639_1") val language: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
)

public fun ShowImagesResponse.logoFilePath(): String? =
    logos.highestRatedFilePath(language = "en") ?: logos.highestRatedFilePath(language = null)

public fun ShowImagesResponse.textlessPosterFilePath(): String? = posters.highestRatedFilePath(language = null)

private fun List<ShowImageResponse>.highestRatedFilePath(language: String?): String? {
    val filePath = filter { it.language == language }.maxByOrNull { it.voteAverage }?.filePath ?: return null
    return if (filePath.endsWith(".svg")) filePath.removeSuffix(".svg") + ".png" else filePath
}
