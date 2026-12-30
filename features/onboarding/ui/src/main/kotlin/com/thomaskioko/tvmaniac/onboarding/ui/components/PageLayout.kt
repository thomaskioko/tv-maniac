package com.thomaskioko.tvmaniac.onboarding.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.android.designsystem.R
import com.thomaskioko.tvmaniac.compose.components.FilledTextButton
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_back
import com.thomaskioko.tvmaniac.i18n.cd_onboarding_next
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun PageLayout(
    bottomBar: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    isContentAboveButtons: Boolean = false,
    aboveBottomBar: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val contentTop = if (isContentAboveButtons) TvManiacSpacing.none else maxHeight * CONTENT_TOP_FRACTION
        val areButtonsFixed = maxHeight >= FixedButtonsMinHeight
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (areButtonsFixed) Modifier else Modifier.verticalScroll(scrollState))
                .heightIn(min = maxHeight)
                .padding(horizontal = TvManiacSpacing.large)
                .padding(bottom = TvManiacSpacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!areButtonsFixed && isContentAboveButtons) Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = if (areButtonsFixed) Modifier.weight(1f) else Modifier,
                contentAlignment = if (isContentAboveButtons) Alignment.BottomCenter else Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .then(if (areButtonsFixed) Modifier.verticalScroll(scrollState) else Modifier)
                        .padding(top = contentTop, bottom = if (isContentAboveButtons) TvManiacSpacing.large else TvManiacSpacing.medium),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
            }
            if (!areButtonsFixed && !isContentAboveButtons) Spacer(modifier = Modifier.weight(1f))

            Column(
                modifier = Modifier.padding(bottom = TvManiacSpacing.small),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
                content = aboveBottomBar,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BottomBarMinHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = bottomBar,
            )
        }
    }
}

@Composable
internal fun PageHeader(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    PageHeader(title = title, description = description, modifier = modifier) {
        AppBadge(icon = icon)
    }
}

@Composable
internal fun PageHeader(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.heightIn(min = AppBadgeSize),
            contentAlignment = Alignment.Center,
        ) {
            art()
        }
        Spacer(modifier = Modifier.height(TvManiacSpacing.medium))
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(TvManiacSpacing.small))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AppBadge(icon: ImageVector) {
    val accent = MaterialTheme.colorScheme.secondary

    Box(modifier = Modifier.size(AppBadgeSize)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(accent.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = accent,
            )
        }
        AppLogoTile(
            size = 32.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 4.dp)
                .background(MaterialTheme.colorScheme.background, CircleShape)
                .padding(3.dp),
            shape = CircleShape,
        )
    }
}

@Composable
internal fun AppLogoTile(
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(size * 0.3125f),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.requiredSize(size * 1.25f),
        )
    }
}

@Composable
internal fun LinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
    ) {
        Text(text = text)
    }
}

@Composable
internal fun ButtonFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun MainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilledTextButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        buttonColors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun NextBar(
    onNextClick: () -> Unit,
    nextTestTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        RoundButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(MR.strings.cd_onboarding_next),
            onClick = onNextClick,
            modifier = Modifier.testTag(nextTestTag),
            enabled = enabled,
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        )
    }
}

@Composable
internal fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    RoundButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
        contentDescription = stringResource(MR.strings.cd_back),
        onClick = onClick,
        modifier = modifier.testTag(OnboardingTestTags.BACK_BUTTON_TEST_TAG),
        enabled = enabled,
        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun RoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = modifier.size(64.dp),
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = containerColor, contentColor = contentColor),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(32.dp),
        )
    }
}

private val AppBadgeSize = 96.dp
private val FixedButtonsMinHeight = 480.dp
private const val CONTENT_TOP_FRACTION = 0.09f
private val BottomBarMinHeight = TvManiacSpacing.xxxLarge + TvManiacSpacing.large

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PageLayoutPreview() {
    PageLayout(bottomBar = { NextBar(onNextClick = {}, nextTestTag = "") { BackButton(onClick = {}) } }) {
        PageHeader(title = "Title", description = "A short description.", icon = Icons.Outlined.NotificationsActive)
    }
}
