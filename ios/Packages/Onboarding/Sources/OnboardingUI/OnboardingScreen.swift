import Components
import DesignSystem
import SwiftUI

public struct OnboardingScreen<Theme: ThemeItem>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.onboardingTags) private var tags
    @SwiftUI.State private var shownPage: OnboardingScreenPage
    @SwiftUI.State private var runningSlides = 0
    @SwiftUI.State private var isGoingBack = false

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
            StepDots(
                pages: state.pages,
                currentPage: state.currentPage,
                isOverPosters: state.currentPage == .signIn && !state.posterUrls.isEmpty,
                stepLabel: labels.step
            )

            ZStack {
                page
                    .geometryGroup()
                    .screenTag(tags.page(shownPage))
                    .id(shownPage)
                    .transition(pageTransition)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .allowsHitTesting(runningSlides == 0)
        }
        .background(background)
        .overlay { message }
        .animation(themeAnimation, value: theme.colors.background)
        .animation(themeAnimation, value: theme.colors.secondary)
        .animation(themeAnimation, value: state.selectedTheme.id)
        .screenTag(tags.screen)
        .onChange(of: state.currentPage) { oldPage, newPage in
            runningSlides += 1
            isGoingBack = isPage(newPage, before: oldPage)
            DispatchQueue.main.async { slide(to: newPage) }
        }
    }

    @ViewBuilder
    private var page: some View {
        switch shownPage {
        case .welcome:
            WelcomePage(labels: labels, onAction: send)
        case .theme:
            ThemePage(
                themes: state.themes,
                selectedTheme: state.selectedTheme,
                labels: labels,
                onAction: send
            )
        case .notifications:
            NotificationsPage(
                isRequestingPermission: state.isRequestingPermission,
                labels: labels,
                onAction: send
            )
        case .privacy:
            PrivacyPage(state: state, labels: labels, onAction: send)
        case .signIn:
            SignInPage(
                providers: state.providers,
                signingInProviderId: state.signingInProviderId,
                labels: labels,
                onAction: send
            )
        }
    }

    @ViewBuilder
    private var message: some View {
        if state.currentPage == .signIn {
            Color.clear
                .allowsHitTesting(false)
                .toastView(toast: Binding(get: { toast }, set: { _ in }))
        }
    }

    private var toast: Toast? {
        state.message.map { message in
            Toast(
                type: .error,
                message: message.text,
                duration: 3.5,
                messageId: message.id,
                onDismiss: { onAction(.messageShown(id: message.id)) }
            )
        }
    }

    private var background: some View {
        ZStack {
            theme.colors.background
            AccentGlow()
            posterWall
        }
        .ignoresSafeArea()
    }

    private var posterWall: some View {
        GeometryReader { geometry in
            if state.currentPage == .welcome || state.currentPage == .signIn {
                PosterWall(posterUrls: state.posterUrls)
                    .frame(height: geometry.size.height * 0.62)
                    .transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.3), value: state.currentPage)
    }

    private var themeAnimation: Animation? {
        reduceMotion ? nil : .easeInOut(duration: 0.2)
    }

    private func isPage(_ page: OnboardingScreenPage, before other: OnboardingScreenPage) -> Bool {
        let pages = OnboardingScreenPage.allCases
        guard let index = pages.firstIndex(of: page), let otherIndex = pages.firstIndex(of: other) else { return false }
        return index < otherIndex
    }

    private func slide(to page: OnboardingScreenPage) {
        withAnimation(.easeInOut(duration: 0.3)) {
            shownPage = page
        } completion: {
            runningSlides -= 1
        }
    }

    private var pageTransition: AnyTransition {
        let change: AnyTransition = reduceMotion
            ? .opacity
            : .asymmetric(
                insertion: .move(edge: isGoingBack ? .leading : .trailing),
                removal: .move(edge: isGoingBack ? .trailing : .leading)
            )
        return change.combined(with: AnyTransition(LeavingPageHidden()))
    }

    private func send(_ action: Action) {
        guard runningSlides == 0 else { return }
        onAction(action)
    }
}

private struct LeavingPageHidden: Transition {
    func body(content: Content, phase: TransitionPhase) -> some View {
        content.accessibilityHidden(phase == .didDisappear)
    }
}
