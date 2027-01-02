import DesignSystem
import SwiftUI

public struct ProgressEpisodeRow: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    private let showName: String
    private let episodeNumber: String
    private let remainingEpisodes: Int64
    private let runtime: String?
    private let episodeTitle: String?
    private let imageUrl: String?
    private let watchedCount: Int64
    private let totalCount: Int64
    private let showProgressBar: Bool
    private let timeLeft: String?
    private let newSeasonLabel: String?
    private let contentDescription: String
    private let markWatchedLabel: String
    private let markWatchedLongPressLabel: String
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
        episodeTitle: String?,
        imageUrl: String?,
        watchedCount: Int64,
        totalCount: Int64,
        showProgressBar: Bool,
        timeLeft: String?,
        newSeasonLabel: String?,
        contentDescription: String,
        markWatchedLabel: String,
        markWatchedLongPressLabel: String,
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
        self.showProgressBar = showProgressBar
        self.timeLeft = timeLeft
        self.newSeasonLabel = newSeasonLabel
        self.contentDescription = contentDescription
        self.markWatchedLabel = markWatchedLabel
        self.markWatchedLongPressLabel = markWatchedLongPressLabel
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

    public var body: some View {
        row(
            menuArea
                .contentShape(Rectangle())
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(contentDescription)
                .accessibilityAddTraits(.isButton)
                .accessibilityAction(.default, onClick)
                .testTag(testTag)
                .episodeRowMenu(menuItems) { row(menuArea) }
        )
        .episodeRowMenuWidth()
        .contentShape(Rectangle())
        .onTapGesture(perform: onClick)
        .watchedRowOverlay(watchedLabel, cornerRadius: theme.shapes.medium, testTag: watchedRowTag)
        .padding(.horizontal, theme.spacing.xSmall)
    }

    private func row(_ menuArea: some View) -> some View {
        HStack(spacing: 0) {
            menuArea
            watchedButton
        }
        .frame(maxWidth: .infinity)
        .background(.appSurface, in: RoundedRectangle(cornerRadius: theme.shapes.medium))
    }

    private var menuArea: some View {
        HStack(spacing: theme.spacing.medium) {
            posterView
            episodeDetails
        }
        .padding(.vertical, theme.spacing.xSmall)
        .padding(.leading, theme.spacing.small)
    }

    private var posterView: some View {
        PosterItemView(
            title: showName,
            posterUrl: imageUrl,
            posterWidth: ProgressEpisodeRowConstants.posterWidth,
            aspectRatio: ImageType.poster.aspect
        )
        .overlay(alignment: .topTrailing) {
            if remainingEpisodes > 0 {
                episodesLeftBadge
                    .offset(x: theme.spacing.xSmall, y: -theme.spacing.xxSmall)
            }
        }
    }

    private var episodesLeftBadge: some View {
        Text("\(remainingEpisodes)")
            .textStyle(theme.typography.labelSmall)
            .foregroundStyle(.appOnSecondary)
            .lineLimit(1)
            .fixedSize()
            .padding(.horizontal, theme.spacing.xSmall)
            .padding(.vertical, theme.spacing.xxSmall)
            .frame(minWidth: ProgressEpisodeRowConstants.badgeMinWidth)
            .background(.appSecondary, in: Capsule().inset(by: ProgressEpisodeRowConstants.badgeBorder))
            .background(.appSurface, in: Capsule())
    }

    private var episodeDetails: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxxSmall) {
            Text(showName)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(.appOnSurface)
                .lineLimit(1)
                .contentShape(Rectangle())
                .onTapGesture(perform: onShowTitleClick)

            episodeNumberLine

            if let episodeTitle {
                Text(episodeTitle)
                    .textStyle(theme.typography.bodySmall)
                    .foregroundStyle(.appOnSurfaceVariant)
                    .lineLimit(1)
            }

            if totalCount > 0 {
                progressLine
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var episodeNumberLine: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: theme.spacing.xSmall) {
                episodeNumberAndRuntime
                newSeasonText
            }
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: theme.spacing.xSmall) { episodeNumberAndRuntime }
                newSeasonText
            }
            VStack(alignment: .leading, spacing: 0) {
                episodeNumberAndRuntime
                newSeasonText
            }
        }
    }

    @ViewBuilder
    private var episodeNumberAndRuntime: some View {
        Text(episodeNumber)
            .textStyle(theme.typography.titleMedium)
            .foregroundStyle(.appOnSurface)
            .lineLimit(1)
        if let runtime {
            Text(runtime)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(.appOnSurfaceVariant)
                .lineLimit(1)
        }
    }

    @ViewBuilder
    private var newSeasonText: some View {
        if let newSeasonLabel {
            Text(newSeasonLabel)
                .textStyle(theme.typography.labelMedium)
                .foregroundStyle(.appSecondary)
                .lineLimit(1)
        }
    }

    private var progressLine: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: theme.spacing.xSmall) {
                progressBar
                progressText
            }
            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                progressBar
                progressText
            }
        }
    }

    @ViewBuilder
    private var progressBar: some View {
        if showProgressBar {
            SegmentedProgressBar(
                segmentProgress: [Float(watchedCount) / Float(totalCount)],
                height: ProgressEpisodeRowConstants.progressHeight
            )
            .frame(minWidth: ProgressEpisodeRowConstants.progressMinWidth)
        }
    }

    private var progressText: some View {
        Text(["\(watchedCount)/\(totalCount)", timeLeft].compactMap(\.self).joined(separator: " · "))
            .textStyle(theme.typography.labelSmall)
            .foregroundStyle(.appOnSurfaceVariant)
    }

    private var watchedButton: some View {
        MarkWatchedButton(
            size: ProgressEpisodeRowConstants.checkmarkSize,
            tapTargetSize: CGSize(
                width: ProgressEpisodeRowConstants.tapTargetWidth,
                height: ProgressEpisodeRowConstants.tapTargetHeight
            ),
            isUpdating: isUpdating,
            testTag: markWatchedTestTag,
            onToggle: {
                Haptics.impact(isEnabled: hapticFeedbackEnabled)
                onMarkWatched()
            },
            onLongPress: onMarkWatchedLongPress,
            longPressLabel: markWatchedLongPressLabel
        )
        .accessibilityLabel(markWatchedLabel)
        .padding(.horizontal, theme.spacing.xSmall)
    }
}

private enum ProgressEpisodeRowConstants {
    static let posterWidth: CGFloat = 60
    static let badgeMinWidth: CGFloat = 24
    static let badgeBorder: CGFloat = TvManiacBorder.thick
    static let progressHeight: CGFloat = 4
    static let progressMinWidth: CGFloat = 40
    static let checkmarkSize: CGFloat = TvManiacControlSize.medium
    static let tapTargetWidth: CGFloat = 48
    static let tapTargetHeight: CGFloat = 106
}

#Preview {
    VStack {
        ForEach([nil, "Watched S02E01 · L'ame Perdue"], id: \.self) { watchedLabel in
            ProgressEpisodeRow(
                showName: "The Walking Dead: Daryl Dixon",
                episodeNumber: "S02E01",
                remainingEpisodes: 7,
                runtime: "1h 16m",
                episodeTitle: "L'ame Perdue",
                imageUrl: nil,
                watchedCount: 3,
                totalCount: 10,
                showProgressBar: true,
                timeLeft: "5h 15m left",
                newSeasonLabel: "New Season",
                contentDescription: "The Walking Dead: Daryl Dixon, S02E01",
                markWatchedLabel: "Mark watched",
                markWatchedLongPressLabel: "Custom watch date",
                watchedLabel: watchedLabel,
                onClick: {},
                onShowTitleClick: {},
                onMarkWatched: {}
            )
        }
    }
    .appPreview()
}
