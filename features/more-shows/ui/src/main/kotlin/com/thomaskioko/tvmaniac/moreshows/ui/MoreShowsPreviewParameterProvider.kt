package com.thomaskioko.tvmaniac.moreshows.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.paging.PagingData
import com.thomaskioko.tvmaniac.moreshows.presentation.MoreShowsState
import com.thomaskioko.tvmaniac.moreshows.presentation.TvShow
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.flowOf

public val showList: PersistentList<TvShow> = List(6) { index ->
    TvShow(
        showId = index + 1L,
        title = "Loki",
        posterImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
        year = "202$index".takeIf { index > 0 },
    )
}
    .toPersistentList()

internal val monthShows: PersistentList<TvShow> = persistentListOf(
    TvShow(showId = 1, title = "Lanterns", inLibrary = true, date = "Jan 15"),
    TvShow(showId = 2, title = "The Night Manager", date = "Jan 18"),
)

internal class MoreShowsPreviewParameterProvider : PreviewParameterProvider<MoreShowsState> {
    override val values: Sequence<MoreShowsState>
        get() {
            return sequenceOf(
                MoreShowsState(
                    categoryTitle = "January 2027",
                    pagingDataFlow = flowOf(PagingData.from(monthShows)),
                ),
                MoreShowsState(
                    categoryTitle = "Popular",
                    pagingDataFlow = flowOf(PagingData.from(showList)),
                ),
                MoreShowsState(
                    categoryTitle = "Popular",
                    errorMessage = "Couldn't load shows. Can't reach TMDB. Check your connection and try again.",
                ),
            )
        }
}
