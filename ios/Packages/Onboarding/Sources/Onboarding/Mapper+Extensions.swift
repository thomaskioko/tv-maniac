import Models
import OnboardingUI
import TvManiac
import TvManiacKit

extension OnboardingState {
    func toScreenState() -> OnboardingScreen<DeviceAppTheme>.State {
        OnboardingScreen<DeviceAppTheme>.State(
            pages: pages.compactMap { ($0 as? OnboardingPage)?.toSwift() },
            currentPage: currentPage.toSwift(),
            themes: OnboardingTheme.entries.map { $0.toDeviceAppTheme() },
            selectedTheme: theme?.toDeviceAppTheme() ?? .system,
            crashReportsEnabled: crashReportsEnabled,
            showUsageSharing: showUsageSharing,
            usageSharingEnabled: usageSharingEnabled,
            isRequestingPermission: isRequestingPermission,
            providers: providers.compactMap { $0 as? OnboardingAuthProvider }.map { option in
                SwiftAuthProvider(
                    id: option.provider.name,
                    label: option.label,
                    logoName: option.provider == .simkl ? "SimklMono" : "TraktMono"
                )
            },
            signingInProviderId: signingInProvider?.name,
            message: message.map { OnboardingScreenMessage(id: $0.id, text: $0.message) }
        )
    }
}

extension OnboardingTheme {
    func toDeviceAppTheme() -> DeviceAppTheme {
        switch self {
        case .light: .light
        case .dark: .dark
        default: .system
        }
    }
}

private extension OnboardingPage {
    func toSwift() -> OnboardingScreenPage {
        switch self {
        case .theme: .theme
        case .notifications: .notifications
        case .privacy: .privacy
        case .signIn: .signIn
        default: .welcome
        }
    }
}
