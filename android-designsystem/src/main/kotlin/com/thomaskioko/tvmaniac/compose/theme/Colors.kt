package com.thomaskioko.tvmaniac.compose.theme

import androidx.compose.ui.graphics.Color
import com.thomaskioko.tvmaniac.design.tokens.ColorTokens

public val navigationBarScrimOnLight: Int = ColorTokens.NAVIGATION_BAR_SCRIM_ON_LIGHT.toInt()
public val navigationBarScrimOnDark: Int = ColorTokens.NAVIGATION_BAR_SCRIM_ON_DARK.toInt()

internal val greenLabelOnLight: LabelColors = LabelColors(
    container = Color(ColorTokens.LABEL_GREEN_ON_LIGHT_CONTAINER),
    content = Color(ColorTokens.LABEL_GREEN_ON_LIGHT_CONTENT),
)
internal val greenLabelOnDark: LabelColors = LabelColors(
    container = Color(ColorTokens.LABEL_GREEN_ON_DARK_CONTAINER),
    content = Color(ColorTokens.LABEL_GREEN_ON_DARK_CONTENT),
)
internal val blueLabelOnLight: LabelColors = LabelColors(
    container = Color(ColorTokens.LABEL_BLUE_ON_LIGHT_CONTAINER),
    content = Color(ColorTokens.LABEL_BLUE_ON_LIGHT_CONTENT),
)
internal val blueLabelOnDark: LabelColors = LabelColors(
    container = Color(ColorTokens.LABEL_BLUE_ON_DARK_CONTAINER),
    content = Color(ColorTokens.LABEL_BLUE_ON_DARK_CONTENT),
)
internal val orangeLabelOnLight: LabelColors = LabelColors(
    container = Color(ColorTokens.LABEL_ORANGE_ON_LIGHT_CONTAINER),
    content = Color(ColorTokens.LABEL_ORANGE_ON_LIGHT_CONTENT),
)
internal val orangeLabelOnDark: LabelColors = LabelColors(
    container = Color(ColorTokens.LABEL_ORANGE_ON_DARK_CONTAINER),
    content = Color(ColorTokens.LABEL_ORANGE_ON_DARK_CONTENT),
)
