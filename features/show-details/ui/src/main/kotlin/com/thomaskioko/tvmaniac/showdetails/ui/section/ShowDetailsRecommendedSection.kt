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
import com.thomaskioko.tvmaniac.i18n.title_recommended
import com.thomaskioko.tvmaniac.presenter.showdetails.recommended.ShowDetailsRecommendedAction
import com.thomaskioko.tvmaniac.presenter.showdetails.recommended.ShowDetailsRecommendedPresenter
import com.thomaskioko.tvmaniac.presenter.showdetails.recommended.ShowDetailsRecommendedShowClicked
import com.thomaskioko.tvmaniac.presenter.showdetails.recommended.ShowDetailsRecommendedState
import com.thomaskioko.tvmaniac.showdetails.ui.previewRecommendedState
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags

@Composable
internal fun ShowDetailsRecommendedSection(presenter: ShowDetailsRecommendedPresenter) {
    val state by presenter.state.collectAsState()
    ShowDetailsRecommendedSection(state = state, onAction = presenter::dispatch)
}

@Composable
internal fun ShowDetailsRecommendedSection(
    state: ShowDetailsRecommendedState,
    onAction: (ShowDetailsRecommendedAction) -> Unit,
) {
    ShowsRowSection(
        title = MR.strings.title_recommended.resolve(LocalContext.current),
        modifier = Modifier.testTag(ShowDetailsTestTags.RECOMMENDED_SHOWS_LIST_TEST_TAG),
        shows = state.recommendedShows,
        onShowClicked = { showId -> onAction(ShowDetailsRecommendedShowClicked(showId)) },
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsRecommendedSectionPreview() {
    ShowDetailsRecommendedSection(
        state = previewRecommendedState,
        onAction = {},
    )
}
