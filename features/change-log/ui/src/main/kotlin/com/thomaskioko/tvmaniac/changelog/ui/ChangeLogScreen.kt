package com.thomaskioko.tvmaniac.changelog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogAction
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogEntry
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogKind
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogPresenter
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogRelease
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogState
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.testtags.changelog.ChangeLogTestTags
import io.github.thomaskioko.codegen.annotations.ScreenUi

private val MaxContentWidth = 500.dp
private val TopBarMinHeight = 64.dp
private val RailWidth = 16.dp
private val DotRadius = 6.dp
private val LineWidth = 2.dp

@ScreenUi(presenter = ChangeLogPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun ChangeLogScreen(
    presenter: ChangeLogPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    ChangeLogScreen(state = state, onAction = presenter::dispatch, modifier = modifier)
}

@Composable
internal fun ChangeLogScreen(
    state: ChangeLogState,
    onAction: (ChangeLogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.testTag(ChangeLogTestTags.SCREEN_TEST_TAG),
        topBar = {
            ChangeLogTopBar(
                title = state.title,
                backLabel = state.backLabel,
                onBackClicked = { onAction(ChangeLogAction.BackClicked) },
            )
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxSize()
                    .testTag(ChangeLogTestTags.LIST_TEST_TAG),
                contentPadding = PaddingValues(TvManiacSpacing.medium),
            ) {
                itemsIndexed(state.releases) { index, release ->
                    ReleaseItem(
                        release = release,
                        releaseIndex = index,
                        isLast = index == state.releases.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChangeLogTopBar(
    title: String,
    backLabel: String,
    onBackClicked: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .heightIn(min = TopBarMinHeight)
            .padding(horizontal = TvManiacSpacing.xxSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBackClicked,
            modifier = Modifier.testTag(ChangeLogTestTags.BACK_BUTTON_TEST_TAG),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = backLabel,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(TvManiacSpacing.xSmall),
        )
    }
}

@Composable
private fun ReleaseItem(
    release: ChangeLogRelease,
    releaseIndex: Int,
    isLast: Boolean,
) {
    val isFirst = releaseIndex == 0
    val versionStyle = MaterialTheme.typography.titleLarge
    val accent = TvManiacTheme.colorScheme.accent
    val background = MaterialTheme.colorScheme.background
    val ringColor = MaterialTheme.colorScheme.onSurfaceVariant
    val lineColor = ringColor.copy(alpha = 0.4f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val railCenter = RailWidth.toPx() / 2
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - railCenter else railCenter
                val dotCenter = versionStyle.lineHeight.toPx() / 2
                val top = if (isFirst) dotCenter else 0f
                val bottom = if (isLast) dotCenter else size.height

                if (bottom > top) {
                    drawLine(color = lineColor, start = Offset(x, top), end = Offset(x, bottom), strokeWidth = LineWidth.toPx())
                }

                val dot = Offset(x, dotCenter)
                if (isFirst) {
                    drawCircle(color = accent, radius = DotRadius.toPx(), center = dot)
                } else {
                    drawCircle(color = background, radius = DotRadius.toPx(), center = dot)
                    drawCircle(color = ringColor, radius = DotRadius.toPx(), center = dot, style = Stroke(LineWidth.toPx()))
                }
            }
            .padding(start = RailWidth + TvManiacSpacing.small, bottom = if (isLast) 0.dp else TvManiacSpacing.large),
    ) {
        ReleaseHeader(
            release = release,
            modifier = Modifier.testTag(ChangeLogTestTags.release(releaseIndex)),
        )

        release.changes.forEachIndexed { index, change ->
            ChangeItem(
                change = change,
                modifier = Modifier
                    .padding(top = TvManiacSpacing.medium)
                    .testTag(ChangeLogTestTags.change(releaseIndex, index)),
            )
        }
    }
}

@Composable
private fun ReleaseHeader(
    release: ChangeLogRelease,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() },
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = release.version,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            release.latestLabel?.let { ChangeLogLabel(text = it, colors = latestLabelColors()) }
        }

        Text(
            text = release.date,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChangeItem(
    change: ChangeLogEntry,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
    ) {
        ChangeLogLabel(text = change.kindLabel, colors = change.kind.labelColors())

        Text(
            text = change.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = change.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChangeLogLabel(
    text: String,
    colors: Pair<Color, Color>,
) {
    val (container, content) = colors

    Surface(
        shape = MaterialTheme.shapes.small,
        color = container,
        contentColor = content,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = TvManiacSpacing.xSmall, vertical = TvManiacSpacing.xxSmall),
        )
    }
}

@Composable
internal fun ChangeLogKind.labelColors(): Pair<Color, Color> {
    val colors = TvManiacTheme.colorScheme
    val container = when (this) {
        ChangeLogKind.New -> colors.success
        ChangeLogKind.Improved -> colors.syncing
        ChangeLogKind.Fixed -> colors.grey
    }
    return container to colors.scrim
}

@Composable
internal fun latestLabelColors(): Pair<Color, Color> = MaterialTheme.colorScheme.onSurface to MaterialTheme.colorScheme.background

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ChangeLogScreenPreview(
    @PreviewParameter(ChangeLogPreviewParameterProvider::class) state: ChangeLogState,
) {
    ChangeLogScreen(state = state, onAction = {})
}
