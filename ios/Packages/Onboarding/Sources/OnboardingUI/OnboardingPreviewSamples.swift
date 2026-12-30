import Components
import DesignSystem
import Models
import SwiftUI

#if DEBUG
    enum OnboardingPreviewTheme: String, CaseIterable, ThemeItem {
        case system, light, dark, autumn, aqua, amber, snow

        var id: String {
            rawValue
        }

        var displayName: String {
            rawValue.capitalized
        }

        var backgroundColor: Color {
            colors.background
        }

        var accentColor: Color {
            colors.secondary
        }

        var onAccentColor: Color {
            colors.onSecondary
        }

        var isSystemTheme: Bool {
            self == .system
        }

        var isPremium: Bool {
            ![.system, .light, .dark].contains(self)
        }

        private var colors: TvManiacColorScheme {
            switch self {
            case .system, .light: .light
            case .dark: .dark
            case .autumn: .autumn
            case .aqua: .aqua
            case .amber: .amber
            case .snow: .snow
            }
        }
    }

    enum OnboardingPreviewSamples {
        static let themes: [OnboardingPreviewTheme] = [.system, .light, .dark, .autumn, .aqua, .amber]
        static let providers = [
            SwiftAuthProvider(id: "TRAKT", label: "Continue with Trakt", logoName: "TraktMono"),
            SwiftAuthProvider(id: "SIMKL", label: "Continue with Simkl", logoName: "SimklMono"),
        ]

        static let labels = OnboardingLabels(
            appName: "TvManiac",
            headline: "Never miss a show",
            description: "Track your favorite shows, know when new episodes air, and find what to watch next.",
            next: "Next",
            skip: "Skip",
            back: "Back",
            themeTitle: "Choose your theme",
            themeDescription: "Customize the style of your app.\nMake it yours.",
            themeFooter: "Settings has more themes, and you can switch at any time.",
            notificationsTitle: "Never miss new episodes",
            notificationsDescription: "Get notified when episodes from your followed shows are about to air so you never miss a premiere.",
            sampleNotifications: [
                OnboardingSampleNotification(show: "Severance", message: "New episode: Cold Harbor - S2E10"),
                OnboardingSampleNotification(show: "The Last of Us", message: "New episode: Convergence - S2E7"),
            ],
            notificationsFooter: "You can change this at any time in Settings.",
            enableNotifications: "Enable Notifications",
            skipNotifications: "Not Now",
            privacyTitle: "Help us improve",
            privacyDescription: "This info helps us improve the app experience. It never includes your username, email address or account id.",
            crashReportsTitle: "Crash reports",
            crashReportsDescription: "Tell us when the app crashes, so that we can fix it. Sent to Firebase Crashlytics and Sentry.",
            usageSharingTitle: "App usage",
            usageSharingDescription: "Share which features you use, so that we know what to improve.",
            privacyPolicy: "Privacy Policy",
            privacyFooter: "The same switch is in Settings, under Privacy.",
            signInTitle: "Connect & Sync",
            signInDescription: "Save your progress, discover new titles, and sync your content across all devices.",
            skipSignIn: "Continue without an account",
            step: { current, count in "Step \(current) of \(count)" }
        )

        static func state(
            _ page: OnboardingScreenPage,
            pages: [OnboardingScreenPage] = OnboardingScreenPage.allCases,
            posterUrls: [String] = [],
            themes: [OnboardingPreviewTheme] = themes,
            selectedTheme: OnboardingPreviewTheme = .system,
            showUsageSharing: Bool = false,
            isRequestingPermission: Bool = false,
            providers: [SwiftAuthProvider] = providers,
            signingInProviderId: String? = nil,
            message: OnboardingScreenMessage? = nil
        ) -> OnboardingScreen<OnboardingPreviewTheme>.State {
            OnboardingScreen<OnboardingPreviewTheme>.State(
                pages: pages,
                currentPage: page,
                posterUrls: posterUrls,
                themes: themes,
                selectedTheme: selectedTheme,
                crashReportsEnabled: true,
                showUsageSharing: showUsageSharing,
                usageSharingEnabled: false,
                isRequestingPermission: isRequestingPermission,
                providers: providers,
                signingInProviderId: signingInProviderId,
                message: message
            )
        }
    }

    private func previewScreen(_ state: OnboardingScreen<OnboardingPreviewTheme>.State) -> some View {
        OnboardingScreen(state: state, labels: OnboardingPreviewSamples.labels, onAction: { _ in })
            .appPreview()
    }

    #Preview("Welcome") {
        previewScreen(OnboardingPreviewSamples.state(.welcome))
    }

    #Preview("Welcome with posters") {
        previewScreen(
            OnboardingPreviewSamples.state(
                .welcome,
                posterUrls: ["https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg"]
            )
        )
    }

    #Preview("Theme") {
        previewScreen(OnboardingPreviewSamples.state(.theme, selectedTheme: .dark))
    }

    #Preview("Custom themes locked") {
        previewScreen(OnboardingPreviewSamples.state(.theme, themes: [.system, .light, .dark]))
    }

    #Preview("Notifications") {
        previewScreen(OnboardingPreviewSamples.state(.notifications))
    }

    #Preview("Requesting permission") {
        previewScreen(OnboardingPreviewSamples.state(.notifications, isRequestingPermission: true))
    }

    #Preview("Crash reports") {
        previewScreen(OnboardingPreviewSamples.state(.privacy))
    }

    #Preview("Sign in") {
        previewScreen(OnboardingPreviewSamples.state(.signIn))
    }

    #Preview("Signing in") {
        previewScreen(OnboardingPreviewSamples.state(.signIn, signingInProviderId: "TRAKT"))
    }

    #Preview("Sign-in error") {
        previewScreen(
            OnboardingPreviewSamples.state(
                .signIn,
                message: OnboardingScreenMessage(id: 1, text: "Sign-in failed. Please try again.")
            )
        )
    }
#endif
