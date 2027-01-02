import Components
import DesignSystem
import Models
import SwiftUI

public struct MoreShowsScreen: View {
    public struct State: Equatable {
        public let title: String
        public let items: [ShowPosterImage]
        public let isLoadingMore: Bool
        public let hasNextPage: Bool
        public let loadError: String?
        public let retryLabel: String
        public let inLibraryLabel: String
        public let backLabel: String

        public init(
            title: String,
            items: [ShowPosterImage],
            isLoadingMore: Bool,
            hasNextPage: Bool,
            loadError: String?,
            retryLabel: String,
            inLibraryLabel: String,
            backLabel: String
        ) {
            self.title = title
            self.items = items
            self.isLoadingMore = isLoadingMore
            self.hasNextPage = hasNextPage
            self.loadError = loadError
            self.retryLabel = retryLabel
            self.inLibraryLabel = inLibraryLabel
            self.backLabel = backLabel
        }
    }

    @Environment(\.appTheme) private var theme

    private let state: State
    @Binding private var toast: Toast?
    private let onItemAppear: (Int) -> Void
    private let onLoadMore: () -> Void
    private let onAction: (Int64) -> Void
    private let onBack: () -> Void
    private let onRetry: () -> Void
    private let gridTag: String?
    private let cardTag: ((Int64) -> String)?
    private let dateFormat: (String) -> String

    public init(
        state: State,
        toast: Binding<Toast?>,
        onItemAppear: @escaping (Int) -> Void,
        onLoadMore: @escaping () -> Void,
        onAction: @escaping (Int64) -> Void,
        onBack: @escaping () -> Void,
        onRetry: @escaping () -> Void,
        gridTag: String? = nil,
        cardTag: ((Int64) -> String)? = nil,
        dateFormat: @escaping (String) -> String = { $0 }
    ) {
        self.state = state
        _toast = toast
        self.onItemAppear = onItemAppear
        self.onLoadMore = onLoadMore
        self.onAction = onAction
        self.onBack = onBack
        self.onRetry = onRetry
        self.gridTag = gridTag
        self.cardTag = cardTag
        self.dateFormat = dateFormat
    }

    @SwiftUI.State private var scrollPosition: Int64?
    @SwiftUI.State private var gridWidth: CGFloat = 0
    @Environment(\.widthSizeClass) private var widthSizeClass

    private var posterWidth: CGFloat {
        let columns = CGFloat(ImageDimens.posterColumns(widthSizeClass))
        let gaps = ImageDimens.bodyMargin(widthSizeClass) * 2 + theme.spacing.small * (columns - 1)
        return max(0, (gridWidth - gaps) / columns)
    }

    public var body: some View {
        ScrollView(.vertical, showsIndicators: false) {
            if gridWidth > 0 {
                LazyVGrid(
                    columns: ImageDimens.posterGridColumns(widthSizeClass, spacing: theme.spacing.small),
                    spacing: theme.spacing.small
                ) {
                    ForEach(state.items) { item in
                        Button {
                            onAction(item.showId)
                        } label: {
                            PosterCaptionView(
                                title: item.title,
                                posterUrl: item.posterUrl,
                                date: item.date ?? item.year,
                                isInLibrary: item.inLibrary,
                                posterWidth: posterWidth
                            )
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(spokenText(for: item))
                        .testTag(cardTag?(item.showId))
                        .onAppear {
                            if let index = state.items.firstIndex(of: item) {
                                onItemAppear(index)
                                if state.hasNextPage, index >= state.items.count - 6 {
                                    onLoadMore()
                                }
                            }
                        }
                    }
                }
                .scrollTargetLayout()
                .padding(.horizontal, ImageDimens.bodyMargin(widthSizeClass))
                .padding(.vertical, theme.spacing.xSmall)
                .screenTag(gridTag)

                if !state.items.isEmpty, state.hasNextPage {
                    ProgressView()
                        .tint(theme.colors.secondary)
                        .padding(theme.spacing.large)
                        .frame(maxWidth: .infinity)
                        .id(state.items.count)
                        .onAppear {
                            onLoadMore()
                        }
                }

                if let loadError = state.loadError {
                    VStack(spacing: theme.spacing.small) {
                        Text(loadError)
                            .textStyle(theme.typography.bodySmall)
                            .foregroundStyle(.appError)
                            .multilineTextAlignment(.center)

                        Button(action: onRetry) {
                            Text(state.retryLabel)
                                .textStyle(theme.typography.labelLarge)
                                .foregroundStyle(.appOnPrimary)
                                .padding(.horizontal, theme.spacing.medium)
                                .padding(.vertical, theme.spacing.xSmall)
                                .background(.appSecondary)
                                .clipShape(RoundedRectangle(cornerRadius: theme.shapes.medium))
                        }
                    }
                    .padding(theme.spacing.medium)
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .frame(maxWidth: .infinity)
        .onGeometryChange(for: CGFloat.self, of: \.size.width) { gridWidth = $0 }
        .scrollPosition(id: $scrollPosition)
        .onChange(of: scrollPosition) { _, newPosition in
            guard let newPosition, state.hasNextPage, !state.isLoadingMore else { return }
            if let index = state.items.firstIndex(where: { $0.showId == newPosition }),
               index >= state.items.count - 6
            {
                onLoadMore()
            }
        }
        .navigationBarTitleDisplayMode(.large)
        .navigationBarBackButtonHidden(true)
        .swipeBackGesture(onSwipe: onBack)
        .appScreen()
        .navigationTitle(state.title)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                }
                .tint(theme.colors.onSurface)
                .accessibilityLabel(state.backLabel)
            }
        }
        .toastView(toast: $toast)
    }

    private func spokenText(for item: ShowPosterImage) -> String {
        [item.title, item.date.map(dateFormat) ?? item.year, item.inLibrary ? state.inLibraryLabel : nil]
            .compactMap(\.self)
            .joined(separator: ", ")
    }
}

#Preview("More Shows") {
    MoreShowsScreen(
        state: MoreShowsScreen.State(
            title: "Popular",
            items: [
                .init(showId: 1, title: "Arcane", posterUrl: nil, year: "2021"),
                .init(showId: 2, title: "Loki", posterUrl: nil, year: "2021"),
                .init(showId: 3, title: "The Bear", posterUrl: nil, year: "2022"),
                .init(showId: 4, title: "Severance", posterUrl: nil, year: "2022"),
                .init(showId: 5, title: "Shogun", posterUrl: nil, year: "2024"),
                .init(showId: 6, title: "Fallout", posterUrl: nil),
            ],
            isLoadingMore: false,
            hasNextPage: false,
            loadError: nil,
            retryLabel: "Retry",
            inLibraryLabel: "In your library",
            backLabel: "Back"
        ),
        toast: .constant(nil),
        onItemAppear: { _ in },
        onLoadMore: {},
        onAction: { _ in },
        onBack: {},
        onRetry: {}
    )
    .appPreview()
    .preferredColorScheme(.dark)
}

#Preview("More Shows - Loading More") {
    MoreShowsScreen(
        state: MoreShowsScreen.State(
            title: "Trending",
            items: [
                .init(showId: 1, title: "Arcane", posterUrl: nil, year: "2021"),
                .init(showId: 2, title: "Loki", posterUrl: nil, year: "2021"),
                .init(showId: 3, title: "The Bear", posterUrl: nil, year: "2022"),
            ],
            isLoadingMore: true,
            hasNextPage: true,
            loadError: nil,
            retryLabel: "Retry",
            inLibraryLabel: "In your library",
            backLabel: "Back"
        ),
        toast: .constant(nil),
        onItemAppear: { _ in },
        onLoadMore: {},
        onAction: { _ in },
        onBack: {},
        onRetry: {}
    )
    .appPreview()
    .preferredColorScheme(.dark)
}

#Preview("Month") {
    MoreShowsScreen(
        state: MoreShowsScreen.State(
            title: "January 2027",
            items: [
                .init(showId: 1, title: "Lanterns", posterUrl: nil, date: "Jan 15"),
                .init(showId: 2, title: "The Night Manager", posterUrl: nil, date: "Jan 18"),
                .init(showId: 3, title: "Andor", posterUrl: nil, date: "Jan 20"),
            ],
            isLoadingMore: false,
            hasNextPage: false,
            loadError: nil,
            retryLabel: "Retry",
            inLibraryLabel: "In your library",
            backLabel: "Back"
        ),
        toast: .constant(nil),
        onItemAppear: { _ in },
        onLoadMore: {},
        onAction: { _ in },
        onBack: {},
        onRetry: {}
    )
    .appPreview()
    .preferredColorScheme(.dark)
}
