package com.thomaskioko.tvmaniac.presenter.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.value.Value
import com.thomaskioko.root.model.AppUiState
import com.thomaskioko.root.model.NotificationPermissionState
import com.thomaskioko.tvmaniac.core.deeplink.api.DeepLink
import com.thomaskioko.tvmaniac.home.nav.HomeTabs
import com.thomaskioko.tvmaniac.navigation.SheetChild
import com.thomaskioko.tvmaniac.onboarding.nav.Onboarding
import com.thomaskioko.tvmaniac.presenter.root.model.ConnectivityBannerState
import com.thomaskioko.tvmaniac.presenter.root.model.ToastState
import kotlinx.coroutines.flow.StateFlow

public interface RootPresenter {
    public interface Factory {
        public operator fun invoke(componentContext: ComponentContext): RootPresenter
    }

    public val homeTabs: HomeTabs

    public val episodeSheetSlot: StateFlow<ChildSlot<*, SheetChild>>

    public val episodeSheetSlotValue: Value<ChildSlot<*, SheetChild>>

    public val onboardingSlot: StateFlow<ChildSlot<*, Onboarding>>

    public val onboardingSlotValue: Value<ChildSlot<*, Onboarding>>

    public val appUiState: StateFlow<AppUiState>

    public val appUiStateValue: Value<AppUiState>

    public val notificationPermissionState: StateFlow<NotificationPermissionState>

    public val notificationPermissionStateValue: Value<NotificationPermissionState>

    public val syncIndicatorVisible: StateFlow<Boolean>

    public val syncIndicatorVisibleValue: Value<Boolean>

    public val toastState: StateFlow<ToastState>

    public val toastStateValue: Value<ToastState>

    public val accountLimitBannerVisible: StateFlow<Boolean>

    public val accountLimitBannerVisibleValue: Value<Boolean>

    public val connectivityBannerState: StateFlow<ConnectivityBannerState>

    public val connectivityBannerStateValue: Value<ConnectivityBannerState>

    public fun onRationaleAccepted()

    public fun onRationaleDismissed()

    public fun onNotificationPermissionResult(granted: Boolean)

    public fun onDeepLink(destination: DeepLink)

    public fun onDeepLinkUrl(url: String?)

    public fun onToastShown(id: Long)

    public fun onDismissAccountLimitBanner()

    public fun onDismissOfflineBanner()
}
