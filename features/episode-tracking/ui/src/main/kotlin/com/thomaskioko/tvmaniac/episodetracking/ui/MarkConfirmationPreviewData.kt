package com.thomaskioko.tvmaniac.episodetracking.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.episodetracking.presenter.MarkConfirmationState

internal val countState = MarkConfirmationState(
    title = "Mark this season watched?",
    message = "Mark 4 episodes as watched?",
    confirmLabel = "Mark 4",
    cancelLabel = "Cancel",
    isConfirmEnabled = true,
)

internal val loadingState = countState.copy(
    message = "",
    confirmLabel = "Mark watched",
    isLoading = true,
    isConfirmEnabled = false,
)

internal val zeroCountState = countState.copy(
    message = "You have watched every episode that has aired.",
    confirmLabel = "Mark watched",
    isConfirmEnabled = false,
)

internal val errorState = countState.copy(error = UiMessage(message = "Couldn't mark as watched. Try again.", id = 1L))

internal val countFailedState = errorState.copy(message = "", confirmLabel = "Mark watched")

internal class MarkConfirmationPreviewProvider : PreviewParameterProvider<MarkConfirmationState> {
    override val values: Sequence<MarkConfirmationState> = sequenceOf(
        countState,
        loadingState,
        zeroCountState,
        errorState,
        countFailedState,
    )
}
