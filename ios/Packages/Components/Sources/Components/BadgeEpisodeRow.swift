import DesignSystem
import SwiftUI

public struct BadgeEpisodeRow: View {
    @Environment(\.appTheme) private var theme

    private let showName: String
    private let episodeNumber: String
    private let remainingEpisodes: Int64
    private let episodeTitle: String
    private let imageUrl: String?
    private let premiereLabel: String?
    private let newLabel: String?
    private let watchedLabel: String?
    private let menuItems: [EpisodeRowMenuItem]
    private let watchedRowTag: String?
    private let onClick: () -> Void
    private let onShowTitleClick: () -> Void
    private let onMarkWatched: () -> Void
    private let onMarkWatchedLongPress: (() -> Void)?
    private let isUpdating: Bool

    public init(
        showName: String,
        episodeNumber: String,
        remainingEpisodes: Int64,
        episodeTitle: String,
        imageUrl: String?,
        premiereLabel: String?,
        newLabel: String?,
        watchedLabel: String?,
        menuItems: [EpisodeRowMenuItem] = [],
        watchedRowTag: String? = nil,
        onClick: @escaping () -> Void,
        onShowTitleClick: @escaping () -> Void,
        onMarkWatched: @escaping () -> Void,
        onMarkWatchedLongPress: (() -> Void)? = nil,
        isUpdating: Bool = false
    ) {
        self.showName = showName
        self.episodeNumber = episodeNumber
        self.remainingEpisodes = remainingEpisodes
        self.episodeTitle = episodeTitle
        self.imageUrl = imageUrl
        self.premiereLabel = premiereLabel
        self.newLabel = newLabel
        self.watchedLabel = watchedLabel
        self.menuItems = menuItems
        self.watchedRowTag = watchedRowTag
        self.onClick = onClick
        self.onShowTitleClick = onShowTitleClick
        self.onMarkWatched = onMarkWatched
        self.onMarkWatchedLongPress = onMarkWatchedLongPress
        self.isUpdating = isUpdating
    }

    public var body: some View {
        row(
            Button(action: onClick) {
                menuArea.contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .episodeRowMenu(menuItems) { row(menuArea) }
        )
        .episodeRowMenuWidth()
        .contentShape(Rectangle())
        .onTapGesture(perform: onClick)
        .watchedRowOverlay(
            watchedLabel,
            cornerRadius: BadgeEpisodeRowConstants.cornerRadius,
            testTag: watchedRowTag
        )
        .padding(.horizontal, theme.spacing.medium)
    }

    private func row(_ menuArea: some View) -> some View {
        HStack(alignment: .top, spacing: 0) {
            menuArea
            watchedButton
        }
        .frame(height: BadgeEpisodeRowConstants.height)
        .frame(maxWidth: .infinity)
        .background(.appSurface)
        .cornerRadius(BadgeEpisodeRowConstants.cornerRadius)
    }

    private var menuArea: some View {
        HStack(alignment: .top, spacing: 0) {
            posterView
            episodeDetails
        }
    }

    private var posterView: some View {
        PosterItemView(
            title: nil,
            posterUrl: imageUrl,
            posterWidth: BadgeEpisodeRowConstants.imageWidth,
            posterHeight: BadgeEpisodeRowConstants.height,
            posterRadius: 0
        )
        .frame(width: BadgeEpisodeRowConstants.imageWidth, height: BadgeEpisodeRowConstants.height)
        .blurEffect()
        .clipped()
    }

    private var episodeDetails: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            TextTitlePill(
                title: showName,
                onTap: onShowTitleClick
            )

            HStack(spacing: theme.spacing.xxSmall) {
                Text(episodeNumber)
                    .textStyle(theme.typography.labelLarge)
                    .foregroundStyle(.appOnSurface)
                    .lineLimit(1)
                if remainingEpisodes > 0 {
                    Text("+\(remainingEpisodes)")
                        .textStyle(theme.typography.labelMedium)
                        .foregroundStyle(.appOnSurface.opacity(0.6))
                }
            }
            .padding(.top, theme.spacing.medium)

            Text(episodeTitle)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(.appOnSurface.opacity(TvManiacOpacity.muted))
                .lineLimit(2)
                .padding(.top, theme.spacing.xxSmall)

            Spacer()

            badgeView
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, theme.spacing.small)
        .padding(.horizontal, theme.spacing.xSmall)
    }

    private var badgeView: some View {
        HStack(spacing: theme.spacing.xxSmall) {
            if let premiereLabel {
                PremiereBadge(text: premiereLabel)
            }
            if let newLabel {
                NewBadge(text: newLabel)
            }
        }
    }

    private var watchedButton: some View {
        MarkWatchedButton(
            size: BadgeEpisodeRowConstants.checkmarkSize,
            checkmarkStyle: theme.typography.labelMedium,
            checkmarkColor: theme.colors.onPrimary,
            isUpdating: isUpdating,
            onToggle: onMarkWatched,
            onLongPress: onMarkWatchedLongPress
        )
        .frame(maxHeight: .infinity)
        .padding(.trailing, theme.spacing.medium)
    }
}

private enum BadgeEpisodeRowConstants {
    static let height: CGFloat = 140
    static let imageWidth: CGFloat = 120
    static let cornerRadius: CGFloat = 2
    static let checkmarkSize: CGFloat = 32
}

#Preview {
    VStack {
        ForEach([nil, "Watched S02E01 · L'ame Perdue"], id: \.self) { watchedLabel in
            BadgeEpisodeRow(
                showName: "The Walking Dead: Daryl Dixon",
                episodeNumber: "S02 | E01",
                remainingEpisodes: 7,
                episodeTitle: "L'ame Perdue",
                imageUrl: "/still.jpg",
                premiereLabel: "PREMIERE",
                newLabel: nil,
                watchedLabel: watchedLabel,
                onClick: {},
                onShowTitleClick: {},
                onMarkWatched: {}
            )
        }
    }
    .appPreview()
}
