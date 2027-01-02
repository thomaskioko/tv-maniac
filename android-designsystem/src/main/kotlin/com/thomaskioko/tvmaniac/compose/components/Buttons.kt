package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryAddCheck
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.extensions.iconButtonBackgroundScrim
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.core.theme.api.Theme

@Composable
public fun FilledTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    buttonColors: ButtonColors = ButtonDefaults.textButtonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = buttonColors,
        content = content,
        shape = shape,
    )
}

@Composable
public fun FilledVerticalIconButton(
    text: String,
    onClick: () -> Unit,
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    containerColor: Color = MaterialTheme.colorScheme.secondary,
    contentColor: Color = MaterialTheme.colorScheme.onSecondary,
    hapticEnabled: Boolean = LocalHapticFeedbackEnabled.current,
) {
    val haptics = LocalHapticFeedback.current
    TextButtonContent(
        onClick = {
            if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        containerColor = containerColor,
        shape = shape,
        content = {
            Column(
                modifier = Modifier
                    .sizeIn(minWidth = 120.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = null,
                    tint = when {
                        enabled -> contentColor
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
                    },
                )

                Text(
                    modifier = Modifier.padding(top = TvManiacSpacing.xxxSmall),
                    text = text,
                    style = style,
                    color = when {
                        enabled -> contentColor
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
                    },
                )
            }
        },
    )
}

@Composable
public fun FilledHorizontalIconButton(
    text: String,
    onClick: () -> Unit,
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    containerColor: Color = MaterialTheme.colorScheme.secondary,
) {
    TextButtonContent(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        containerColor = containerColor,
        shape = shape,
        content = {
            Row(
                modifier = Modifier
                    .sizeIn(minHeight = 32.dp, minWidth = 140.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = null,
                    tint = when {
                        enabled -> MaterialTheme.colorScheme.onSecondary
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
                    },
                )

                Spacer(modifier = Modifier.width(TvManiacSpacing.xSmall))

                Text(
                    text = text,
                    style = style,
                    color = when {
                        enabled -> MaterialTheme.colorScheme.onSecondary
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
                    },
                )
            }
        },
    )
}

@Composable
public fun FilledIconOnlyButton(
    contentDescription: String,
    onClick: () -> Unit,
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    containerColor: Color = MaterialTheme.colorScheme.secondary,
    contentColor: Color = MaterialTheme.colorScheme.onSecondary,
    hapticEnabled: Boolean = LocalHapticFeedbackEnabled.current,
) {
    val haptics = LocalHapticFeedback.current
    TextButtonContent(
        onClick = {
            if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        containerColor = containerColor,
        shape = shape,
        content = {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = when {
                    enabled -> contentColor
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
                },
            )
        },
    )
}

@Composable
private fun TextButtonContent(
    onClick: () -> Unit,
    enabled: Boolean,
    containerColor: Color,
    shape: Shape,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            contentColor = MaterialTheme.colorScheme.onBackground,
            containerColor = containerColor,
        ),
        shape = shape,
    ) {
        content()
    }
}

@Composable
public fun HorizontalOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textPadding: Dp = TvManiacSpacing.none,
    shape: Shape = MaterialTheme.shapes.small,
    borderColor: Color = MaterialTheme.colorScheme.secondary,
    contentColor: Color = MaterialTheme.colorScheme.secondary,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.padding(TvManiacSpacing.xxxSmall),
        enabled = enabled,
        shape = shape,
        content = {
            if (leadingIcon != null) {
                Box(Modifier.sizeIn(maxHeight = ButtonDefaults.IconSize)) { leadingIcon() }
            }
            Box(
                Modifier.padding(
                    start = when {
                        leadingIcon != null -> ButtonDefaults.IconSpacing
                        else -> TvManiacSpacing.none
                    },
                ),
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) {
                        contentColor
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
                    },
                    modifier = Modifier.padding(textPadding),
                )
            }
        },
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
        border = BorderStroke(
            width = TvManiacBorder.regular,
            color = when {
                enabled -> borderColor
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
            },
        ),
    )
}

@Composable
public fun OutlinedVerticalIconButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    borderColor: Color = MaterialTheme.colorScheme.secondary,
    leadingIcon: @Composable (() -> Unit) = {},
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.widthIn(min = 54.dp),
        enabled = enabled,
        shape = shape,
        content = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                leadingIcon()

                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        enabled -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
                    },
                    modifier = Modifier.padding(top = TvManiacSpacing.xxxSmall),
                )
            }
        },
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
        border = BorderStroke(
            width = TvManiacBorder.regular,
            color = when {
                enabled -> borderColor
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
            },
        ),
    )
}

@Composable
public fun OutlinedVerticalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    borderColor: Color = MaterialTheme.colorScheme.secondary,
    text: @Composable (() -> Unit) = {},
    leadingIcon: @Composable (() -> Unit) = {},
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.widthIn(min = 140.dp),
        enabled = enabled,
        shape = shape,
        content = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                leadingIcon()

                text()
            }
        },
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
        border = BorderStroke(
            width = TvManiacBorder.regular,
            color = when {
                enabled -> borderColor
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.subtle)
            },
        ),
    )
}

@Composable
public fun ScrimButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    show: Boolean = false,
    color: Color = MaterialTheme.colorScheme.surface,
    alpha: Float = 0.4f,
    containerColor: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    val isLight = color.luminance() > 0.5
    val scrimAlpha = if (containerColor.isSpecified) 0f else alpha
    val scrimEnabled = !show
    if (scrimEnabled) {
        val appTheme = if (isLight) Theme.LIGHT_THEME else Theme.DARK_THEME
        TvManiacTheme(appTheme = appTheme) {
            IconButton(
                onClick = onClick,
                modifier = modifier.iconButtonBackgroundScrim(enabled = true, alpha = scrimAlpha),
                colors = IconButtonDefaults.iconButtonColors(containerColor = containerColor),
            ) {
                content()
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier.iconButtonBackgroundScrim(enabled = false, alpha = alpha),
            colors = IconButtonDefaults.iconButtonColors(containerColor = containerColor),
        ) {
            content()
        }
    }
}

@Composable
public fun RefreshButton(
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Crossfade(isRefreshing, label = "ActionButtonCrossfade") { targetRefreshing ->
        if (targetRefreshing) {
            AutoSizedCircularProgressIndicator(
                modifier = modifier,
            )
        } else {
            content()
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun FilledTextButtonPreview() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        FilledTextButton(
            onClick = {},
            enabled = true,
            buttonColors = ButtonDefaults.buttonColors(
                contentColor = MaterialTheme.colorScheme.onBackground,
                containerColor = MaterialTheme.colorScheme.secondary,
            ),
        ) {
            Text(
                text = "Horror",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondary,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun FilledIconButtonPreview(@PreviewParameter(ButtonPreviewParamProvider::class) isEnable: Boolean) {
    Box(
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        FilledVerticalIconButton(
            onClick = {},
            enabled = isEnable,
            text = "Track",
            imageVector = Icons.Default.LibraryAddCheck,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun FilledHorizontalIconButtonPreview(@PreviewParameter(ButtonPreviewParamProvider::class) isEnable: Boolean) {
    Box(
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        FilledHorizontalIconButton(
            onClick = {},
            enabled = isEnable,
            text = "Add To Library",
            imageVector = Icons.Default.LibraryAddCheck,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun TvManiacAlphaTextButtonPreview() {
    Box(
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        FilledTextButton(
            onClick = {},
            enabled = false,
            buttonColors = ButtonDefaults.buttonColors(
                contentColor = MaterialTheme.colorScheme.onSecondary,
                containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = TvManiacOpacity.faint),
            ),
        ) {
            Text(
                text = "Horror",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun TvManiacOutlinedButtonPreview() {
    Box(
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        OutlinedVerticalIconButton(
            onClick = {},
            enabled = true,
            leadingIcon = {
                Image(
                    imageVector = Icons.Filled.LibraryAddCheck,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(
                        MaterialTheme.colorScheme.secondary.copy(
                            alpha = TvManiacOpacity.strong,
                        ),
                    ),
                )
            },
            text = "Following",
        )
    }
}

private class ButtonPreviewParamProvider : PreviewParameterProvider<Boolean> {
    override val values: Sequence<Boolean> = sequenceOf(
        true,
        false,
    )
}
