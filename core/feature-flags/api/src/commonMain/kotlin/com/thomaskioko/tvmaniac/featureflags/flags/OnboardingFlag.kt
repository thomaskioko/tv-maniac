package com.thomaskioko.tvmaniac.featureflags.flags

import io.github.thomaskioko.codegen.annotations.FeatureFlag

/**
 * Onboarding flag. The codegen emits `OnboardingFlagQualifier` and `OnboardingFlagBinding` from
 * this anchor; consumers inject `@OnboardingFlagQualifier FeatureFlag<Boolean>`.
 */
@FeatureFlag(
    key = "onboarding_enabled",
    title = "Onboarding",
    description = "Show the onboarding pages once, on the first launch or after an update.",
    defaultValue = false,
    dateAdded = "2026-12-24",
)
public object OnboardingFlag
