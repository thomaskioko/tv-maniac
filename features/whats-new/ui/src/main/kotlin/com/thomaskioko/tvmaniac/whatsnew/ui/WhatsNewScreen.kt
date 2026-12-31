package com.thomaskioko.tvmaniac.whatsnew.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.thomaskioko.tvmaniac.compose.components.FilledTextButton
import com.thomaskioko.tvmaniac.compose.components.ScrimButton
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.testtags.whatsnew.WhatsNewTestTags
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewAction
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewHighlight
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewPresenter
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewState
import io.github.thomaskioko.codegen.annotations.SheetUi
import kotlin.math.roundToInt

private val MaxContentWidth = 500.dp
private const val WORK_SANS_CAP_HEIGHT = 0.66f
private const val CLOSE_CIRCLE_ALPHA = 0.12f

@SheetUi(presenter = WhatsNewPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun WhatsNewScreen(
    presenter: WhatsNewPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    WhatsNewDialog(state = state, onAction = presenter::dispatch, modifier = modifier)
}

@Composable
internal fun WhatsNewDialog(
    state: WhatsNewState,
    onAction: (WhatsNewAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appDensity = LocalDensity.current

    Dialog(
        onDismissRequest = { onAction(WhatsNewAction.Dismissed) },
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        CompositionLocalProvider(LocalDensity provides appDensity) {
            MatchWindowToScreen(title = state.title)

            WhatsNewScreen(
                state = state,
                onAction = onAction,
                modifier = modifier.semantics { testTagsAsResourceId = true },
            )
        }
    }
}

@Composable
@Suppress("DEPRECATION")
private fun MatchWindowToScreen(title: String) {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    val isLightScreen = MaterialTheme.colorScheme.background.luminance() > 0.5f

    SideEffect {
        window.setTitle(title)
        window.statusBarColor = Color.Transparent.toArgb()
        window.navigationBarColor = Color.Transparent.toArgb()
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = isLightScreen
            isAppearanceLightNavigationBars = isLightScreen
        }
    }
}

@Composable
internal fun WhatsNewScreen(
    state: WhatsNewState,
    onAction: (WhatsNewAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .testTag(WhatsNewTestTags.SCREEN_TEST_TAG),
    ) {
        Box(
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxSize(),
            ) {
                CloseButton(
                    label = state.closeLabel,
                    onClick = { onAction(WhatsNewAction.Dismissed) },
                    modifier = Modifier.align(Alignment.End),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = TvManiacSpacing.large),
                    verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.large),
                ) {
                    WhatsNewHeader(
                        title = state.title,
                        version = state.version,
                        modifier = Modifier.padding(vertical = TvManiacSpacing.large),
                    )

                    state.highlights.forEachIndexed { index, highlight ->
                        HighlightRow(
                            highlight = highlight,
                            modifier = Modifier.testTag(WhatsNewTestTags.highlight(index)),
                        )
                    }
                }

                WhatsNewFooter(
                    continueLabel = state.continueLabel,
                    settingsHint = state.settingsHint,
                    onContinueClicked = { onAction(WhatsNewAction.Dismissed) },
                )
            }
        }
    }
}

@Composable
private fun CloseButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconColor = MaterialTheme.colorScheme.onSurface

    Box(modifier = modifier.padding(horizontal = TvManiacSpacing.small, vertical = TvManiacSpacing.xxSmall)) {
        ScrimButton(
            onClick = onClick,
            containerColor = iconColor.copy(alpha = CLOSE_CIRCLE_ALPHA),
            modifier = Modifier.testTag(WhatsNewTestTags.CLOSE_BUTTON_TEST_TAG),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = label,
                tint = iconColor,
            )
        }
    }
}

@Composable
private fun WhatsNewHeader(
    title: String,
    version: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )

        Text(
            text = version,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WhatsNewFooter(
    continueLabel: String,
    settingsHint: String,
    onContinueClicked: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TvManiacSpacing.large)
            .padding(top = TvManiacSpacing.large, bottom = TvManiacSpacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        FilledTextButton(
            onClick = onContinueClicked,
            shape = MaterialTheme.shapes.medium,
            buttonColors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TvManiacSpacing.xxLarge)
                .testTag(WhatsNewTestTags.CONTINUE_BUTTON_TEST_TAG),
        ) {
            Text(text = continueLabel, style = MaterialTheme.typography.labelLarge)
        }

        if (settingsHint.isNotEmpty()) {
            Text(
                text = settingsHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HighlightRow(
    highlight: WhatsNewHighlight,
    modifier: Modifier = Modifier,
) {
    val titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    val halfCapHeight = with(LocalDensity.current) { (titleStyle.fontSize.toPx() * WORK_SANS_CAP_HEIGHT / 2).roundToInt() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.medium),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
            contentDescription = null,
            tint = TvManiacTheme.colorScheme.accent,
            modifier = Modifier
                .testTag(WhatsNewTestTags.HIGHLIGHT_ICON_TEST_TAG)
                .alignBy { it.measuredHeight / 2 + halfCapHeight },
        )

        Column(
            modifier = Modifier.alignByBaseline(),
            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxxSmall),
        ) {
            Text(
                text = highlight.title,
                style = titleStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = highlight.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WhatsNewScreenPreview(
    @PreviewParameter(WhatsNewScreenPreviewParameterProvider::class) state: WhatsNewState,
) {
    WhatsNewScreen(state = state, onAction = {})
}
