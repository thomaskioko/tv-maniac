import Components
import DesignSystem
import Models
import SwiftUI

public struct ShowDetailsScreen<HeaderContent: View, Content: View>: View {
    public struct State {
        public let title: String
        public let overview: String
        public let headerImageUrl: String?
        public let logoImageUrl: String?
        public let status: String?
        public let year: String
        public let language: String?
        public let communityRating: Double?
        public let communityVotes: Int64?
        public let userRating: Int?
        public let numberOfSeasons: Int

        public init(
            title: String,
            overview: String,
            headerImageUrl: String?,
            logoImageUrl: String?,
            status: String?,
            year: String,
            language: String?,
            communityRating: Double?,
            communityVotes: Int64?,
            userRating: Int?,
            numberOfSeasons: Int
        ) {
            self.title = title
            self.overview = overview
            self.headerImageUrl = headerImageUrl
            self.logoImageUrl = logoImageUrl
            self.status = status
            self.year = year
            self.language = language
            self.communityRating = communityRating
            self.communityVotes = communityVotes
            self.userRating = userRating
            self.numberOfSeasons = numberOfSeasons
        }
    }

    @Environment(\.appTheme) private var appTheme

    private let state: State
    @Binding private var toast: Toast?
    private let headerContent: HeaderContent
    private let content: Content
    private let seasonCountFormat: (Int) -> String
    private let votesCountFormat: (Int) -> String
    private let showMoreLabel: String
    private let showLessLabel: String
    private let isRefreshing: Bool
    private let refreshLabel: String
    private let refreshingLabel: String
    private let backButtonTag: String?
    private let refreshButtonTag: String?
    private let onBack: () -> Void
    private let onRefresh: () -> Void

    @SwiftUI.State private var isTitleShown = false

    public init(
        state: State,
        toast: Binding<Toast?>,
        seasonCountFormat: @escaping (Int) -> String,
        votesCountFormat: @escaping (Int) -> String,
        showMoreLabel: String,
        showLessLabel: String,
        isRefreshing: Bool,
        refreshLabel: String,
        refreshingLabel: String,
        backButtonTag: String? = nil,
        refreshButtonTag: String? = nil,
        onBack: @escaping () -> Void,
        onRefresh: @escaping () -> Void,
        @ViewBuilder headerContent: () -> HeaderContent,
        @ViewBuilder content: () -> Content
    ) {
        self.state = state
        _toast = toast
        self.seasonCountFormat = seasonCountFormat
        self.votesCountFormat = votesCountFormat
        self.showMoreLabel = showMoreLabel
        self.showLessLabel = showLessLabel
        self.isRefreshing = isRefreshing
        self.refreshLabel = refreshLabel
        self.refreshingLabel = refreshingLabel
        self.backButtonTag = backButtonTag
        self.refreshButtonTag = refreshButtonTag
        self.onBack = onBack
        self.onRefresh = onRefresh
        self.headerContent = headerContent()
        self.content = content()
    }

    public var body: some View {
        GeometryReader { window in
            screen(window: window)
        }
    }

    private func screen(window: GeometryProxy) -> some View {
        let insets = window.safeAreaInsets
        let imageHeight = GlassHeaderDefaults.imageHeight(
            width: window.size.width + insets.leading + insets.trailing,
            windowHeight: window.size.height + insets.top + insets.bottom
        )
        let barScrollOffset = imageHeight * GlassHeaderDefaults.logoBottom - insets.top

        return ParallaxView(
            imageHeight: 0,
            collapsedImageHeight: 0,
            header: { _ in Color.clear },
            content: {
                VStack(spacing: 0) {
                    HeaderView(
                        title: state.title,
                        overview: state.overview,
                        showMoreLabel: showMoreLabel,
                        showLessLabel: showLessLabel,
                        headerImageUrl: state.headerImageUrl,
                        logoImageUrl: state.logoImageUrl,
                        status: state.status,
                        year: state.year,
                        language: state.language,
                        communityRating: state.communityRating,
                        communityVotes: state.communityVotes,
                        seasonCount: state.numberOfSeasons,
                        seasonCountFormat: seasonCountFormat,
                        votesCountFormat: votesCountFormat,
                        imageHeight: imageHeight
                    ) {
                        headerContent
                    }

                    content
                }
            },
            onScroll: { offset in
                let isPassed = -offset >= barScrollOffset
                if isPassed != isTitleShown {
                    isTitleShown = isPassed
                }
            }
        )
        .appScreen()
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(true)
        .swipeBackGesture(onSwipe: onBack)
        .coordinateSpace(name: CoordinateSpaces.scrollView)
        .navigationTitle(isTitleShown ? state.title : "")
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                }
                .tint(appTheme.colors.onSurface)
                .testTag(backButtonTag)
            }
            ToolbarItem(placement: .topBarTrailing) {
                RefreshButton(
                    isRefreshing: isRefreshing,
                    refreshLabel: refreshLabel,
                    refreshingLabel: refreshingLabel,
                    onRefresh: onRefresh
                )
                .testTag(refreshButtonTag)
            }
        }
        .scrollEdgeEffectHidden(!isTitleShown, for: .top)
        .scrollEdgeEffectHidden(for: .bottom)
        .ignoresSafeArea(edges: .top)
        .toastView(toast: $toast)
    }

    private enum CoordinateSpaces {
        case scrollView
    }
}

#Preview("Theme") {
    ShowDetailsScreenPreview()
        .appPreview()
}

#Preview("Tinted") {
    let tint = TvManiacColorScheme.aqua
    ShowDetailsScreenPreview()
        .appTheme(DarkTheme().withPageColors(PageColors(
            background: tint.background,
            surface: tint.surface,
            surfaceVariant: tint.surfaceVariant
        )))
}

private struct ShowDetailsScreenPreview: View {
    var body: some View {
        ShowDetailsScreen(
            state: ShowDetailsScreen.State(
                title: "Arcane",
                overview: "Set in Utopian Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League of Legends champions and the power that will tear them apart.",
                headerImageUrl: nil,
                logoImageUrl: nil,
                status: "Ended",
                year: "2024",
                language: "EN",
                communityRating: 4.8,
                communityVotes: 12500,
                userRating: 9,
                numberOfSeasons: 2
            ),
            toast: .constant(nil),
            seasonCountFormat: { count in count == 1 ? "\(count) Season" : "\(count) Seasons" },
            votesCountFormat: { count in count == 1 ? "\(count) vote" : "\(count) votes" },
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            isRefreshing: false,
            refreshLabel: "Refresh",
            refreshingLabel: "Refreshing",
            onBack: {},
            onRefresh: {}
        ) {
            EmptyView()
        } content: {
            EmptyView()
        }
    }
}
