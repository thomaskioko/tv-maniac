import Components
import DesignSystem
import Home
import Onboarding
import RootUI
import SwiftUI
import TvManiac
import TvManiacKit
import UserNotifications

public struct RootNavigationView: View {
    private let rootPresenter: RootPresenter
    private let navigator: Navigator
    private let registry: ScreenRegistry
    @StateValue private var appUiState: AppUiState
    @StateValue private var notificationPermissionState: NotificationPermissionState
    @StateValue private var episodeSheetSlot: ChildSlot<AnyObject, SheetChild>
    @StateValue private var onboardingSlot: ChildSlot<AnyObject, any Onboarding>
    @StateValue private var accountLimitBannerVisible: KotlinBoolean
    @StateValue private var connectivityBannerState: ConnectivityBannerState
    @StateObject private var store = SettingsAppStorage.shared
    @EnvironmentObject private var appDelegate: AppDelegate
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var rationaleActionTaken = false

    public init(rootPresenter: RootPresenter, navigator: Navigator, registry: ScreenRegistry) {
        self.rootPresenter = rootPresenter
        self.navigator = navigator
        self.registry = registry
        _appUiState = .init(rootPresenter.appUiStateValue)
        _notificationPermissionState = .init(rootPresenter.notificationPermissionStateValue)
        _episodeSheetSlot = .init(rootPresenter.episodeSheetSlotValue)
        _onboardingSlot = .init(rootPresenter.onboardingSlotValue)
        _accountLimitBannerVisible = .init(rootPresenter.accountLimitBannerVisibleValue)
        _connectivityBannerState = .init(rootPresenter.connectivityBannerStateValue)
    }

    public var body: some View {
        SplashView(isFetching: appUiState.isFetching) {
            if let homePresenter = rootPresenter.homeTabs as? HomePresenter {
                VStack(spacing: 0) {
                    if accountLimitBannerVisible.boolValue {
                        AccountLimitBanner(onDismiss: { rootPresenter.onDismissAccountLimitBanner() })
                            .transition(.move(edge: .top).combined(with: .opacity))
                    }
                    if connectivityBannerState != ConnectivityBannerState.hidden {
                        OfflineBanner(
                            isBackOnline: connectivityBannerState == ConnectivityBannerState.backonline,
                            onDismiss: { rootPresenter.onDismissOfflineBanner() }
                        )
                        .transition(.move(edge: .top).combined(with: .opacity))
                    }
                    if let onboardingPresenter = onboardingSlot.child?.instance as? OnboardingPresenter {
                        OnboardingView(presenter: onboardingPresenter)
                    } else {
                        TabBarView(
                            presenter: homePresenter,
                            navigator: navigator,
                            registry: registry
                        )
                    }
                }
                .animation(.spring(), value: accountLimitBannerVisible.boolValue)
                .animation(.spring(), value: connectivityBannerState)
            }
        }
        .appTheme()
        .hapticFeedbackEnabled(appUiState.hapticFeedbackEnabled)
        .blurImage(appUiState.blurImage)
        .sheet(isPresented: isOverlayPresented(.sheet)) {
            overlayContent(.sheet)
        }
        .fullScreenCover(isPresented: isOverlayPresented(.fullScreen)) {
            overlayContent(.fullScreen)
        }
        .onChange(of: appUiState.appTheme) { _, newTheme in
            store.appTheme = newTheme.toDeviceAppTheme()
        }
        .sheet(
            isPresented: Binding(
                get: { notificationPermissionState.showRationale },
                set: { newValue in
                    if !newValue, !rationaleActionTaken {
                        rootPresenter.onRationaleDismissed()
                    }
                    rationaleActionTaken = false
                }
            )
        ) {
            NotificationRationaleSheet(
                title: String(.notification_rationale_title),
                message: String(.notification_rationale_message),
                enableButtonText: String(.notification_rationale_enable),
                dismissButtonText: String(.notification_rationale_not_now),
                onEnable: {
                    rationaleActionTaken = true
                    rootPresenter.onRationaleAccepted()
                },
                onDismiss: {
                    rationaleActionTaken = true
                    rootPresenter.onRationaleDismissed()
                },
                sheetTestTag: NotificationRationaleTestTags.shared.BOTTOM_SHEET,
                enableButtonTestTag: NotificationRationaleTestTags.shared.ENABLE_BUTTON,
                dismissButtonTestTag: NotificationRationaleTestTags.shared.DISMISS_BUTTON
            )
            .presentationDetents(dynamicTypeSize.isAccessibilitySize ? [.medium, .large] : [.medium])
            .presentationDragIndicator(.visible)
            .appTheme()
        }
        .debugTapGesture(isEnabled: appDelegate.isDebug) {
            rootPresenter.onDeepLink(
                destination: DeepLink.DebugMenu.shared
            )
        }
        .requestPermission(
            isRequested: notificationPermissionState.requestPermission,
            isRationaleShown: notificationPermissionState.showRationale,
            onRequest: requestNotificationPermission
        )
    }

    private func overlayChild(_ presentation: OverlayPresentation) -> Any? {
        guard let child = episodeSheetSlot.child?.instance,
              registry.presentation(for: child) == presentation else { return nil }
        return child
    }

    private func isOverlayPresented(_ presentation: OverlayPresentation) -> Binding<Bool> {
        Binding(
            get: { overlayChild(presentation) != nil },
            set: { isPresented in
                if !isPresented, let child = overlayChild(presentation) {
                    registry.dismissSheet(child: child)
                }
            }
        )
    }

    @ViewBuilder
    private func overlayContent(_ presentation: OverlayPresentation) -> some View {
        if let child = overlayChild(presentation) {
            registry.sheet(for: child)
                .blurImage(appUiState.blurImage)
        }
    }

    private func requestNotificationPermission() {
        Task {
            do {
                let granted = try await UNUserNotificationCenter.current()
                    .requestAuthorization(options: [.alert, .badge, .sound])
                rootPresenter.onNotificationPermissionResult(granted: granted)
            } catch {
                rootPresenter.onNotificationPermissionResult(granted: false)
            }
        }
    }
}
