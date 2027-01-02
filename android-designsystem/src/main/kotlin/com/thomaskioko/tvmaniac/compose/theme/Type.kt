package com.thomaskioko.tvmaniac.compose.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.thomaskioko.tvmaniac.android.designsystem.R
import com.thomaskioko.tvmaniac.design.tokens.TypographyToken
import com.thomaskioko.tvmaniac.design.tokens.TypographyTokens

internal fun workSansFontFamily() = FontFamily(
    Font(R.font.work_sans_thin, weight = FontWeight.W100),
    Font(R.font.work_sans_light, weight = FontWeight.W300),
    Font(R.font.work_sans, weight = FontWeight.W400),
    Font(R.font.work_sans_medium, weight = FontWeight.W500),
    Font(R.font.work_sans_semibold, weight = FontWeight.W600),
    Font(R.font.work_sans_bold, weight = FontWeight.W700),
    Font(R.font.work_sans_extrabold, weight = FontWeight.W800),
)

@Composable
internal fun tvManiacTypography() = Typography(
    displayLarge = TypographyTokens.displayLarge.toTextStyle(),
    displayMedium = TypographyTokens.displayMedium.toTextStyle(),
    displaySmall = TypographyTokens.displaySmall.toTextStyle(),
    headlineLarge = TypographyTokens.headlineLarge.toTextStyle(),
    headlineMedium = TypographyTokens.headlineMedium.toTextStyle(),
    headlineSmall = TypographyTokens.headlineSmall.toTextStyle(),
    titleLarge = TypographyTokens.titleLarge.toTextStyle(),
    titleMedium = TypographyTokens.titleMedium.toTextStyle(),
    titleSmall = TypographyTokens.titleSmall.toTextStyle(),
    bodyLarge = TypographyTokens.bodyLarge.toTextStyle(),
    bodyMedium = TypographyTokens.bodyMedium.toTextStyle(),
    bodySmall = TypographyTokens.bodySmall.toTextStyle(),
    labelLarge = TypographyTokens.labelLarge.toTextStyle(),
    labelMedium = TypographyTokens.labelMedium.toTextStyle(),
    labelSmall = TypographyTokens.labelSmall.toTextStyle(),
)

private fun TypographyToken.toTextStyle(): TextStyle = TextStyle(
    fontFamily = workSansFontFamily(),
    fontWeight = FontWeight(fontWeight),
    fontSize = fontSize.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)
