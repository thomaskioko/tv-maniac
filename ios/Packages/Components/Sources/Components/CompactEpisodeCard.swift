import DesignSystem
import SwiftUI

public struct CompactEpisodeCard: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    private let episodeNumber: String
    private let episodeTitle: String
    private let imageUrl: String?
    private let isWatched: Bool
    private let hasAired: Bool
    private let daysUntilAir: Int?
    private let watchedLabel: String?
    private let dayLabelFormat: (_ count: Int) -> String
    private let tbdLabel: String
    private let openHint: String
    private let menuItems: [EpisodeRowMenuItem]
    private let testTag: String?
    private let markWatchedTestTag: String?
    private let markWatchedLabel: String
    private let markWatchedLongPressLabel: String
    private let watchedRowTag: String?
    private let onClick: () -> Void
    private let onMarkWatched: () -> Void
    private let onMarkWatchedLongPress: (() -> Void)?
    private let isUpdating: Bool
    private let showName: String?
    private let longPressLabel: String
    private let onLongClick: (() -> Void)?

    public init(
        episodeNumber: String,
        episodeTitle: String,
        imageUrl: String?,
        isWatched: Bool,
        hasAired: Bool,
        daysUntilAir: Int?,
        watchedLabel: String?,
        dayLabelFormat: @escaping (_ count: Int) -> String,
        tbdLabel: String,
        openHint: String = "",
        menuItems: [EpisodeRowMenuItem] = [],
        testTag: String? = nil,
        markWatchedTestTag: String? = nil,
        markWatchedLabel: String = "",
        markWatchedLongPressLabel: String = "",
        watchedRowTag: String? = nil,
        onClick: @escaping () -> Void,
        onMarkWatched: @escaping () -> Void,
        onMarkWatchedLongPress: (() -> Void)? = nil,
        isUpdating: Bool = false,
        showName: String? = nil,
        longPressLabel: String = "",
        onLongClick: (() -> Void)? = nil
    ) {
        self.episodeNumber = episodeNumber
        self.episodeTitle = episodeTitle
        self.imageUrl = imageUrl
        self.isWatched = isWatched
        self.hasAired = hasAired
        self.daysUntilAir = daysUntilAir
        self.watchedLabel = watchedLabel
        self.dayLabelFormat = dayLabelFormat
        self.tbdLabel = tbdLabel
        self.openHint = openHint
        self.menuItems = menuItems
        self.testTag = testTag
        self.markWatchedTestTag = markWatchedTestTag
        self.markWatchedLabel = markWatchedLabel
        self.markWatchedLongPressLabel = markWatchedLongPressLabel
        self.watchedRowTag = watchedRowTag
        self.onClick = onClick
        self.onMarkWatched = onMarkWatched
        self.onMarkWatchedLongPress = onMarkWatchedLongPress
        self.isUpdating = isUpdating
        self.showName = showName
        self.longPressLabel = longPressLabel
        self.onLongClick = onLongClick
    }

    public var body: some View {
        card(
            openButton
                .episodeRowMenu(menuItems) { card(menuArea) }
        )
        .contentShape(Rectangle())
        .onTapGesture(perform: onClick)
        .watchedRowOverlay(watchedLabel, cornerRadius: theme.shapes.medium, testTag: watchedRowTag)
        .screenTag(testTag)
    }

    @ViewBuilder
    private var openButton: some View {
        let button = Button(action: onClick) {
            menuArea.contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityHint(openHint)

        if let onLongClick {
            button
                .accessibilityAction(named: Text(longPressLabel), onLongClick)
                .highPriorityGesture(
                    LongPressGesture().onEnded { _ in
                        Haptics.impact(isEnabled: hapticFeedbackEnabled, style: .medium)
                        onLongClick()
                    }
                )
        } else {
            button
        }
    }

    private func card(_ menuArea: some View) -> some View {
        HStack(spacing: theme.spacing.xSmall) {
            menuArea
            trailingContent
                .padding(.trailing, theme.spacing.small)
        }
        .frame(width: DimensionConstants.cardWidth, height: DimensionConstants.cardHeight)
        .background(.appSurfaceVariant)
        .cornerRadius(theme.shapes.medium)
        .appShadow(theme.shadows.medium)
    }

    private var menuArea: some View {
        HStack(spacing: theme.spacing.small) {
            PosterItemView(
                title: nil,
                posterUrl: imageUrl,
                posterWidth: DimensionConstants.imageWidth,
                posterHeight: DimensionConstants.cardHeight
            )
            .frame(width: DimensionConstants.imageWidth, height: DimensionConstants.cardHeight)
            .blurEffect(isWatched: isWatched)
            .clipped()

            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                Text(showName ?? episodeNumber)
                    .textStyle(theme.typography.titleMedium)
                    .foregroundStyle(.appOnSurface)
                    .lineLimit(1)

                Text(showName == nil ? episodeTitle : "\(episodeNumber) · \(episodeTitle)")
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurfaceVariant)
                    .lineLimit(2)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    private var trailingContent: some View {
        if hasAired {
            MarkWatchedButton(
                size: DimensionConstants.checkmarkSize,
                tapTargetSize: CGSize(width: DimensionConstants.tapTargetSize, height: DimensionConstants.cardHeight),
                isWatched: isWatched,
                isUpdating: isUpdating,
                testTag: markWatchedTestTag,
                onToggle: onMarkWatched,
                onLongPress: onMarkWatchedLongPress,
                longPressLabel: markWatchedLongPressLabel
            )
            .accessibilityLabel(markWatchedLabel)
        } else {
            EpisodeAirCountdown(
                daysUntilAir: daysUntilAir,
                dayLabelFormat: dayLabelFormat,
                tbdLabel: tbdLabel,
                color: .appOnSurfaceVariant
            )
            .frame(minWidth: DimensionConstants.tapTargetSize)
        }
    }
}

private enum DimensionConstants {
    static let cardWidth: CGFloat = 300
    static let cardHeight: CGFloat = 120
    static let imageWidth: CGFloat = 100
    static let checkmarkSize: CGFloat = 32
    static let tapTargetSize: CGFloat = 48
}

#Preview {
    VStack(spacing: 16) {
        CompactEpisodeCard(
            episodeNumber: "S02 | E03",
            episodeTitle: "Re:start",
            imageUrl: nil,
            isWatched: false,
            hasAired: true,
            daysUntilAir: nil,
            watchedLabel: nil,
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onClick: {},
            onMarkWatched: {}
        )

        CompactEpisodeCard(
            episodeNumber: "S02 | E02",
            episodeTitle: "Previous Episode",
            imageUrl: nil,
            isWatched: true,
            hasAired: true,
            daysUntilAir: nil,
            watchedLabel: nil,
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onClick: {},
            onMarkWatched: {}
        )

        CompactEpisodeCard(
            episodeNumber: "S02 | E05",
            episodeTitle: "Upcoming Episode",
            imageUrl: nil,
            isWatched: false,
            hasAired: false,
            daysUntilAir: 14,
            watchedLabel: nil,
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onClick: {},
            onMarkWatched: {}
        )

        CompactEpisodeCard(
            episodeNumber: "S02 | E06",
            episodeTitle: "Unknown Air Date",
            imageUrl: nil,
            isWatched: false,
            hasAired: false,
            daysUntilAir: nil,
            watchedLabel: nil,
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onClick: {},
            onMarkWatched: {}
        )

        CompactEpisodeCard(
            episodeNumber: "S02 | E01",
            episodeTitle: "Marked Episode",
            imageUrl: nil,
            isWatched: true,
            hasAired: true,
            daysUntilAir: nil,
            watchedLabel: "Watched S02E01 · Marked Episode",
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onClick: {},
            onMarkWatched: {}
        )

        CompactEpisodeCard(
            episodeNumber: "S02 | E03",
            episodeTitle: "Re:start",
            imageUrl: nil,
            isWatched: false,
            hasAired: true,
            daysUntilAir: nil,
            watchedLabel: nil,
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onClick: {},
            onMarkWatched: {},
            showName: "The Walking Dead: Daryl Dixon"
        )
    }
    .padding()
    .appPreview()
}
