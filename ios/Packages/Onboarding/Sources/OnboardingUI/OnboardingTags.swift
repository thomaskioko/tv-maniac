import SwiftUI

public struct OnboardingTags {
    let screen: String?
    let stepProgress: String?
    let page: (OnboardingScreenPage) -> String?
    let getStartedButton: String?
    let themeOption: (String) -> String?
    let themeContinueButton: String?
    let enableNotificationsButton: String?
    let skipNotificationsButton: String?
    let crashReportsSwitch: String?
    let usageSharingSwitch: String?
    let privacyContinueButton: String?
    let privacyPolicyLink: String?
    let providerButton: (String) -> String?
    let skipSignInLink: String?

    public init(
        screen: String?,
        stepProgress: String?,
        page: @escaping (OnboardingScreenPage) -> String?,
        getStartedButton: String?,
        themeOption: @escaping (String) -> String?,
        themeContinueButton: String?,
        enableNotificationsButton: String?,
        skipNotificationsButton: String?,
        crashReportsSwitch: String?,
        usageSharingSwitch: String?,
        privacyContinueButton: String?,
        privacyPolicyLink: String?,
        providerButton: @escaping (String) -> String?,
        skipSignInLink: String?
    ) {
        self.screen = screen
        self.stepProgress = stepProgress
        self.page = page
        self.getStartedButton = getStartedButton
        self.themeOption = themeOption
        self.themeContinueButton = themeContinueButton
        self.enableNotificationsButton = enableNotificationsButton
        self.skipNotificationsButton = skipNotificationsButton
        self.crashReportsSwitch = crashReportsSwitch
        self.usageSharingSwitch = usageSharingSwitch
        self.privacyContinueButton = privacyContinueButton
        self.privacyPolicyLink = privacyPolicyLink
        self.providerButton = providerButton
        self.skipSignInLink = skipSignInLink
    }

    static let none = OnboardingTags(
        screen: nil,
        stepProgress: nil,
        page: { _ in nil },
        getStartedButton: nil,
        themeOption: { _ in nil },
        themeContinueButton: nil,
        enableNotificationsButton: nil,
        skipNotificationsButton: nil,
        crashReportsSwitch: nil,
        usageSharingSwitch: nil,
        privacyContinueButton: nil,
        privacyPolicyLink: nil,
        providerButton: { _ in nil },
        skipSignInLink: nil
    )
}

public extension EnvironmentValues {
    @Entry var onboardingTags: OnboardingTags = .none
}
