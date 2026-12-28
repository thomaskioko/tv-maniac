import Components
import DesignSystem
import Models
import SwiftUI

public struct DiscoverScreen<Content: View>: View {
    public struct State {
        public let title: String
        public let isLoading: Bool
        public let isEmpty: Bool
        public let showError: Bool
        public let errorMessage: String?
        public let isRefreshing: Bool
        public let emptyContentText: String
        public let emptyMessageText: String
        public let retryText: String

        public init(
            title: String,
            isLoading: Bool,
            isEmpty: Bool,
            showError: Bool,
            errorMessage: String?,
            isRefreshing: Bool,
            emptyContentText: String,
            emptyMessageText: String,
            retryText: String
        ) {
            self.title = title
            self.isLoading = isLoading
            self.isEmpty = isEmpty
            self.showError = showError
            self.errorMessage = errorMessage
            self.isRefreshing = isRefreshing
            self.emptyContentText = emptyContentText
            self.emptyMessageText = emptyMessageText
            self.retryText = retryText
        }
    }

    @Environment(\.appTheme) private var appTheme

    private let state: State
    @Binding private var toast: Toast?
    private let searchButtonTag: String?
    private let content: Content
    private let onSearchClicked: () -> Void
    private let onRefresh: () -> Void

    @SwiftUI.State private var showGlass: Double = 0
    @SwiftUI.State private var pullOffset: CGFloat = 0
    @SwiftUI.State private var isRefreshingLocal: Bool = false
    @SwiftUI.State private var isScrollInteracting: Bool = false

    public init(
        state: State,
        toast: Binding<Toast?>,
        searchButtonTag: String? = nil,
        onSearchClicked: @escaping () -> Void,
        onRefresh: @escaping () -> Void,
        @ViewBuilder content: () -> Content
    ) {
        self.state = state
        _toast = toast
        self.searchButtonTag = searchButtonTag
        self.onSearchClicked = onSearchClicked
        self.onRefresh = onRefresh
        self.content = content()
    }

    public var body: some View {
        Group {
            if state.isLoading {
                LoadingIndicatorView()
            } else if state.isEmpty {
                emptyView
            } else if state.showError {
                EmptyStateView(
                    systemName: "exclamationmark.arrow.triangle.2.circlepath",
                    title: state.errorMessage ?? "",
                    buttonText: state.retryText,
                    action: onRefresh
                )
            } else {
                discoverLoadedContent
            }
        }
        .appScreen()
    }

    private var discoverLoadedContent: some View {
        ZStack(alignment: .top) {
            discoverScrollView

            LinearGradient(
                colors: [
                    appTheme.colors.background.opacity(0.6),
                    appTheme.colors.background.opacity(0.3),
                    .clear,
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .frame(height: 150)
            .ignoresSafeArea(.container, edges: .horizontal)
            .allowsHitTesting(false)

            if pullOffset > 0 {
                let progress = min(pullOffset / RefreshConstants.threshold, 1.0)

                ProgressView()
                    .progressViewStyle(CircularProgressViewStyle(tint: appTheme.colors.onSurface))
                    .scaleEffect(2.0)
                    .opacity(max(0.6, Double(progress)))
                    .padding(.top, RefreshConstants.indicatorTopPadding)
                    .allowsHitTesting(false)
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button(action: onSearchClicked) {
                    Image(systemName: "magnifyingglass")
                }
                .tint(appTheme.colors.onSurface)
                .testTag(searchButtonTag)
            }
        }
        .scrollEdgeEffectHidden(showGlass == 0, for: .top)
        .scrollEdgeEffectHidden(for: .bottom)
        .ignoresSafeArea(edges: .top)
        .onDisappear {
            showGlass = 0
        }
        .onChange(of: state.isRefreshing) { _, newValue in
            if !newValue, isRefreshingLocal {
                withAnimation(.easeOut(duration: AnimationConstants.defaultDuration)) {
                    isRefreshingLocal = false
                }
            }
        }
        .toastView(toast: $toast)
    }

    private var discoverScrollView: some View {
        scrollViewContent
            .onScrollGeometryChange(for: CGFloat.self) { geometry in
                geometry.contentOffset.y
            } action: { _, newValue in
                if !isRefreshingLocal, isScrollInteracting {
                    pullOffset = max(0, -newValue)
                }
            }
            .onScrollPhaseChange { oldPhase, newPhase in
                isScrollInteracting = newPhase == .interacting
                if oldPhase == .interacting {
                    if !isRefreshingLocal, pullOffset >= RefreshConstants.threshold {
                        isRefreshingLocal = true
                        onRefresh()
                    }
                    pullOffset = 0
                }
            }
    }

    private var scrollViewContent: some View {
        ScrollView(showsIndicators: false) {
            VStack(spacing: 0) {
                content
            }
        }
        .coordinateSpace(name: "discoverScroll")
        .onPreferenceChange(DiscoverScrollOffsetKey.self) { value in
            DispatchQueue.main.async {
                showGlass = value < 0
                    ? ParallaxConstants.glassOpacity(from: value)
                    : 0
            }
        }
    }

    private var emptyView: some View {
        EmptyStateView(
            systemName: "list.bullet.below.rectangle",
            title: state.emptyContentText,
            message: state.emptyMessageText,
            buttonText: state.retryText,
            action: onRefresh
        )
    }
}

private enum RefreshConstants {
    static let threshold: CGFloat = 80
    static let indicatorTopPadding: CGFloat = 100
}

#Preview("Loading") {
    DiscoverScreen(
        state: DiscoverScreen.State(
            title: "Discover",
            isLoading: true,
            isEmpty: false,
            showError: false,
            errorMessage: nil,
            isRefreshing: false,
            emptyContentText: "Nothing to show",
            emptyMessageText: "Try again in a few minutes.",
            retryText: "Retry"
        ),
        toast: .constant(nil),
        onSearchClicked: {},
        onRefresh: {}
    ) {
        EmptyView()
    }
    .appPreview()
}

#Preview("Empty") {
    DiscoverScreen(
        state: DiscoverScreen.State(
            title: "Discover",
            isLoading: false,
            isEmpty: true,
            showError: false,
            errorMessage: nil,
            isRefreshing: false,
            emptyContentText: "Nothing to show",
            emptyMessageText: "Try again in a few minutes.",
            retryText: "Retry"
        ),
        toast: .constant(nil),
        onSearchClicked: {},
        onRefresh: {}
    ) {
        EmptyView()
    }
    .appPreview()
}

#Preview("Error") {
    DiscoverScreen(
        state: DiscoverScreen.State(
            title: "Discover",
            isLoading: false,
            isEmpty: false,
            showError: true,
            errorMessage: "Something went wrong",
            isRefreshing: false,
            emptyContentText: "Nothing to show",
            emptyMessageText: "Try again in a few minutes.",
            retryText: "Retry"
        ),
        toast: .constant(nil),
        onSearchClicked: {},
        onRefresh: {}
    ) {
        EmptyView()
    }
    .appPreview()
}
