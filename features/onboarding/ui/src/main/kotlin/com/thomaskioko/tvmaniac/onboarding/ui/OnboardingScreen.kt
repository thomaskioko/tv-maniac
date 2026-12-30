package com.thomaskioko.tvmaniac.onboarding.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacSnackBarHost
import com.thomaskioko.tvmaniac.compose.components.rememberReduceMotionEnabled
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingMessageShown
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPresenter
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingState
import com.thomaskioko.tvmaniac.onboarding.ui.components.StepProgress
import com.thomaskioko.tvmaniac.onboarding.ui.components.animatedColorScheme
import com.thomaskioko.tvmaniac.onboarding.ui.pages.NotificationsPage
import com.thomaskioko.tvmaniac.onboarding.ui.pages.PrivacyPage
import com.thomaskioko.tvmaniac.onboarding.ui.pages.SignInPage
import com.thomaskioko.tvmaniac.onboarding.ui.pages.ThemePage
import com.thomaskioko.tvmaniac.onboarding.ui.pages.WelcomePage
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import io.github.thomaskioko.codegen.annotations.ScreenUi

@ScreenUi(presenter = OnboardingPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun OnboardingScreen(
    presenter: OnboardingPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    OnboardingScreen(
        state = state,
        onAction = presenter::dispatch,
        modifier = modifier,
    )
}

@Composable
internal fun OnboardingScreen(
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotionEnabled()
    val washAlpha by animateFloatAsState(
        targetValue = if (state.currentPage == OnboardingPage.THEME) THEME_PAGE_WASH_ALPHA else WASH_ALPHA,
        label = "WashAlpha",
    )

    MaterialTheme(colorScheme = animatedColorScheme(reduceMotion)) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .background(
                    Brush.verticalGradient(
                        0f to MaterialTheme.colorScheme.secondary.copy(alpha = washAlpha),
                        0.6f to Color.Transparent,
                    ),
                )
                .testTag(OnboardingTestTags.SCREEN_TEST_TAG),
        ) {
            Column(modifier = Modifier.systemBarsPadding()) {
                StepProgress(pages = state.pages, currentPage = state.currentPage)

                AnimatedContent(
                    targetState = state.currentPage,
                    modifier = Modifier.weight(1f),
                    transitionSpec = { pageTransition(reduceMotion) },
                    label = "OnboardingPage",
                ) { page ->
                    val isLeaving = page != state.currentPage
                    Box(
                        modifier = Modifier
                            .then(if (isLeaving) Modifier.clearAndSetSemantics {} else Modifier)
                            .blockInput(isBlocked = isLeaving || transition.currentState != EnterExitState.Visible),
                    ) {
                        OnboardingPageContent(page = page, state = state, onAction = onAction)
                    }
                }
            }

            if (state.currentPage == OnboardingPage.SIGN_IN) {
                TvManiacSnackBarHost(
                    message = state.message?.message,
                    messageId = state.message?.id,
                    onDismiss = { state.message?.let { onAction(OnboardingMessageShown(it.id)) } },
                )
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(
    page: OnboardingPage,
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
) {
    when (page) {
        OnboardingPage.WELCOME -> WelcomePage(onAction = onAction)
        OnboardingPage.THEME -> ThemePage(themes = state.themes, theme = state.theme, onAction = onAction)
        OnboardingPage.NOTIFICATIONS -> NotificationsPage(
            isRequestingPermission = state.isRequestingPermission,
            onAction = onAction,
        )
        OnboardingPage.PRIVACY -> PrivacyPage(state = state, onAction = onAction)
        OnboardingPage.SIGN_IN -> SignInPage(
            providers = state.providers,
            signingInProvider = state.signingInProvider,
            onAction = onAction,
        )
    }
}

private fun AnimatedContentTransitionScope<OnboardingPage>.pageTransition(reduceMotion: Boolean): ContentTransform {
    if (reduceMotion) return fadeIn() togetherWith fadeOut()

    val direction = if (targetState > initialState) SlideDirection.Start else SlideDirection.End
    return slideIntoContainer(direction, tween(PAGE_SLIDE_MILLIS)) togetherWith
        slideOutOfContainer(direction, tween(PAGE_SLIDE_MILLIS))
}

private fun Modifier.blockInput(isBlocked: Boolean): Modifier = this
    .pointerInput(isBlocked) {
        if (!isBlocked) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    }

private const val PAGE_SLIDE_MILLIS = 300
private const val WASH_ALPHA = 0.12f
private const val THEME_PAGE_WASH_ALPHA = 0.4f

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun OnboardingScreenPreview(
    @PreviewParameter(OnboardingPreviewParameterProvider::class) state: OnboardingState,
) {
    OnboardingScreen(state = state, onAction = {})
}
