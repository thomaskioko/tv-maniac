public struct OnboardingLabels {
    let appName: String
    let headline: String
    let description: String
    let next: String
    let skip: String
    let back: String
    let themeTitle: String
    let themeDescription: String
    let themeFooter: String
    let notificationsTitle: String
    let notificationsDescription: String
    let sampleNotifications: [OnboardingSampleNotification]
    let notificationsFooter: String
    let enableNotifications: String
    let skipNotifications: String
    let privacyTitle: String
    let privacyDescription: String
    let crashReportsTitle: String
    let crashReportsDescription: String
    let usageSharingTitle: String
    let usageSharingDescription: String
    let privacyPolicy: String
    let privacyFooter: String
    let signInTitle: String
    let signInDescription: String
    let skipSignIn: String
    let step: (_ current: Int, _ count: Int) -> String

    public init(
        appName: String,
        headline: String,
        description: String,
        next: String,
        skip: String,
        back: String,
        themeTitle: String,
        themeDescription: String,
        themeFooter: String,
        notificationsTitle: String,
        notificationsDescription: String,
        sampleNotifications: [OnboardingSampleNotification],
        notificationsFooter: String,
        enableNotifications: String,
        skipNotifications: String,
        privacyTitle: String,
        privacyDescription: String,
        crashReportsTitle: String,
        crashReportsDescription: String,
        usageSharingTitle: String,
        usageSharingDescription: String,
        privacyPolicy: String,
        privacyFooter: String,
        signInTitle: String,
        signInDescription: String,
        skipSignIn: String,
        step: @escaping (_ current: Int, _ count: Int) -> String
    ) {
        self.appName = appName
        self.headline = headline
        self.description = description
        self.next = next
        self.skip = skip
        self.back = back
        self.themeTitle = themeTitle
        self.themeDescription = themeDescription
        self.themeFooter = themeFooter
        self.notificationsTitle = notificationsTitle
        self.notificationsDescription = notificationsDescription
        self.sampleNotifications = sampleNotifications
        self.notificationsFooter = notificationsFooter
        self.enableNotifications = enableNotifications
        self.skipNotifications = skipNotifications
        self.privacyTitle = privacyTitle
        self.privacyDescription = privacyDescription
        self.crashReportsTitle = crashReportsTitle
        self.crashReportsDescription = crashReportsDescription
        self.usageSharingTitle = usageSharingTitle
        self.usageSharingDescription = usageSharingDescription
        self.privacyPolicy = privacyPolicy
        self.privacyFooter = privacyFooter
        self.signInTitle = signInTitle
        self.signInDescription = signInDescription
        self.skipSignIn = skipSignIn
        self.step = step
    }
}

public struct OnboardingSampleNotification: Hashable {
    let show: String
    let message: String

    public init(show: String, message: String) {
        self.show = show
        self.message = message
    }
}
