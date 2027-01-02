package com.thomaskioko.tvmaniac.compose.components

import android.annotation.SuppressLint
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.extensions.iconButtonBackgroundScrim
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_back
import kotlin.math.roundToInt

@Composable
public fun TvManiacTopBar(
    modifier: Modifier = Modifier,
    elevation: Dp = 0.dp,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    title: @Composable () -> Unit = {},
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        modifier = modifier.shadow(elevation = elevation),
        scrollBehavior = scrollBehavior,
        title = title,
        navigationIcon = navigationIcon,
        colors = colors,
        actions = actions,
    )
}

@Composable
public fun TvManiacLargeTopBar(
    title: String,
    onBackClicked: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
) {
    LargeTopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackClicked) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(MR.strings.cd_back.resourceId),
                )
            }
        },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

@Composable
public fun rememberShowAppBarBackground(
    listState: LazyListState,
    firstItemPassHeight: Int = Int.MAX_VALUE,
    appBarHeight: () -> Int,
): State<Boolean> = remember(listState, firstItemPassHeight) {
    derivedStateOf {
        val visibleItemsInfo = listState.layoutInfo.visibleItemsInfo
        val height = appBarHeight()
        when {
            visibleItemsInfo.isEmpty() -> false
            height <= 0 -> false
            else -> {
                val firstVisibleItem = visibleItemsInfo[0]
                when {
                    firstVisibleItem.index > 0 -> true
                    else -> minOf(firstVisibleItem.size, firstItemPassHeight) + firstVisibleItem.offset - 5 <= height
                }
            }
        }
    }
}

@Composable
public fun RefreshCollapsableTopAppBar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    title: @Composable () -> Unit = {},
    navigationIcon: @Composable (() -> Unit)? = null,
    actionIcon: @Composable (() -> Unit)? = null,
    onNavIconClicked: () -> Unit = {},
    onActionIconClicked: () -> Unit = {},
    navIconModifier: Modifier = Modifier,
    firstItemPassHeight: Dp = Dp.Infinity,
) {
    var appBarHeight by remember { mutableIntStateOf(0) }
    val passHeight = with(LocalDensity.current) { firstItemPassHeight.roundToPx() }
    val showAppBarBackground by rememberShowAppBarBackground(listState, passHeight) { appBarHeight }

    RefreshCollapsableTopAppBar(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { appBarHeight = it.height },
        title = title,
        navigationIcon = navigationIcon,
        actionIcon = actionIcon,
        showAppBarBackground = showAppBarBackground,
        scrollBehavior = scrollBehavior,
        onActionClicked = onActionIconClicked,
        onNavIconPressed = onNavIconClicked,
        isRefreshing = isRefreshing,
        navIconModifier = navIconModifier,
    )
}

@Composable
public fun RefreshCollapsableTopAppBar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    title: @Composable () -> Unit = {},
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.(Boolean) -> Unit = {},
    centeredTitle: Boolean = false,
) {
    var appBarHeight by remember { mutableIntStateOf(0) }
    val showAppBarBackground by rememberShowAppBarBackground(listState) { appBarHeight }

    RefreshCollapsableTopAppBar(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { appBarHeight = it.height },
        scrollBehavior = scrollBehavior,
        title = title,
        navigationIcon = navigationIcon,
        showAppBarBackground = showAppBarBackground,
        actions = { actions(showAppBarBackground) },
        centeredTitle = centeredTitle,
    )
}

@Composable
internal fun RefreshCollapsableTopAppBar(
    showAppBarBackground: Boolean,
    scrollBehavior: TopAppBarScrollBehavior?,
    title: @Composable () -> Unit,
    navigationIcon: @Composable (() -> Unit)?,
    actions: @Composable RowScope.(Boolean) -> Unit,
    modifier: Modifier = Modifier,
    centeredTitle: Boolean = false,
) {
    val backgroundColor by animateColorAsState(
        targetValue = when {
            showAppBarBackground -> MaterialTheme.colorScheme.surface
            else -> Color.Transparent
        },
        animationSpec = spring(),
        label = "backgroundColorAnimation",
    )

    val elevation by animateDpAsState(
        targetValue = when {
            showAppBarBackground -> TvManiacElevation.medium
            else -> 0.dp
        },
        animationSpec = spring(),
        label = "elevationAnimation",
    )

    val titleContent: @Composable () -> Unit = {
        Crossfade(
            targetState = showAppBarBackground,
            label = "titleAnimation",
        ) { show ->
            if (show) title()
        }
    }
    val colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
    val barModifier = modifier.shadow(elevation = elevation)

    if (centeredTitle) {
        CenterAlignedTopAppBar(
            title = titleContent,
            navigationIcon = navigationIcon ?: {},
            colors = colors,
            actions = { actions(showAppBarBackground) },
            modifier = barModifier,
            scrollBehavior = scrollBehavior,
        )
    } else {
        TopAppBar(
            title = titleContent,
            navigationIcon = navigationIcon ?: {},
            colors = colors,
            actions = { actions(showAppBarBackground) },
            modifier = barModifier,
            scrollBehavior = scrollBehavior,
        )
    }
}

@Composable
internal fun RefreshCollapsableTopAppBar(
    showAppBarBackground: Boolean,
    isRefreshing: Boolean,
    scrollBehavior: TopAppBarScrollBehavior?,
    onActionClicked: () -> Unit,
    title: @Composable () -> Unit,
    navigationIcon: @Composable (() -> Unit)?,
    actionIcon: @Composable (() -> Unit)?,
    onNavIconPressed: () -> Unit,
    modifier: Modifier = Modifier,
    navIconModifier: Modifier = Modifier,
) {
    val backgroundColor by animateColorAsState(
        targetValue = when {
            showAppBarBackground -> MaterialTheme.colorScheme.surface
            else -> Color.Transparent
        },
        animationSpec = spring(),
        label = "backgroundColorAnimation",
    )

    val elevation by animateDpAsState(
        targetValue = when {
            showAppBarBackground -> TvManiacElevation.medium
            else -> 0.dp
        },
        animationSpec = spring(),
        label = "elevationAnimation",
    )

    TopAppBar(
        modifier = modifier.shadow(elevation = elevation),
        title = {
            Crossfade(
                targetState = showAppBarBackground,
                label = "titleAnimation",
            ) { show ->
                if (show) title()
            }
        },
        navigationIcon = {
            if (navigationIcon != null) {
                ScrimButton(
                    show = showAppBarBackground,
                    onClick = onNavIconPressed,
                    modifier = navIconModifier,
                ) {
                    navigationIcon()
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = backgroundColor,
        ),
        actions = {
            if (isRefreshing || actionIcon != null) {
                ScrimButton(
                    show = showAppBarBackground,
                    onClick = onActionClicked,
                ) {
                    RefreshButton(
                        modifier = Modifier
                            .size(TvManiacIconSize.medium)
                            .padding(TvManiacSpacing.xxxSmall),
                        isRefreshing = isRefreshing,
                        content = actionIcon ?: {},
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
internal fun AutoSizedCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    BoxWithConstraints(modifier) {
        val diameter = with(LocalDensity.current) {
            // We need to minus the padding added within CircularProgressIndicator
            (min(constraints.maxWidth.toDp(), constraints.maxHeight.toDp()) - 4.dp)
                .coerceAtLeast(0.dp)
        }

        CircularProgressIndicator(
            strokeWidth = (diameter.value * (4.dp / 40.dp)).roundToInt().dp.coerceAtLeast(2.dp),
            color = color,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun LargeTopBarPreview() {
    TvManiacLargeTopBar(
        title = "Trending Today",
        onBackClicked = {},
        scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun TopBarPreview() {
    TvManiacTopBar(
        title = {
            Text(
                text = "Tv Maniac",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

public inline fun actionIconWhen(
    visible: Boolean,
    crossinline content: @Composable () -> Unit,
): (@Composable () -> Unit)? = if (visible) {
    { content() }
} else {
    null
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun TopBarActionPreview() {
    TvManiacTopBar(
        title = {
            Text(
                text = "Tv Maniac",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        actions = {
            IconButton(
                onClick = {},
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun TopBarScrimPreview() {
    TvManiacTopBar(
        title = {
            Text(
                text = "Tv Maniac",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        navigationIcon = {
            Image(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier
                    .clickable(onClick = {})
                    .padding(TvManiacSpacing.medium),
            )
        },
        modifier = Modifier.iconButtonBackgroundScrim(enabled = true, alpha = 0.4f),
    )
}
