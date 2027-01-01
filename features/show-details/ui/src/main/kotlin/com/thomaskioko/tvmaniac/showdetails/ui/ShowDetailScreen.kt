package com.thomaskioko.tvmaniac.showdetails.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.EmptyStateView
import com.thomaskioko.tvmaniac.compose.components.GlassHeaderDefaults
import com.thomaskioko.tvmaniac.compose.components.RefreshCollapsableTopAppBar
import com.thomaskioko.tvmaniac.compose.components.SnackBarStyle
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TintedPage
import com.thomaskioko.tvmaniac.compose.components.TvManiacAlertDialog
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.actionIconWhen
import com.thomaskioko.tvmaniac.compose.extensions.copy
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_navigate_back
import com.thomaskioko.tvmaniac.i18n.dialog_button_no
import com.thomaskioko.tvmaniac.i18n.dialog_button_yes
import com.thomaskioko.tvmaniac.i18n.error_generic
import com.thomaskioko.tvmaniac.i18n.generic_retry
import com.thomaskioko.tvmaniac.i18n.label_action_watch_again
import com.thomaskioko.tvmaniac.i18n.label_watch_again_confirm_message
import com.thomaskioko.tvmaniac.i18n.label_watch_again_confirm_title
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.presenter.showdetails.ShowDetailsAction
import com.thomaskioko.tvmaniac.presenter.showdetails.ShowDetailsBackClicked
import com.thomaskioko.tvmaniac.presenter.showdetails.ShowDetailsMessageShown
import com.thomaskioko.tvmaniac.presenter.showdetails.ShowDetailsPresenter
import com.thomaskioko.tvmaniac.presenter.showdetails.ShowDetailsReload
import com.thomaskioko.tvmaniac.presenter.showdetails.ShowDetailsState
import com.thomaskioko.tvmaniac.presenter.showdetails.header.MarkShowWatchedConfirmed
import com.thomaskioko.tvmaniac.presenter.showdetails.header.MarkShowWatchedDismissed
import com.thomaskioko.tvmaniac.presenter.showdetails.header.ShowDetailsHeaderAction
import com.thomaskioko.tvmaniac.presenter.showdetails.header.ShowDetailsHeaderState
import com.thomaskioko.tvmaniac.presenter.showdetails.header.WatchAgainConfirmed
import com.thomaskioko.tvmaniac.presenter.showdetails.header.WatchAgainDismissed
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsCastSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsHeaderSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsProvidersSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsRecommendedSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSeasonEpisodesSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSimilarSection
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsTrailersSection
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.github.thomaskioko.codegen.annotations.ScreenUi

@ScreenUi(presenter = ShowDetailsPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun ShowDetailsScreen(
    presenter: ShowDetailsPresenter,
    modifier: Modifier = Modifier,
) {
    val hostState by presenter.state.collectAsState()
    val headerState by presenter.headerPresenter.state.collectAsState()
    val listState = rememberLazyListState()

    ShowDetailsPage(
        hostState = hostState,
        headerState = headerState,
        listState = listState,
        onHostAction = presenter::dispatch,
        onHeaderAction = { presenter.headerPresenter.dispatch(it) },
        modifier = modifier,
    ) {
        item(key = "header") {
            ShowDetailsHeaderSection(presenter = presenter.headerPresenter)
        }
        item(key = "providers") {
            ShowDetailsProvidersSection(presenter = presenter.providersPresenter)
        }
        item(key = "season_episodes") {
            ShowDetailsSeasonEpisodesSection(
                presenter = presenter.seasonsEpisodesPresenter,
                status = headerState.status,
            )
        }
        item(key = "trailers") {
            ShowDetailsTrailersSection(presenter = presenter.trailersPresenter)
        }
        item(key = "casts") {
            ShowDetailsCastSection(presenter = presenter.castPresenter)
        }
        item(key = "similar") {
            ShowDetailsSimilarSection(presenter = presenter.similarPresenter)
        }
        item(key = "recommended") {
            ShowDetailsRecommendedSection(presenter = presenter.recommendedPresenter)
        }
        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(TvManiacSpacing.xxLarge))
        }
    }
}

@Composable
internal fun ShowDetailsPage(
    hostState: ShowDetailsState,
    headerState: ShowDetailsHeaderState,
    listState: LazyListState,
    onHostAction: (ShowDetailsAction) -> Unit,
    onHeaderAction: (ShowDetailsHeaderAction) -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    TintedPage(imageUrl = headerState.headerImageUrl) {
        ShowDetailsScaffold(
            hostState = hostState,
            title = headerState.title,
            isHeaderEmpty = headerState.tmdbId == 0L,
            listState = listState,
            onHostAction = onHostAction,
            modifier = modifier,
            content = content,
        )

        ShowDetailsDialogs(
            state = headerState,
            onAction = onHeaderAction,
        )
    }
}

@Composable
internal fun ShowDetailsDialogs(
    state: ShowDetailsHeaderState,
    onAction: (ShowDetailsHeaderAction) -> Unit,
) {
    if (state.showWatchAgainConfirmation) {
        TvManiacAlertDialog(
            title = MR.strings.label_watch_again_confirm_title.resolve(LocalContext.current),
            message = stringResource(MR.strings.label_watch_again_confirm_message.resourceId, state.title),
            confirmButtonText = MR.strings.label_action_watch_again.resolve(LocalContext.current),
            dismissButtonText = MR.strings.dialog_button_no.resolve(LocalContext.current),
            confirmButtonTestTag = ShowDetailsTestTags.WATCH_AGAIN_CONFIRM_TEST_TAG,
            onConfirm = { onAction(WatchAgainConfirmed) },
            onDismiss = { onAction(WatchAgainDismissed) },
        )
    }

    if (state.showMarkShowWatchedConfirmation) {
        TvManiacAlertDialog(
            title = state.markShowWatchedTitle,
            message = state.markShowWatchedMessage,
            confirmButtonText = MR.strings.dialog_button_yes.resolve(LocalContext.current),
            dismissButtonText = MR.strings.dialog_button_no.resolve(LocalContext.current),
            confirmButtonTestTag = ShowDetailsTestTags.MARK_SHOW_WATCHED_CONFIRM_TEST_TAG,
            onConfirm = { onAction(MarkShowWatchedConfirmed) },
            onDismiss = { onAction(MarkShowWatchedDismissed) },
        )
    }
}

@Composable
internal fun ShowDetailsScaffold(
    hostState: ShowDetailsState,
    title: String,
    isHeaderEmpty: Boolean,
    listState: LazyListState,
    onHostAction: (ShowDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) { contentPadding ->
        val showInlineError = !hostState.isRefreshing && isHeaderEmpty && hostState.message != null
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val logoBottom = GlassHeaderDefaults.logoBottom(maxWidth)

            LazyColumn(
                modifier = Modifier
                    .testTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
                    .fillMaxSize(),
                state = listState,
                contentPadding = contentPadding.copy(copyTop = false),
            ) {
                if (showInlineError) {
                    item(key = "error") {
                        EmptyStateView(
                            modifier = Modifier.padding(top = TvManiacSpacing.medium),
                            imageVector = Icons.Outlined.ErrorOutline,
                            title = hostState.message?.message ?: MR.strings.error_generic.resolve(LocalContext.current),
                            buttonText = MR.strings.generic_retry.resolve(LocalContext.current),
                            buttonTestTag = ShowDetailsTestTags.ERROR_RETRY_BUTTON_TEST_TAG,
                            onClick = { onHostAction(ShowDetailsReload) },
                        )
                    }
                } else {
                    content()
                }
            }

            RefreshCollapsableTopAppBar(
                listState = listState,
                isRefreshing = hostState.isRefreshing,
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = MR.strings.cd_navigate_back.resolve(LocalContext.current),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                },
                navIconModifier = Modifier.testTag(ShowDetailsTestTags.BACK_BUTTON_TEST_TAG),
                actionIcon = actionIconWhen(hostState.message == null) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag(ShowDetailsTestTags.REFRESH_BUTTON_TEST_TAG),
                    )
                },
                onNavIconClicked = { onHostAction(ShowDetailsBackClicked) },
                onActionIconClicked = { onHostAction(ShowDetailsReload) },
                firstItemPassHeight = logoBottom,
            )

            TvManiacSnackBarHost(
                message = if (showInlineError) null else hostState.message?.message,
                messageId = hostState.message?.id,
                style = SnackBarStyle.Error,
                onDismiss = { hostState.message?.let { onHostAction(ShowDetailsMessageShown(it.id)) } },
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsMarkShowWatchedDialogPreview() {
    ShowDetailsDialogs(
        state = previewHeaderStateMarkShowWatchedConfirm,
        onAction = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsScaffoldEmptyPreview() {
    ShowDetailsScaffold(
        hostState = previewHostState,
        title = "",
        isHeaderEmpty = true,
        listState = LazyListState(),
        onHostAction = {},
        content = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShowDetailsScaffoldErrorPreview() {
    ShowDetailsScaffold(
        hostState = previewHostStateWithMessage,
        title = "",
        isHeaderEmpty = true,
        listState = LazyListState(),
        onHostAction = {},
        content = {},
    )
}
