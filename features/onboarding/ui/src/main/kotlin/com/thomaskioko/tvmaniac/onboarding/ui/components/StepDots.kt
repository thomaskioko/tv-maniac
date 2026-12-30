package com.thomaskioko.tvmaniac.onboarding.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_onboarding_step
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun StepDots(
    pages: ImmutableList<OnboardingPage>,
    currentPage: OnboardingPage,
    modifier: Modifier = Modifier,
    isOverPosters: Boolean = false,
) {
    val steps = pages.filter { it != OnboardingPage.WELCOME }
    val currentStep = steps.indexOf(currentPage)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (currentStep >= 0) {
            val description = stringResource(MR.strings.cd_onboarding_step, currentStep + 1, steps.size)
            Row(
                modifier = Modifier
                    .clearAndSetSemantics {
                        contentDescription = description
                        liveRegion = LiveRegionMode.Polite
                        testTag = OnboardingTestTags.STEP_DOTS_TEST_TAG
                    }
                    .background(
                        color = MaterialTheme.colorScheme.background.copy(alpha = if (isOverPosters) 0.7f else 0f),
                        shape = CircleShape,
                    )
                    .padding(TvManiacSpacing.xSmall),
                horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            ) {
                steps.forEachIndexed { index, _ -> StepDot(isCurrent = index == currentStep) }
            }
        }
    }
}

@Composable
private fun StepDot(isCurrent: Boolean) {
    val width by animateDpAsState(targetValue = if (isCurrent) 24.dp else 8.dp, label = "StepDotWidth")

    Box(
        modifier = Modifier
            .width(width)
            .height(8.dp)
            .background(
                color = if (isCurrent) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
                },
                shape = CircleShape,
            ),
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun StepDotsPreview() {
    StepDots(
        pages = OnboardingPage.entries.toImmutableList(),
        currentPage = OnboardingPage.NOTIFICATIONS,
    )
}
