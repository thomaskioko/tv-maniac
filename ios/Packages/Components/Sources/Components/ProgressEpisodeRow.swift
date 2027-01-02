import DesignSystem
import SwiftUI

public struct ProgressEpisodeRow: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    private let showName: String
    private let episodeNumber: String
    private let remainingEpisodes: Int64
    private let runtime: String?
    private let episodeTitle: String
    private let imageUrl: String?
    private let watchedCount: Int64
    private let totalCount: Int64
    private let watchedLabel: String?
    private let menuItems: [EpisodeRowMenuItem]
    private let testTag: String?
    private let markWatchedTestTag: String?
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
        runtime: String?,
        episodeTitle: String,
        imageUrl: String?,
        watchedCount: Int64,
        totalCount: Int64,
        watchedLabel: String?,
        menuItems: [EpisodeRowMenuItem] = [],
        testTag: String? = nil,
        markWatchedTestTag: String? = nil,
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
        self.runtime = runtime
        self.episodeTitle = episodeTitle
        self.imageUrl = imageUrl
        self.watchedCount = watchedCount
        self.totalCount = totalCount
        self.watchedLabel = watchedLabel
        self.menuItems = menuItems
        self.testTag = testTag
        self.markWatchedTestTag = markWatchedTestTag
        self.watchedRowTag = watchedRowTag
        self.onClick = onClick
        self.onShowTitleClick = onShowTitleClick
        self.onMarkWatched = onMarkWatched
        self.onMarkWatchedLongPress = onMarkWatchedLongPress
        self.isUpdating = isUpdating
    }

    private var episodeInfoText: String {
        var text = episodeNumber
        if remainingEpisodes > 0 {
            text += " +\(remainingEpisodes)"
        }
        if let runtime {
            text += " (\(runtime))"
        }
        return text
    }

    public var body: some View {
        row(
            menuArea
                .contentShape(Rectangle())
                .episodeRowMenu(menuItems) { row(menuArea) }
        )
        .episodeRowMenuWidth()
        .contentShape(Rectangle())
        .onTapGesture(perform: onClick)
        .screenTag(testTag)
        .watchedRowOverlay(
            watchedLabel,
            cornerRadius: ProgressEpisodeRowConstants.cornerRadius,
            testTag: watchedRowTag
        )
        .padding(.horizontal, theme.spacing.xSmall)
    }

    private func row(_ menuArea: some View) -> some View {
        HStack(alignment: .top, spacing: 0) {
            menuArea
            watchedButton
        }
        .frame(height: ProgressEpisodeRowConstants.height)
        .frame(maxWidth: .infinity)
        .background(.appSurface)
        .cornerRadius(ProgressEpisodeRowConstants.cornerRadius)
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
            posterWidth: ProgressEpisodeRowConstants.imageWidth,
            posterHeight: ProgressEpisodeRowConstants.height,
            posterRadius: 0
        )
        .frame(width: ProgressEpisodeRowConstants.imageWidth, height: ProgressEpisodeRowConstants.height)
        .blurEffect()
        .clipped()
    }

    private var episodeDetails: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            TextTitlePill(
                title: showName,
                onTap: onShowTitleClick
            )

            Text(episodeInfoText)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(.appAccent)
                .lineLimit(1)
                .padding(.top, theme.spacing.xSmall)

            Text(episodeTitle)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(.appOnSurface.opacity(TvManiacOpacity.muted))
                .lineLimit(2)

            Spacer()

            progressView
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, theme.spacing.small)
        .padding(.horizontal, theme.spacing.xSmall)
    }

    private var progressView: some View {
        let progress: Float = totalCount > 0
            ? Float(watchedCount) / Float(totalCount)
            : 0

        return HStack(spacing: theme.spacing.xSmall) {
            SegmentedProgressBar(
                segmentProgress: [progress],
                height: 4
            )
            .frame(maxWidth: .infinity)

            if totalCount > 0 {
                Text("\(watchedCount)/\(totalCount)")
                    .textStyle(theme.typography.labelSmall)
                    .foregroundStyle(.appOnSurface.opacity(0.6))
            }
        }
    }

    private var watchedButton: some View {
        MarkWatchedButton(
            size: ProgressEpisodeRowConstants.checkmarkSize,
            tapTargetSize: CGSize(
                width: ProgressEpisodeRowConstants.tapTargetSize,
                height: ProgressEpisodeRowConstants.height
            ),
            isUpdating: isUpdating,
            testTag: markWatchedTestTag,
            onToggle: {
                Haptics.impact(isEnabled: hapticFeedbackEnabled)
                onMarkWatched()
            },
            onLongPress: onMarkWatchedLongPress
        )
        .frame(maxHeight: .infinity)
        .padding(.trailing, theme.spacing.small)
    }
}

private enum ProgressEpisodeRowConstants {
    static let height: CGFloat = 140
    static let imageWidth: CGFloat = 120
    static let cornerRadius: CGFloat = 2
    static let checkmarkSize: CGFloat = TvManiacControlSize.medium
    static let tapTargetSize: CGFloat = 48
}

#Preview {
    VStack {
        ForEach([nil, "Watched S02E01 · L'ame Perdue"], id: \.self) { watchedLabel in
            ProgressEpisodeRow(
                showName: "The Walking Dead: Daryl Dixon",
                episodeNumber: "S02 | E01",
                remainingEpisodes: 7,
                runtime: "45 min",
                episodeTitle: "L'ame Perdue",
                imageUrl: "/still.jpg",
                watchedCount: 3,
                totalCount: 10,
                watchedLabel: watchedLabel,
                onClick: {},
                onShowTitleClick: {},
                onMarkWatched: {}
            )
        }
    }
    .appPreview()
}
