import Components
import DesignSystem
import Models
import SwiftUI

public struct RecentlyWatchedSectionView: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.widthSizeClass) private var widthSizeClass

    private var posterWidth: CGFloat {
        ImageType.poster.width(widthSizeClass)
    }

    private let recentlyWatched: SwiftSectionState<SwiftProfileRecentShow>
    private let title: String
    private let retryLabel: String
    private let onEpisodeClick: (SwiftProfileRecentShow) -> Void
    private let onRetry: () -> Void

    public init(
        recentlyWatched: SwiftSectionState<SwiftProfileRecentShow>,
        title: String,
        retryLabel: String,
        onEpisodeClick: @escaping (SwiftProfileRecentShow) -> Void,
        onRetry: @escaping () -> Void
    ) {
        self.recentlyWatched = recentlyWatched
        self.title = title
        self.retryLabel = retryLabel
        self.onEpisodeClick = onEpisodeClick
        self.onRetry = onRetry
    }

    public var body: some View {
        if case .empty = recentlyWatched {
            EmptyView()
        } else {
            CollapsibleSection(title: title) {
                body(for: recentlyWatched)
            }
        }
    }

    @ViewBuilder
    private func body(for sectionState: SwiftSectionState<SwiftProfileRecentShow>) -> some View {
        switch sectionState {
        case .loading:
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(alignment: .top, spacing: theme.spacing.small) {
                    ForEach(0 ..< 3, id: \.self) { _ in
                        VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                            ShimmerView(cornerRadius: theme.shapes.medium)
                                .frame(width: posterWidth, height: posterWidth / ImageType.poster.aspect)
                            ShimmerView(cornerRadius: theme.shapes.small)
                                .frame(width: posterWidth, height: 14)
                            ShimmerView(cornerRadius: theme.shapes.small)
                                .frame(width: posterWidth * 0.5, height: 12)
                        }
                    }
                }
                .padding(.horizontal, theme.spacing.medium)
            }
        case let .error(message):
            InlineSectionError(
                message: message,
                retryLabel: retryLabel,
                onRetry: onRetry
            )
        case let .content(shows):
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(alignment: .top, spacing: theme.spacing.small) {
                    ForEach(shows) { show in
                        Button(action: { onEpisodeClick(show) }) {
                            episodeCard(show)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, theme.spacing.medium)
            }
        case .empty:
            EmptyView()
        }
    }

    private func episodeCard(_ show: SwiftProfileRecentShow) -> some View {
        VStack(alignment: .leading) {
            PosterItemView(
                title: show.title,
                posterUrl: show.posterUrl,
                posterWidth: posterWidth,
                aspectRatio: ImageType.poster.aspect,
                posterRadius: theme.shapes.medium
            )
            .padding(.top, theme.spacing.xxSmall)

            Text(show.title)
                .textStyle(theme.typography.labelMedium)
                .foregroundStyle(theme.colors.onSurface)
                .lineLimit(1)

            Text(show.episodeLabel)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(theme.colors.onSurfaceVariant)
                .lineLimit(1)
        }
        .frame(width: posterWidth, alignment: .leading)
    }
}

#Preview {
    RecentlyWatchedSectionView(
        recentlyWatched: .content([
            SwiftProfileRecentShow(showId: 1, title: "Breaking Bad", posterUrl: nil, episodeLabel: "S5E14"),
            SwiftProfileRecentShow(showId: 2, title: "Game of Thrones", posterUrl: nil, episodeLabel: "S8E3"),
        ]),
        title: "Recently Watched",
        retryLabel: "Retry",
        onEpisodeClick: { _ in },
        onRetry: {}
    )
}
