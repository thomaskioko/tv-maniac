package com.thomaskioko.tvmaniac.episodetracking.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thomaskioko.tvmaniac.compose.components.FilledTextButton
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.episodetracking.presenter.MarkConfirmationAction
import com.thomaskioko.tvmaniac.episodetracking.presenter.MarkConfirmationPresenter
import com.thomaskioko.tvmaniac.episodetracking.presenter.MarkConfirmationState
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import io.github.thomaskioko.codegen.annotations.SheetUi

@SheetUi(presenter = MarkConfirmationPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun MarkConfirmationSheet(
    presenter: MarkConfirmationPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = { presenter.dispatch(MarkConfirmationAction.Dismissed) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        MarkConfirmationContent(state = state, onAction = presenter::dispatch)
    }
}

@Composable
internal fun MarkConfirmationContent(
    state: MarkConfirmationState,
    onAction: (MarkConfirmationAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .testTag(EpisodeActionsTestTags.CONFIRMATION_SHEET),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(TvManiacSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        ) {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(EpisodeActionsTestTags.CONFIRMATION_TITLE),
            )

            Text(
                text = state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(bottom = TvManiacSpacing.xSmall)
                    .testTag(EpisodeActionsTestTags.CONFIRMATION_MESSAGE),
            )

            FilledTextButton(
                onClick = { onAction(MarkConfirmationAction.Confirmed) },
                enabled = state.isConfirmEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(EpisodeActionsTestTags.CONFIRMATION_CONFIRM),
                shape = MaterialTheme.shapes.medium,
                buttonColors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.secondary,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .size(24.dp)
                            .testTag(EpisodeActionsTestTags.CONFIRMATION_LOADING),
                    )
                } else {
                    Text(text = state.confirmLabel, style = MaterialTheme.typography.labelLarge)
                }
            }

            TextButton(
                onClick = { onAction(MarkConfirmationAction.Dismissed) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(EpisodeActionsTestTags.CONFIRMATION_CANCEL),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = state.cancelLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        key(state.error?.id) {
            TvManiacSnackBarHost(
                message = state.error?.message,
                messageId = state.error?.id,
                modifier = Modifier.matchParentSize(),
                onDismiss = { state.error?.let { onAction(MarkConfirmationAction.MessageShown(it.id)) } },
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun MarkConfirmationPreview(
    @PreviewParameter(MarkConfirmationPreviewProvider::class) state: MarkConfirmationState,
) {
    MarkConfirmationContent(state = state, onAction = {})
}
