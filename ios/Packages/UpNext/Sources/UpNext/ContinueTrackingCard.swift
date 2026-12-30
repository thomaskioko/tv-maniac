import Components
import DesignSystem
import Models
import SwiftUI

public struct ContinueTrackingCard: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    private let episode: SwiftContinueTrackingEpisode
    private let dayLabelFormat: (_ count: Int) -> String
    private let tbdLabel: String
    private let openHint: String
    private let onOpen: () -> Void
    private let onMarkWatched: () -> Void
    private let onMarkWatchedLongPress: (() -> Void)?
    private let isUpdating: Bool
    private let menuItems: [EpisodeRowMenuItem]
    private let watchedButtonTag: String?
    private let watchedRowTag: String?
    private let cardTag: String?

    public init(
        episode: SwiftContinueTrackingEpisode,
        dayLabelFormat: @escaping (_ count: Int) -> String,
        tbdLabel: String,
        openHint: String = "",
        onOpen: @escaping () -> Void = {},
        onMarkWatched: @escaping () -> Void,
        onMarkWatchedLongPress: (() -> Void)? = nil,
        isUpdating: Bool = false,
        menuItems: [EpisodeRowMenuItem] = [],
        watchedButtonTag: String? = nil,
        watchedRowTag: String? = nil,
        cardTag: String? = nil
    ) {
        self.episode = episode
        self.dayLabelFormat = dayLabelFormat
        self.tbdLabel = tbdLabel
        self.openHint = openHint
        self.onOpen = onOpen
        self.onMarkWatched = onMarkWatched
        self.onMarkWatchedLongPress = onMarkWatchedLongPress
        self.isUpdating = isUpdating
        self.menuItems = menuItems
        self.watchedButtonTag = watchedButtonTag
        self.watchedRowTag = watchedRowTag
        self.cardTag = cardTag
    }

    public var body: some View {
        card(
            Button(action: onOpen) {
                menuArea.contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityHint(openHint)
            .episodeRowMenu(menuItems) { card(menuArea) }
        )
        .contentShape(Rectangle())
        .onTapGesture(perform: onOpen)
        .watchedRowOverlay(episode.watchedLabel, cornerRadius: theme.shapes.medium, testTag: watchedRowTag)
        .screenTag(cardTag)
    }

    private var isSaving: Bool {
        isUpdating && !episode.isMarkPending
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
                posterUrl: episode.imageUrl,
                posterWidth: DimensionConstants.imageWidth,
                posterHeight: DimensionConstants.cardHeight
            )
            .frame(width: DimensionConstants.imageWidth, height: DimensionConstants.cardHeight)
            .blurEffect(isWatched: episode.isWatched)
            .clipped()

            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                Text(episode.episodeNumberFormatted)
                    .textStyle(theme.typography.titleMedium)
                    .foregroundStyle(.appOnSurface)
                    .lineLimit(1)

                Text(episode.episodeTitle)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurfaceVariant)
                    .lineLimit(2)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    private var trailingContent: some View {
        if episode.hasAired {
            Button(action: onMarkWatched) {
                ZStack {
                    Circle()
                        .fill(episode.isWatched ? .appSuccess : .appGrey)
                        .frame(
                            width: DimensionConstants.checkmarkSize,
                            height: DimensionConstants.checkmarkSize
                        )
                    if isSaving {
                        ProgressView()
                            .progressViewStyle(.circular)
                            .tint(theme.colors.onPrimary)
                    } else {
                        Image(systemName: "checkmark")
                            .textStyle(theme.typography.titleSmall)
                            .foregroundStyle(.white)
                    }
                }
                .frame(width: DimensionConstants.tapTargetSize, height: DimensionConstants.cardHeight)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .testTag(watchedButtonTag)
            .accessibilityAddTraits(episode.isWatched ? .isSelected : [])
            .disabled(isSaving)
            .onTapGesture {}
            .highPriorityGesture(
                LongPressGesture().onEnded { _ in
                    guard let onMarkWatchedLongPress else { return }
                    Haptics.impact(isEnabled: hapticFeedbackEnabled, style: .medium)
                    onMarkWatchedLongPress()
                }
            )
        } else if let daysUntilAir = episode.daysUntilAir, daysUntilAir > 0 {
            VStack(spacing: 0) {
                Text("\(daysUntilAir)")
                    .textStyle(theme.typography.titleLarge)
                    .foregroundStyle(.appOnSurfaceVariant)
                Text(dayLabelFormat(Int(daysUntilAir)))
                    .textStyle(theme.typography.labelSmall)
                    .foregroundStyle(.appOnSurfaceVariant)
            }
            .padding(.trailing, theme.spacing.small)
        } else {
            Text(tbdLabel)
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(.appOnSurfaceVariant)
                .padding(.trailing, theme.spacing.small)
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
        ContinueTrackingCard(
            episode: SwiftContinueTrackingEpisode(
                episodeId: 123,
                seasonId: 1,
                showId: 1,
                episodeNumber: 3,
                seasonNumber: 2,
                episodeNumberFormatted: "S02 | E03",
                episodeTitle: "Re:start",
                imageUrl: nil,
                isWatched: false,
                daysUntilAir: nil,
                hasAired: true
            ),
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onMarkWatched: {}
        )

        ContinueTrackingCard(
            episode: SwiftContinueTrackingEpisode(
                episodeId: 122,
                seasonId: 1,
                showId: 1,
                episodeNumber: 2,
                seasonNumber: 2,
                episodeNumberFormatted: "S02 | E02",
                episodeTitle: "Previous Episode",
                imageUrl: nil,
                isWatched: true,
                daysUntilAir: nil,
                hasAired: true
            ),
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onMarkWatched: {}
        )

        ContinueTrackingCard(
            episode: SwiftContinueTrackingEpisode(
                episodeId: 124,
                seasonId: 1,
                showId: 1,
                episodeNumber: 5,
                seasonNumber: 2,
                episodeNumberFormatted: "S02 | E05",
                episodeTitle: "Upcoming Episode",
                imageUrl: nil,
                isWatched: false,
                daysUntilAir: 14,
                hasAired: false
            ),
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onMarkWatched: {}
        )

        ContinueTrackingCard(
            episode: SwiftContinueTrackingEpisode(
                episodeId: 125,
                seasonId: 1,
                showId: 1,
                episodeNumber: 6,
                seasonNumber: 2,
                episodeNumberFormatted: "S02 | E06",
                episodeTitle: "Unknown Air Date",
                imageUrl: nil,
                isWatched: false,
                daysUntilAir: nil,
                hasAired: false
            ),
            dayLabelFormat: { count in count == 1 ? "day" : "days" },
            tbdLabel: "TBD",
            onMarkWatched: {}
        )
    }
    .padding()
}
