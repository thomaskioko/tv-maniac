import Components
import DesignSystem
import Models
import SwiftUI

#if DEBUG
    enum OnboardingPreviewTheme: String, CaseIterable, ThemeItem {
        case system, light, dark, autumn, aqua, amber, snow, terminal, crimson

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
            case .terminal: .terminal
            case .crimson: .crimson
            }
        }
    }

    enum OnboardingPreviewSamples {
        static let providers = [
            SwiftAuthProvider(id: "TRAKT", label: "Continue with Trakt", logoName: "TraktMono"),
            SwiftAuthProvider(id: "SIMKL", label: "Continue with Simkl", logoName: "SimklMono"),
        ]

        static let labels = OnboardingLabels(
            appName: "TvManiac",
            headline: "Track every show you watch.",
            description: "Keep your shows, episodes and watch history in one place.",
            getStarted: "Get started",
            continueButton: "Continue",
            themeTitle: "Make it yours",
            themeDescription: "Pick a theme. You can change it later in Settings.",
            notificationsTitle: "Never miss new episodes",
            notificationsDescription: "Get notified when episodes from your followed shows are about to air so you never miss a premiere.",
            enableNotifications: "Enable Notifications",
            skipNotifications: "Not Now",
            privacyTitle: "Help improve TvManiac?",
            privacyDescription: "Choose what you want to share.",
            crashReportsTitle: "Crash reports",
            crashReportsDescription: "Reports help find and fix crashes. They go to Firebase Crashlytics and Sentry.",
            usageSharingTitle: "App usage",
            usageSharingDescription: "Share which features you use, so that we know what to improve.",
            privacyPolicy: "Privacy Policy",
            privacyFooter: "You can change crash reports later in Settings, under Privacy.",
            signInTitle: "Sync your shows",
            signInDescription: "Sign in to keep your shows and history in sync, or continue without an account.",
            skipSignIn: "Continue without an account",
            step: { current, count in "Step \(current) of \(count)" }
        )

        static func state(
            _ page: OnboardingScreenPage,
            pages: [OnboardingScreenPage] = OnboardingScreenPage.allCases,
            themes: [OnboardingPreviewTheme] = OnboardingPreviewTheme.allCases,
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
