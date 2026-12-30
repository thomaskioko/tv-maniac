import Models
import OnboardingUI
import TvManiac
import TvManiacKit

extension OnboardingState {
    func toScreenState() -> OnboardingScreen<DeviceAppTheme>.State {
        OnboardingScreen<DeviceAppTheme>.State(
            pages: pages.compactMap { ($0 as? OnboardingPage)?.toSwift() },
            currentPage: currentPage.toSwift(),
            posterUrls: posters.compactMap { ($0 as? OnboardingPoster)?.posterUrl },
            themes: themes.compactMap { ($0 as? TvManiac.Theme)?.toDeviceAppTheme() },
            selectedTheme: theme.toDeviceAppTheme(),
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
