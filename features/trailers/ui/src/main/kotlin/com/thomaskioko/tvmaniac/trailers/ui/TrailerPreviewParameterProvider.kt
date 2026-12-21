package com.thomaskioko.tvmaniac.trailers.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.presenter.trailers.TrailerError
import com.thomaskioko.tvmaniac.presenter.trailers.TrailersContent
import com.thomaskioko.tvmaniac.presenter.trailers.TrailersState
import com.thomaskioko.tvmaniac.presenter.trailers.model.Trailer
import kotlinx.collections.immutable.toPersistentList

private val trailersList = List(4) { index ->
    Trailer(
        showId = 1232,
        key = "er_$index",
        name = "Trailer Name",
        youtubeThumbnailUrl = "",
    )
}
    .toPersistentList()

internal class TrailerPreviewParameterProvider : PreviewParameterProvider<TrailersState> {
    override val values: Sequence<TrailersState>
        get() {
            return sequenceOf(
                TrailersContent(
                    title = "Trailers",
                    moreTrailersTitle = "More Trailers",
                    trailersList = trailersList,
                ),
                TrailerError(
                    title = "Trailers",
                    errorMessage = "Couldn't load trailers. Can't reach TMDB. Check your connection and try again.",
                    retryLabel = "Retry",
                ),
            )
        }
}
