package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.DarkColorScheme
import com.thomaskioko.tvmaniac.compose.theme.LightColorScheme
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacControlSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.toColorScheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme

@Composable
public fun ThemePreviewSwatch(
    theme: Theme,
    displayName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = if (theme == Theme.SYSTEM_THEME) MaterialTheme.colorScheme else theme.toColorScheme(isSystemInDarkTheme = false)

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(TvManiacSpacing.xSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (theme == Theme.SYSTEM_THEME) {
                    SystemThemeSwatch(
                        isSelected = isSelected,
                        modifier = Modifier.size(TvManiacControlSize.large),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(TvManiacControlSize.large)
                            .clip(CircleShape)
                            .background(colors.background)
                            .then(
                                if (isSelected) {
                                    Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                } else {
                                    Modifier.border(
                                        width = TvManiacBorder.regular,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = TvManiacOpacity.light),
                                        shape = CircleShape,
                                    )
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(TvManiacIconSize.large)
                                .clip(CircleShape)
                                .background(colors.secondary),
                        )
                    }
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(TvManiacIconSize.medium)
                            .clip(CircleShape)
                            .background(
                                color = if (theme == Theme.SYSTEM_THEME) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    colors.secondary
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (theme == Theme.SYSTEM_THEME) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                colors.onSecondary
                            },
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(TvManiacSpacing.xxSmall))

        Text(
            text = displayName,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (isSelected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun SystemThemeSwatch(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val lightColors = LightColorScheme
    val darkColors = DarkColorScheme
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = TvManiacOpacity.light)
    }
    val borderWidth = if (isSelected) 3.dp else TvManiacBorder.regular

    Canvas(
        modifier = modifier
            .clip(CircleShape)
            .border(borderWidth, borderColor, CircleShape),
    ) {
        val width = size.width
        val height = size.height

        val lightPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(width, 0f)
            lineTo(0f, height)
            close()
        }

        val darkPath = Path().apply {
            moveTo(width, 0f)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }

        drawPath(lightPath, lightColors.background)
        drawPath(darkPath, darkColors.background)

        drawCircle(
            color = lightColors.secondary,
            radius = width * 0.15f,
            center = Offset(width * 0.35f, height * 0.35f),
        )

        drawCircle(
            color = darkColors.secondary,
            radius = width * 0.15f,
            center = Offset(width * 0.65f, height * 0.65f),
        )
    }
}

private data class ThemeSwatchPreviewState(
    val theme: Theme,
    val isSelected: Boolean,
)

private class ThemeSwatchPreviewProvider : PreviewParameterProvider<ThemeSwatchPreviewState> {
    override val values: Sequence<ThemeSwatchPreviewState>
        get() = Theme.entries.asSequence().flatMap { theme ->
            sequenceOf(ThemeSwatchPreviewState(theme, isSelected = false), ThemeSwatchPreviewState(theme, isSelected = true))
        }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ThemePreviewSwatchPreview(
    @PreviewParameter(ThemeSwatchPreviewProvider::class) themeState: ThemeSwatchPreviewState,
) {
    ThemePreviewSwatch(
        theme = themeState.theme,
        displayName = themeState.theme.name,
        isSelected = themeState.isSelected,
        onClick = {},
    )
}
