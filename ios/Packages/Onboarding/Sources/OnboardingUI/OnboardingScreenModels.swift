import Components
import Models

public enum OnboardingScreenPage: CaseIterable {
    case welcome
    case theme
    case notifications
    case privacy
    case signIn
}

public struct OnboardingScreenMessage: Equatable {
    public let id: Int64
    public let text: String

    public init(id: Int64, text: String) {
        self.id = id
        self.text = text
    }
}

public extension OnboardingScreen {
    struct State {
        public let pages: [OnboardingScreenPage]
        public let currentPage: OnboardingScreenPage
        public let posterUrls: [String]
        public let themes: [Theme]
        public let selectedTheme: Theme
        public let crashReportsEnabled: Bool
        public let showUsageSharing: Bool
        public let usageSharingEnabled: Bool
        public let isRequestingPermission: Bool
        public let providers: [SwiftAuthProvider]
        public let signingInProviderId: String?
        public let message: OnboardingScreenMessage?

        public init(
            pages: [OnboardingScreenPage],
            currentPage: OnboardingScreenPage,
            posterUrls: [String],
            themes: [Theme],
            selectedTheme: Theme,
            crashReportsEnabled: Bool,
            showUsageSharing: Bool,
            usageSharingEnabled: Bool,
            isRequestingPermission: Bool,
            providers: [SwiftAuthProvider],
            signingInProviderId: String?,
            message: OnboardingScreenMessage?
        ) {
            self.pages = pages
            self.currentPage = currentPage
            self.posterUrls = posterUrls
            self.themes = themes
            self.selectedTheme = selectedTheme
            self.crashReportsEnabled = crashReportsEnabled
            self.showUsageSharing = showUsageSharing
            self.usageSharingEnabled = usageSharingEnabled
            self.isRequestingPermission = isRequestingPermission
            self.providers = providers
            self.signingInProviderId = signingInProviderId
            self.message = message
        }
    }

    enum Action {
        case getStartedClicked
        case skipClicked
        case backClicked
        case themeSelected(Theme)
        case themeContinueClicked
        case enableNotificationsClicked
        case skipNotificationsClicked
        case crashReportsToggled(Bool)
        case usageSharingToggled(Bool)
        case privacyPolicyClicked
        case privacyContinueClicked
        case providerClicked(id: String)
        case skipSignInClicked
        case messageShown(id: Int64)
    }
}

extension OnboardingScreen.Action: Equatable where Theme: Equatable {}
