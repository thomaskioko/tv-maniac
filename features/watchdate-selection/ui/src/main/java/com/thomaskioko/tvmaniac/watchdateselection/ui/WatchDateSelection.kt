package com.thomaskioko.tvmaniac.watchdateselection.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thomaskioko.tvmaniac.compose.components.FilledTextButton
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_dismiss
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.testtags.watchdateselection.WatchDateSelectionTestTags
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateOption
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateSelectionAction
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateSelectionPresenter
import com.thomaskioko.tvmaniac.watchdateselection.presenter.WatchDateSelectionState
import io.github.thomaskioko.codegen.annotations.SheetUi
import kotlinx.datetime.LocalDate

@SheetUi(presenter = WatchDateSelectionPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun WatchDateSelection(
    presenter: WatchDateSelectionPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { presenter.dispatch(WatchDateSelectionAction.Dismissed) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = sheetShape,
        dragHandle = null,
        modifier = modifier,
    ) {
        WatchDateSelectionContent(
            state = state,
            onAction = presenter::dispatch,
        )
    }
}

@Composable
internal fun WatchDateSelectionContent(
    state: WatchDateSelectionState,
    onAction: (WatchDateSelectionAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    Box(modifier = modifier, propagateMinConstraints = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .semantics { testTagsAsResourceId = true }
                .testTag(WatchDateSelectionTestTags.SHEET_TEST_TAG),
        ) {
            SheetGrabber()

            SheetHeader(
                state = state,
                onClose = { onAction(WatchDateSelectionAction.Dismissed) },
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                state.options.forEach { model ->
                    WatchDateOptionRow(
                        label = model.label,
                        detail = model.detail,
                        selected = model.option == state.selected,
                        enabled = model.isEnabled,
                        onClick = {
                            if (model.option == WatchDateOption.Picked) {
                                showDatePicker = true
                            } else {
                                onAction(WatchDateSelectionAction.OptionSelected(model.option))
                            }
                        },
                        modifier = Modifier.testTag(model.option.testTag),
                    )
                }
            }

            FilledTextButton(
                onClick = { onAction(WatchDateSelectionAction.Confirmed) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TvManiacSpacing.medium)
                    .heightIn(min = 48.dp)
                    .testTag(WatchDateSelectionTestTags.CONFIRM),
                shape = MaterialTheme.shapes.medium,
                buttonColors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
            ) {
                Text(text = state.confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        }

        key(state.error?.id) {
            TvManiacSnackBarHost(
                message = state.error?.message,
                messageId = state.error?.id,
                modifier = Modifier.matchParentSize(),
                onDismiss = { state.error?.let { onAction(WatchDateSelectionAction.MessageShown(it.id)) } },
            )
        }
    }

    PickerTheme {
        if (showDatePicker) {
            WatchDatePickerDialog(
                maxSelectableDate = remember { today() },
                onDismiss = { showDatePicker = false },
                onDateChosen = { date ->
                    showDatePicker = false
                    pickedDate = date
                },
            )
        }

        pickedDate?.let { date ->
            WatchTimePickerDialog(
                onDismiss = { pickedDate = null },
                onTimeChosen = { time ->
                    pickedDate = null
                    onAction(WatchDateSelectionAction.DatePicked(date = date, time = time))
                },
            )
        }
    }
}

@Composable
private fun SheetHeader(
    state: WatchDateSelectionState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = TvManiacSpacing.medium, end = TvManiacSpacing.xxSmall, bottom = TvManiacSpacing.xSmall),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
    ) {
        PosterCard(
            imageUrl = state.posterUrl,
            imageWidth = posterWidth,
            placeholderIconSize = 24.dp,
            modifier = Modifier.clearAndSetSemantics {},
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
        ) {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = state.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val currentWatchedAtLabel = state.currentWatchedAtLabel
            if (currentWatchedAtLabel != null) {
                Text(
                    text = currentWatchedAtLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag(WatchDateSelectionTestTags.CLOSE),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = MR.strings.cd_dismiss.resolve(context),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SheetGrabber(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = TvManiacSpacing.small),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)),
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WatchDateSelectionPreview(
    @PreviewParameter(WatchDateSelectionPreviewProvider::class) state: WatchDateSelectionState,
) {
    WatchDateSelectionContent(state = state, onAction = {})
}

private val posterWidth = 56.dp

private val WatchDateOption.testTag: String
    get() = when (this) {
        WatchDateOption.JustNow -> WatchDateSelectionTestTags.JUST_NOW
        WatchDateOption.ReleaseDate -> WatchDateSelectionTestTags.RELEASE_DATE
        WatchDateOption.SameAsPrevious -> WatchDateSelectionTestTags.SAME_AS_PREVIOUS
        WatchDateOption.Unknown -> WatchDateSelectionTestTags.UNKNOWN_DATE
        WatchDateOption.Picked -> WatchDateSelectionTestTags.OTHER_DATE
    }

private val sheetShape: CornerBasedShape
    @Composable get() = MaterialTheme.shapes.large.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp))
