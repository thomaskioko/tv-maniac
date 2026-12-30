package com.thomaskioko.tvmaniac.onboarding.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.SegmentedProgressBar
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
internal fun StepProgress(
    pages: ImmutableList<OnboardingPage>,
    currentPage: OnboardingPage,
    modifier: Modifier = Modifier,
) {
    val steps = pages.filter { it != OnboardingPage.WELCOME }
    val currentStep = steps.indexOf(currentPage)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = TvManiacSpacing.large),
        contentAlignment = Alignment.Center,
    ) {
        if (currentStep >= 0) {
            val description = stringResource(MR.strings.cd_onboarding_step, currentStep + 1, steps.size)
            SegmentedProgressBar(
                segmentProgress = List(steps.size) { index -> if (index <= currentStep) 1f else 0f }.toImmutableList(),
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                    testTag = OnboardingTestTags.STEP_PROGRESS_TEST_TAG
                },
                height = 4.dp,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun StepProgressPreview() {
    StepProgress(
        pages = OnboardingPage.entries.toImmutableList(),
        currentPage = OnboardingPage.NOTIFICATIONS,
    )
}
