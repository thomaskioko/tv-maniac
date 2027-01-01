package com.thomaskioko.tvmaniac.showdetails.ui.section

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.title_similar
import com.thomaskioko.tvmaniac.presenter.showdetails.similar.ShowDetailsSimilarAction
import com.thomaskioko.tvmaniac.presenter.showdetails.similar.ShowDetailsSimilarPresenter
import com.thomaskioko.tvmaniac.presenter.showdetails.similar.ShowDetailsSimilarShowClicked
import com.thomaskioko.tvmaniac.presenter.showdetails.similar.ShowDetailsSimilarState
import com.thomaskioko.tvmaniac.showdetails.ui.previewSimilarState
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags

@Composable
internal fun ShowDetailsSimilarSection(presenter: ShowDetailsSimilarPresenter) {
    val state by presenter.state.collectAsState()
    ShowDetailsSimilarSection(state = state, onAction = presenter::dispatch)
}

@Composable
internal fun ShowDetailsSimilarSection(
    state: ShowDetailsSimilarState,
    onAction: (ShowDetailsSimilarAction) -> Unit,
) {
    ShowsRowSection(
        title = MR.strings.title_similar.resolve(LocalContext.current),
        modifier = Modifier.testTag(ShowDetailsTestTags.SIMILAR_SHOWS_LIST_TEST_TAG),
        shows = state.similarShows,
        onShowClicked = { showId -> onAction(ShowDetailsSimilarShowClicked(showId)) },
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsSimilarSectionPreview() {
    ShowDetailsSimilarSection(
        state = previewSimilarState,
        onAction = {},
    )
}
