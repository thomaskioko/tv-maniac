import Components
import DesignSystem
import Home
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
    @StateValue private var accountLimitBannerVisible: KotlinBoolean
    @StateValue private var connectivityBannerState: ConnectivityBannerState
    @StateObject private var store = SettingsAppStorage.shared
    @EnvironmentObject private var appDelegate: AppDelegate
    @State private var rationaleActionTaken = false

    public init(rootPresenter: RootPresenter, navigator: Navigator, registry: ScreenRegistry) {
        self.rootPresenter = rootPresenter
        self.navigator = navigator
        self.registry = registry
        _appUiState = .init(rootPresenter.appUiStateValue)
        _notificationPermissionState = .init(rootPresenter.notificationPermissionStateValue)
        _episodeSheetSlot = .init(rootPresenter.episodeSheetSlotValue)
        _accountLimitBannerVisible = .init(rootPresenter.accountLimitBannerVisibleValue)
        _connectivityBannerState = .init(rootPresenter.connectivityBannerStateValue)
    }

    public var body: some View {
        SplashView {
            if let homePresenter = rootPresenter.homeTabs as? HomePresenter {
                TabBarView(
                    presenter: homePresenter,
                    navigator: navigator,
                    registry: registry
                )
                .overlay(alignment: .top) {
                    if accountLimitBannerVisible.boolValue {
                        AccountLimitBanner(onDismiss: { rootPresenter.onDismissAccountLimitBanner() })
                            .transition(.move(edge: .top).combined(with: .opacity))
                    }
                }
                .animation(.spring(), value: accountLimitBannerVisible.boolValue)
                .overlay(alignment: .top) {
                    if connectivityBannerState != ConnectivityBannerState.hidden {
                        OfflineBanner(
                            isBackOnline: connectivityBannerState == ConnectivityBannerState.backonline,
                            onDismiss: { rootPresenter.onDismissOfflineBanner() }
                        )
                        .transition(.move(edge: .top).combined(with: .opacity))
                    }
                }
                .animation(.spring(), value: connectivityBannerState)
            }
        }
        .appTheme()
        .hapticFeedbackEnabled(appUiState.hapticFeedbackEnabled)
        .blurImage(appUiState.blurImage)
        .liquidGlassEnabled(appUiState.liquidGlassEnabled)
        .sheet(
            isPresented: Binding(
                get: { episodeSheetSlot.child != nil },
                set: { isPresented in
                    if !isPresented, let child = episodeSheetSlot.child?.instance {
                        registry.dismissSheet(child: child)
                    }
                }
            )
        ) {
            if let child = episodeSheetSlot.child?.instance {
                registry.sheet(for: child)
                    .blurImage(appUiState.blurImage)
                    .liquidGlassEnabled(appUiState.liquidGlassEnabled)
            }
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
                title: String(\.notification_rationale_title),
                message: String(\.notification_rationale_message),
                enableButtonText: String(\.notification_rationale_enable),
                dismissButtonText: String(\.notification_rationale_not_now),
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
            .presentationDetents([.medium])
            .presentationDragIndicator(.visible)
            .appTheme()
            .liquidGlassEnabled(appUiState.liquidGlassEnabled)
        }
        .debugTapGesture(isEnabled: appDelegate.isDebug) {
            rootPresenter.onDeepLink(
                destination: DeepLink.DebugMenu.shared
            )
        }
        .onChange(of: notificationPermissionState.requestPermission) { _, _ in
            requestNotificationPermissionIfNeeded()
        }
        .onChange(of: notificationPermissionState.showRationale) { _, _ in
            requestNotificationPermissionIfNeeded()
        }
    }

    private func requestNotificationPermissionIfNeeded() {
        guard notificationPermissionState.requestPermission,
              !notificationPermissionState.showRationale else { return }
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
