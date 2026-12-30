import Components
import DesignSystem
import OnboardingUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct OnboardingView: View {
    @State private var showPolicy = false

    private let presenter: OnboardingPresenter
    @StateValue private var uiState: OnboardingState

    public init(presenter: OnboardingPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        OnboardingScreen(
            state: uiState.toScreenState(),
            labels: .localized,
            onAction: handle
        )
        .environment(\.onboardingTags, .kotlin)
        .sheet(isPresented: $showPolicy) {
            if let url = URL(string: uiState.privacyPolicyUrl) {
                SFSafariViewWrapper(url: url)
                    .appTint()
                    .appTheme()
            }
        }
    }

    private func handle(_ action: OnboardingScreen<DeviceAppTheme>.Action) {
        switch action {
        case .getStartedClicked:
            presenter.dispatch(action: OnboardingGetStartedClicked.shared)
        case .skipClicked:
            presenter.dispatch(action: OnboardingSkipClicked.shared)
        case .backClicked:
            presenter.dispatch(action: OnboardingBackClicked.shared)
        case let .themeSelected(theme):
            presenter.dispatch(action: OnboardingThemeSelected(theme: theme.toThemeModel().theme))
        case .themeContinueClicked:
            presenter.dispatch(action: OnboardingThemeContinueClicked.shared)
        case .enableNotificationsClicked:
            presenter.dispatch(action: OnboardingEnableNotificationsClicked.shared)
        case .skipNotificationsClicked:
            presenter.dispatch(action: OnboardingSkipNotificationsClicked.shared)
        case let .crashReportsToggled(enabled):
            presenter.dispatch(action: OnboardingCrashReportsToggled(enabled: enabled))
        case let .usageSharingToggled(enabled):
            presenter.dispatch(action: OnboardingUsageSharingToggled(enabled: enabled))
        case .privacyPolicyClicked:
            showPolicy = true
        case .privacyContinueClicked:
            presenter.dispatch(action: OnboardingPrivacyContinueClicked.shared)
        case let .providerClicked(id):
            presenter.dispatch(
                action: OnboardingProviderClicked(provider: id == OnboardingSyncProvider.simkl.name ? .simkl : .trakt)
            )
        case .skipSignInClicked:
            presenter.dispatch(action: OnboardingSkipSignInClicked.shared)
        case let .messageShown(id):
            presenter.dispatch(action: OnboardingMessageShown(id: id))
        }
    }
}
