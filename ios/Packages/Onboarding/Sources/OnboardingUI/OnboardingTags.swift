import SwiftUI

public struct OnboardingTags {
    let screen: String?
    let stepDots: String?
    let backButton: String?
    let page: (OnboardingScreenPage) -> String?
    let getStartedButton: String?
    let skipLink: String?
    let themeOption: (String) -> String?
    let themeContinueButton: String?
    let enableNotificationsButton: String?
    let skipNotificationsButton: String?
    let notificationsNextButton: String?
    let crashReportsSwitch: String?
    let usageSharingSwitch: String?
    let privacyContinueButton: String?
    let privacyPolicyLink: String?
    let providerButton: (String) -> String?
    let skipSignInLink: String?
    let signInNextButton: String?

    public init(
        screen: String?,
        stepDots: String?,
        backButton: String?,
        page: @escaping (OnboardingScreenPage) -> String?,
        getStartedButton: String?,
        skipLink: String?,
        themeOption: @escaping (String) -> String?,
        themeContinueButton: String?,
        enableNotificationsButton: String?,
        skipNotificationsButton: String?,
        notificationsNextButton: String?,
        crashReportsSwitch: String?,
        usageSharingSwitch: String?,
        privacyContinueButton: String?,
        privacyPolicyLink: String?,
        providerButton: @escaping (String) -> String?,
        skipSignInLink: String?,
        signInNextButton: String?
    ) {
        self.screen = screen
        self.stepDots = stepDots
        self.backButton = backButton
        self.page = page
        self.getStartedButton = getStartedButton
        self.skipLink = skipLink
        self.themeOption = themeOption
        self.themeContinueButton = themeContinueButton
        self.enableNotificationsButton = enableNotificationsButton
        self.skipNotificationsButton = skipNotificationsButton
        self.notificationsNextButton = notificationsNextButton
        self.crashReportsSwitch = crashReportsSwitch
        self.usageSharingSwitch = usageSharingSwitch
        self.privacyContinueButton = privacyContinueButton
        self.privacyPolicyLink = privacyPolicyLink
        self.providerButton = providerButton
        self.skipSignInLink = skipSignInLink
        self.signInNextButton = signInNextButton
    }

    static let none = OnboardingTags(
        screen: nil,
        stepDots: nil,
        backButton: nil,
        page: { _ in nil },
        getStartedButton: nil,
        skipLink: nil,
        themeOption: { _ in nil },
        themeContinueButton: nil,
        enableNotificationsButton: nil,
        skipNotificationsButton: nil,
        notificationsNextButton: nil,
        crashReportsSwitch: nil,
        usageSharingSwitch: nil,
        privacyContinueButton: nil,
        privacyPolicyLink: nil,
        providerButton: { _ in nil },
        skipSignInLink: nil,
        signInNextButton: nil
    )
}

public extension EnvironmentValues {
    @Entry var onboardingTags: OnboardingTags = .none
}
