import Components
import DesignSystem
import SwiftUI

public struct OnboardingScreen<Theme: ThemeItem>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.onboardingTags) private var tags
    @SwiftUI.State private var shownPage: OnboardingScreenPage

    private let state: State
    private let labels: OnboardingLabels
    private let onAction: (Action) -> Void

    public init(state: State, labels: OnboardingLabels, onAction: @escaping (Action) -> Void) {
        self.state = state
        self.labels = labels
        self.onAction = onAction
        _shownPage = SwiftUI.State(initialValue: state.currentPage)
    }

    public var body: some View {
        VStack(spacing: theme.spacing.none) {
            StepProgress(pages: state.pages, currentPage: state.currentPage, stepLabel: labels.step)

            ZStack {
                page
                    .screenTag(tags.page(shownPage))
                    .id(shownPage)
                    .transition(.move(edge: .trailing))
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(background)
        .screenTag(tags.screen)
        .onChange(of: state.currentPage) { _, newPage in
            withAnimation(.easeInOut(duration: 0.3)) {
                shownPage = newPage
            }
        }
    }

    @ViewBuilder
    private var page: some View {
        switch shownPage {
        case .welcome:
            WelcomePage(labels: labels, onAction: onAction)
        case .theme:
            ThemePage(
                themes: state.themes,
                selectedTheme: state.selectedTheme,
                labels: labels,
                onAction: onAction
            )
        case .notifications:
            NotificationsPage(
                isRequestingPermission: state.isRequestingPermission,
                labels: labels,
                onAction: onAction
            )
        case .privacy:
            PrivacyPage(state: state, labels: labels, onAction: onAction)
        case .signIn:
            SignInPage(
                providers: state.providers,
                signingInProviderId: state.signingInProviderId,
                labels: labels,
                onAction: onAction
            )
        }
    }

    private var background: some View {
        ZStack {
            theme.colors.background
            LinearGradient(
                stops: [
                    .init(color: theme.colors.secondary.opacity(0.16), location: 0),
                    .init(color: theme.colors.secondary.opacity(0), location: 0.6),
                ],
                startPoint: .top,
                endPoint: .bottom
            )
        }
        .ignoresSafeArea()
    }
}
