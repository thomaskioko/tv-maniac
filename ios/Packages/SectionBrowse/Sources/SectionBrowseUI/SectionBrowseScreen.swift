import Components
import DesignSystem
import Models
import SwiftUI

public struct SectionBrowseScreen: View {
    public struct Row: Identifiable, Equatable {
        public let id: String
        public let title: String
        public let shows: [SwiftShow]
        public let isLoading: Bool
        public let error: String?

        public init(id: String, title: String, shows: [SwiftShow], isLoading: Bool = false, error: String? = nil) {
            self.id = id
            self.title = title
            self.shows = shows
            self.isLoading = isLoading
            self.error = error
        }
    }

    public struct State {
        public let title: String
        public let subtitle: String
        public let systemImage: String
        public let headerImageUrl: String?
        public let rows: [Row]
        public let isLoadingRows: Bool
        public let loadError: String?
        public let seeAllLabel: String
        public let retryLabel: String
        public let backLabel: String
        public let emptyText: String
        public let captionLabels: PosterCaptionLabels

        public init(
            title: String,
            subtitle: String,
            systemImage: String,
            headerImageUrl: String?,
            rows: [Row],
            isLoadingRows: Bool,
            loadError: String?,
            seeAllLabel: String,
            retryLabel: String,
            backLabel: String,
            emptyText: String,
            captionLabels: PosterCaptionLabels
        ) {
            self.title = title
            self.subtitle = subtitle
            self.systemImage = systemImage
            self.headerImageUrl = headerImageUrl
            self.rows = rows
            self.isLoadingRows = isLoadingRows
            self.loadError = loadError
            self.seeAllLabel = seeAllLabel
            self.retryLabel = retryLabel
            self.backLabel = backLabel
            self.emptyText = emptyText
            self.captionLabels = captionLabels
        }
    }

    public struct Tags {
        let back: String
        let chips: String
        let pageRetry: String
        let chip: (String) -> String
        let row: (String) -> String
        let rowRetry: (String) -> String
        let seeAll: (String) -> String
        let showCard: (String, Int64) -> String

        public init(
            back: String,
            chips: String,
            pageRetry: String,
            chip: @escaping (String) -> String,
            row: @escaping (String) -> String,
            rowRetry: @escaping (String) -> String,
            seeAll: @escaping (String) -> String,
            showCard: @escaping (String, Int64) -> String
        ) {
            self.back = back
            self.chips = chips
            self.pageRetry = pageRetry
            self.chip = chip
            self.row = row
            self.rowRetry = rowRetry
            self.seeAll = seeAll
            self.showCard = showCard
        }
    }

    public enum Action {
        case back
        case retryPage
        case visibleRows([String])
        case show(Int64)
        case seeAll(String)
        case retryRow(String)
    }

    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private let state: State
    private let tags: Tags?
    private let onAction: (Action) -> Void
    @Binding private var toast: Toast?

    @SwiftUI.State private var isCollapsed = false
    @SwiftUI.State private var chipsHeight: CGFloat = 0
    @SwiftUI.State private var rowHeight: CGFloat = 0
    @SwiftUI.State private var tappedId: String?
    @SwiftUI.State private var visibleIds: Set<String> = []

    public init(
        state: State,
        toast: Binding<Toast?>,
        tags: Tags? = nil,
        onAction: @escaping (Action) -> Void
    ) {
        self.state = state
        _toast = toast
        self.tags = tags
        self.onAction = onAction
    }

    public var body: some View {
        GeometryReader { window in
            screen(window: window)
        }
        .appScreen()
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(true)
        .swipeBackGesture { onAction(.back) }
        .navigationTitle(isCollapsed ? state.title : "")
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button { onAction(.back) } label: {
                    Image(systemName: "chevron.left")
                }
                .tint(nil)
                .accessibilityLabel(state.backLabel)
                .testTag(tags?.back)
            }
        }
        .toastView(toast: $toast)
    }

    private func screen(window: GeometryProxy) -> some View {
        let insets = window.safeAreaInsets
        let headerHeight = min(
            (window.size.width + insets.leading + insets.trailing) * DimensionConstants.headerHeightToWidth,
            (window.size.height + insets.top + insets.bottom) * DimensionConstants.headerMaxWindowHeight
        )

        return ScrollViewReader { proxy in
            ScrollView(.vertical, showsIndicators: false) {
                LazyVStack(alignment: .leading, spacing: 0, pinnedViews: [.sectionHeaders]) {
                    SectionBrowseHeader(
                        title: state.title,
                        subtitle: state.subtitle,
                        systemImage: state.systemImage,
                        imageUrl: state.headerImageUrl,
                        height: headerHeight
                    )
                    .padding(.top, -insets.top)

                    if let status {
                        status
                            .frame(maxWidth: .infinity, minHeight: window.size.height * DimensionConstants.statusHeight)
                    } else {
                        Section {
                            rows(window: window)
                        } header: {
                            chips(topInset: insets.top) { id in
                                scroll(to: id, proxy: proxy, viewportHeight: window.size.height)
                            }
                        }
                    }
                }
            }
            .onScrollGeometryChange(for: Bool.self) { geometry in
                geometry.contentOffset.y + geometry.contentInsets.top >= headerHeight - insets.top
            } action: { _, isPast in
                isCollapsed = isPast
            }
            .onChange(of: state.rows.map(\.id)) { _, ids in
                guard let tappedId else { return }
                if ids.contains(tappedId) {
                    scroll(to: tappedId, proxy: proxy, viewportHeight: window.size.height)
                } else {
                    self.tappedId = nil
                }
            }
            .onScrollPhaseChange { _, phase in
                if phase == .interacting {
                    tappedId = nil
                }
            }
        }
        .scrollEdgeEffectHidden(for: .top)
        .onChange(of: visibleRowIds, initial: true) { _, ids in
            if !ids.isEmpty {
                onAction(.visibleRows(ids))
            }
        }
    }

    private var status: EmptyStateView? {
        if let loadError = state.loadError, state.rows.allSatisfy({ $0.shows.isEmpty && !$0.isLoading }) {
            return EmptyStateView(
                systemName: "exclamationmark.triangle",
                title: loadError,
                buttonText: state.retryLabel,
                buttonTestTag: tags?.pageRetry,
                action: { onAction(.retryPage) }
            )
        }
        return state.rows.isEmpty && !state.isLoadingRows ? EmptyStateView(title: state.emptyText) : nil
    }

    private func chips(topInset: CGFloat, onChipClicked: @escaping (String) -> Void) -> some View {
        SectionBrowseChips(
            rows: state.rows,
            selectedId: selectedId,
            isLoading: state.isLoadingRows,
            chipTag: tags?.chip,
            onChipClicked: onChipClicked
        )
        .background {
            theme.colors.background.padding(.top, isCollapsed ? -topInset : 0)
        }
        .onGeometryChange(for: CGFloat.self, of: \.size.height) { chipsHeight = $0 }
        .screenTag(tags?.chips)
    }

    @ViewBuilder
    private func rows(window: GeometryProxy) -> some View {
        let viewport = window.frame(in: .global)
        let top = viewport.minY + chipsHeight

        ForEach(state.rows) { row in
            SectionBrowseRow(
                row: row,
                seeAllLabel: state.seeAllLabel,
                retryLabel: state.retryLabel,
                captionLabels: state.captionLabels,
                tags: tags,
                onShowClicked: { onAction(.show($0)) },
                onSeeAllClicked: { onAction(.seeAll(row.id)) },
                onRetryClicked: { onAction(.retryRow(row.id)) }
            )
            .screenTag(tags?.row(row.id))
            .onGeometryChange(for: CGFloat.self, of: \.size.height) { rowHeight = $0 }
            .modifier(VisibilityModifier(top: top + DimensionConstants.visibleEdge, bottom: viewport.maxY) { isVisible in
                if isVisible {
                    visibleIds.insert(row.id)
                } else {
                    visibleIds.remove(row.id)
                }
            })
        }

        if state.isLoadingRows {
            ForEach(0 ..< DimensionConstants.loadingRows, id: \.self) { _ in SectionBrowseLoadingRow() }
        }

        if let loadError = state.loadError {
            InlineSectionError(
                message: loadError,
                retryLabel: state.retryLabel,
                retryTestTag: tags?.pageRetry,
                onRetry: { onAction(.retryPage) }
            )
        }
    }

    private var visibleRowIds: [String] {
        state.rows.map(\.id).filter(visibleIds.contains)
    }

    private var selectedId: String? {
        state.rows.first { $0.id == tappedId }?.id ?? visibleRowIds.first ?? state.rows.first?.id
    }

    private func scroll(to id: String, proxy: ScrollViewProxy, viewportHeight: CGFloat) {
        let space = viewportHeight - rowHeight
        let anchor = UnitPoint(x: 0, y: space == 0 ? 0 : chipsHeight / space)
        tappedId = id
        withAnimation(reduceMotion ? nil : .default) { proxy.scrollTo(id, anchor: anchor) }
    }
}

private struct VisibilityModifier: ViewModifier {
    let top: CGFloat
    let bottom: CGFloat
    let onChange: (Bool) -> Void

    @State private var isVisible = false

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: Bool.self) { geometry in
                let frame = geometry.frame(in: .global)
                return frame.maxY > top && frame.minY < bottom
            } action: { isVisible in
                self.isVisible = isVisible
                onChange(isVisible)
            }
            .onAppear {
                if isVisible {
                    onChange(true)
                }
            }
            .onDisappear { onChange(false) }
    }
}

private enum DimensionConstants {
    static let headerHeightToWidth: CGFloat = 0.78
    static let headerMaxWindowHeight: CGFloat = 0.5
    static let statusHeight: CGFloat = 0.5
    static let loadingRows = 2
    static let visibleEdge: CGFloat = 1
}

#Preview {
    let shows: [SwiftShow] = [
        .init(showId: 1, title: "Loki", posterUrl: nil, inLibrary: false, score: 8.2),
        .init(showId: 2, title: "Star Wars: Maul - Shadow Lord", posterUrl: nil, inLibrary: true, score: 7.5),
        .init(showId: 3, title: "Andor", posterUrl: nil, inLibrary: false),
    ]
    NavigationStack {
        SectionBrowseScreen(
            state: .init(
                title: "Trending Today",
                subtitle: "By genre",
                systemImage: "theatermasks",
                headerImageUrl: nil,
                rows: ["All", "Action", "Comedy", "Drama"].map { .init(id: $0, title: $0, shows: shows) },
                isLoadingRows: false,
                loadError: nil,
                seeAllLabel: "See All",
                retryLabel: "Retry",
                backLabel: "Back",
                emptyText: "Nothing to show",
                captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library")
            ),
            toast: .constant(nil),
            onAction: { _ in }
        )
    }
    .appPreview()
}

#Preview("Months") {
    let shows: [SwiftShow] = [
        .init(showId: 1, title: "Lanterns", posterUrl: nil, inLibrary: false, date: "Jan 15"),
        .init(showId: 2, title: "The Night Manager", posterUrl: nil, inLibrary: true, date: "Jan 18"),
        .init(showId: 3, title: "Andor", posterUrl: nil, inLibrary: false, date: "Jan 20"),
    ]
    NavigationStack {
        SectionBrowseScreen(
            state: .init(
                title: "Coming Soon",
                subtitle: "By month",
                systemImage: "calendar",
                headerImageUrl: nil,
                rows: ["December", "January 2027"].map { .init(id: $0, title: $0, shows: shows) },
                isLoadingRows: false,
                loadError: nil,
                seeAllLabel: "See All",
                retryLabel: "Retry",
                backLabel: "Back",
                emptyText: "Nothing to show",
                captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library")
            ),
            toast: .constant(nil),
            onAction: { _ in }
        )
    }
    .appPreview()
}
