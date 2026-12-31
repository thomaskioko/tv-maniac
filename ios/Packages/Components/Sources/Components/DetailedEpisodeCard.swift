import DesignSystem
import NukeUI
import SwiftUI

public struct DetailedEpisodeCard: View {
    fileprivate let imageUrl: String?
    fileprivate let episodeNumber: String
    fileprivate let episodeTitle: String
    fileprivate let overview: String?
    fileprivate let isWatched: Bool
    fileprivate let hasAired: Bool
    fileprivate let daysUntilAir: Int?
    fileprivate let dayLabelFormat: (_ count: Int) -> String
    fileprivate let tbdLabel: String
    fileprivate let markWatchedLabel: String
    fileprivate let markWatchedLongPressLabel: String
    fileprivate let moreLabel: String
    fileprivate let openHint: String
    fileprivate let showName: String?
    fileprivate let badge: String?
    fileprivate let airDate: String?
    fileprivate let runtime: String?
    fileprivate let rating: Double?
    fileprivate let menuItems: [EpisodeRowMenuItem]
    fileprivate let testTag: String?
    fileprivate let markWatchedTestTag: String?
    fileprivate let menuButtonTestTag: String?
    fileprivate let isUpdating: Bool
    fileprivate let onClick: () -> Void
    fileprivate let onMarkWatched: () -> Void
    fileprivate let onMarkWatchedLongPress: (() -> Void)?
    fileprivate let onLongClick: (() -> Void)?
    fileprivate let onMenuClick: (() -> Void)?

    public init(
        imageUrl: String?,
        episodeNumber: String,
        episodeTitle: String,
        overview: String?,
        isWatched: Bool,
        hasAired: Bool,
        daysUntilAir: Int?,
        dayLabelFormat: @escaping (_ count: Int) -> String,
        tbdLabel: String,
        markWatchedLabel: String,
        markWatchedLongPressLabel: String,
        moreLabel: String,
        openHint: String = "",
        showName: String? = nil,
        badge: String? = nil,
        airDate: String? = nil,
        runtime: String? = nil,
        rating: Double? = nil,
        menuItems: [EpisodeRowMenuItem] = [],
        testTag: String? = nil,
        markWatchedTestTag: String? = nil,
        menuButtonTestTag: String? = nil,
        isUpdating: Bool = false,
        onClick: @escaping () -> Void,
        onMarkWatched: @escaping () -> Void,
        onMarkWatchedLongPress: (() -> Void)? = nil,
        onLongClick: (() -> Void)? = nil,
        onMenuClick: (() -> Void)? = nil
    ) {
        self.imageUrl = imageUrl
        self.episodeNumber = episodeNumber
        self.episodeTitle = episodeTitle
        self.overview = overview
        self.isWatched = isWatched
        self.hasAired = hasAired
        self.daysUntilAir = daysUntilAir
        self.dayLabelFormat = dayLabelFormat
        self.tbdLabel = tbdLabel
        self.markWatchedLabel = markWatchedLabel
        self.markWatchedLongPressLabel = markWatchedLongPressLabel
        self.moreLabel = moreLabel
        self.openHint = openHint
        self.showName = showName
        self.badge = badge
        self.airDate = airDate
        self.runtime = runtime
        self.rating = rating
        self.menuItems = menuItems
        self.testTag = testTag
        self.markWatchedTestTag = markWatchedTestTag
        self.menuButtonTestTag = menuButtonTestTag
        self.isUpdating = isUpdating
        self.onClick = onClick
        self.onMarkWatched = onMarkWatched
        self.onMarkWatchedLongPress = onMarkWatchedLongPress
        self.onLongClick = onLongClick
        self.onMenuClick = onMenuClick
    }

    var imageAddress: URL? {
        ImageConfiguration.transformURL(imageUrl ?? "", imageType: .smallBackdrop)
    }

    public var body: some View {
        LazyImage(url: imageAddress) { state in
            DetailedEpisodeCardContent(card: self, image: state.image)
        }
        .processors([.resize(size: DimensionConstants.imageSize, unit: .points)])
    }
}

struct DetailedEpisodeCardContent: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    let card: DetailedEpisodeCard
    let image: Image?

    var body: some View {
        ZStack(alignment: .bottom) {
            openButton
                .episodeRowMenu(card.menuItems) {
                    ZStack(alignment: .bottom) {
                        face
                        controls
                    }
                    .fixedSize(horizontal: false, vertical: true)
                }
            controls
        }
        .appShadow(theme.shadows.medium)
        .screenTag(card.testTag)
    }

    @ViewBuilder
    private var openButton: some View {
        let button = Button(action: card.onClick) {
            face.contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(spokenText)
        .accessibilityHint(card.openHint)

        if let onLongClick = card.onLongClick {
            button
                .accessibilityAction(named: Text(card.moreLabel), onLongClick)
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

    private var spokenText: String {
        [
            card.badge,
            card.episodeNumber,
            card.showName,
            card.episodeTitle,
            card.airDate,
            card.overview,
            card.hasAired ? nil : countdownText,
            card.runtime,
            score,
        ]
        .compactMap { $0 }
        .filter { !$0.isEmpty }
        .joined(separator: ", ")
    }

    private var countdownText: String {
        guard let days = card.daysUntilAir, days > 0 else { return card.tbdLabel }
        return "\(days) \(card.dayLabelFormat(days))"
    }

    private var score: String? {
        card.rating?.formatted(.number.precision(.fractionLength(1)))
    }

    private var muted: Color {
        theme.colors.onScrim.opacity(DimensionConstants.mutedAlpha)
    }

    private var face: some View {
        VStack(alignment: .leading, spacing: 0) {
            still
            details
                .fixedSize(horizontal: false, vertical: true)
                .padding(.horizontal, theme.spacing.medium)
                .padding(.top, theme.spacing.small)
            Spacer(minLength: theme.spacing.xSmall)
            bottomRow(check: checkPlace, info: info, menu: Color.clear.frame(width: touchTarget, height: touchTarget))
        }
        .frame(width: DimensionConstants.imageSize.width)
        .frame(minHeight: DimensionConstants.minHeight, maxHeight: .infinity, alignment: .top)
        .background { backdrop }
        .clipShape(RoundedRectangle(cornerRadius: theme.shapes.large))
    }

    private var controls: some View {
        bottomRow(check: checkButton, info: info.hidden(), menu: menuButton)
            .frame(width: DimensionConstants.imageSize.width)
    }

    private var touchTarget: CGFloat {
        DimensionConstants.touchTarget
    }

    private var backdrop: some View {
        theme.colors.grey
            .overlay {
                image?
                    .resizable()
                    .scaledToFill()
                    .scaleEffect(DimensionConstants.backdropOverscan)
                    .blur(radius: DimensionConstants.backdropBlur)
            }
            .overlay(theme.colors.scrim.opacity(DimensionConstants.backdropDim))
            .clipped()
            .accessibilityHidden(true)
    }

    private var still: some View {
        Group {
            if let image {
                image
                    .resizable()
                    .scaledToFill()
                    .frame(width: DimensionConstants.imageSize.width, height: DimensionConstants.imageSize.height)
                    .blurEffect(isWatched: card.isWatched)
            } else {
                PosterPlaceholder(
                    posterWidth: DimensionConstants.imageSize.width,
                    posterHeight: DimensionConstants.imageSize.height,
                    posterRadius: 0,
                    shadowToken: TvManiacShadowToken.none
                )
            }
        }
        .frame(width: DimensionConstants.imageSize.width, height: DimensionConstants.imageSize.height)
        .clipped()
        .mask(
            LinearGradient(
                stops: [
                    .init(color: theme.colors.scrim, location: DimensionConstants.imageFadeStart),
                    .init(color: .clear, location: 1),
                ],
                startPoint: .top,
                endPoint: .bottom
            )
        )
        .accessibilityHidden(true)
    }

    private var details: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            numberLine

            Text(card.showName ?? card.episodeTitle)
                .textStyle(theme.typography.labelLarge)
                .foregroundStyle(.appOnScrim)
                .lineLimit(dynamicTypeSize.isAccessibilitySize ? nil : 1)

            VStack(alignment: .leading, spacing: 0) {
                if card.showName != nil {
                    overviewText(card.episodeTitle, lines: 1)
                }
                overviewText(card.overview, lines: card.showName == nil ? 3 : 2)
            }
        }
        .multilineTextAlignment(.leading)
    }

    private func overviewText(_ text: String?, lines: Int) -> some View {
        Text(text.flatMap { $0.isEmpty ? nil : $0 } ?? " ")
            .textStyle(theme.typography.bodySmall)
            .foregroundStyle(muted)
            .lineLimit(lines, reservesSpace: true)
            .fixedSize(horizontal: false, vertical: true)
    }

    private var numberLine: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: theme.spacing.xSmall) {
                badgeView
                number
                Spacer(minLength: theme.spacing.xSmall)
                date
            }
            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                HStack(spacing: theme.spacing.xSmall) {
                    badgeView
                    number
                }
                date
            }
            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                badgeView
                number
                date
            }
        }
        .frame(maxWidth: .infinity, minHeight: DimensionConstants.badgeHeight, alignment: .leading)
    }

    @ViewBuilder
    private var badgeView: some View {
        if let badge = card.badge {
            HStack(spacing: theme.spacing.xxSmall) {
                if card.isWatched {
                    Image(systemName: "checkmark")
                }
                Text(badge)
                    .textCase(.uppercase)
                    .lineLimit(1)
                    .minimumScaleFactor(DimensionConstants.minimumTextScale)
            }
            .textStyle(theme.typography.labelSmall)
            .fontWeight(.bold)
            .foregroundStyle(card.isWatched ? theme.colors.onScrim : theme.colors.scrim)
            .padding(.horizontal, theme.spacing.xSmall)
            .frame(minHeight: DimensionConstants.badgeHeight)
            .background(
                theme.colors.onScrim.opacity(card.isWatched ? DimensionConstants.watchedBadgeAlpha : 1),
                in: Capsule()
            )
        }
    }

    private var number: some View {
        Text(card.episodeNumber)
            .textStyle(theme.typography.labelSmall)
            .foregroundStyle(muted)
            .lineLimit(1)
            .minimumScaleFactor(DimensionConstants.minimumTextScale)
    }

    @ViewBuilder
    private var date: some View {
        if let airDate = card.airDate {
            Text(airDate)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(muted)
                .lineLimit(1)
                .minimumScaleFactor(DimensionConstants.minimumTextScale)
        }
    }

    private func bottomRow(check: some View, info: some View, menu: some View) -> some View {
        HStack(spacing: theme.spacing.xSmall) {
            check
            info
            menu
        }
        .padding(.horizontal, theme.spacing.medium)
        .padding(.bottom, theme.spacing.medium)
    }

    private var info: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: theme.spacing.xSmall) {
                runtimeText
                Spacer(minLength: theme.spacing.xSmall)
                scoreView
            }
            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                runtimeText
                scoreView
            }
        }
        .frame(maxWidth: .infinity, minHeight: touchTarget, alignment: .leading)
        .accessibilityHidden(true)
    }

    @ViewBuilder
    private var runtimeText: some View {
        if let runtime = card.runtime {
            Text(runtime)
                .textStyle(theme.typography.labelMedium)
                .foregroundStyle(.appOnScrim)
                .lineLimit(1)
        }
    }

    @ViewBuilder
    private var scoreView: some View {
        if let score {
            HStack(spacing: theme.spacing.xxSmall) {
                Image(systemName: "star.fill")
                Text(score)
                    .lineLimit(1)
            }
            .textStyle(theme.typography.labelMedium)
            .foregroundStyle(muted)
        }
    }

    private var countdown: some View {
        EpisodeAirCountdown(
            daysUntilAir: card.daysUntilAir,
            dayLabelFormat: card.dayLabelFormat,
            tbdLabel: card.tbdLabel,
            color: .appOnScrim
        )
        .frame(minWidth: touchTarget, minHeight: touchTarget)
    }

    @ViewBuilder
    private var checkPlace: some View {
        if card.hasAired {
            Color.clear.frame(width: touchTarget, height: touchTarget)
        } else {
            countdown.accessibilityHidden(true)
        }
    }

    @ViewBuilder
    private var checkButton: some View {
        if card.hasAired {
            MarkWatchedButton(
                size: DimensionConstants.checkSize,
                tapTargetSize: CGSize(width: touchTarget, height: touchTarget),
                checkmarkStyle: theme.typography.labelMedium,
                checkmarkColor: theme.colors.scrim,
                isWatched: card.isWatched,
                isUpdating: card.isUpdating,
                testTag: card.markWatchedTestTag,
                onToggle: card.onMarkWatched,
                onLongPress: card.onMarkWatchedLongPress,
                longPressLabel: card.markWatchedLongPressLabel
            )
            .outlined()
            .dynamicTypeSize(...DynamicTypeSize.large)
            .accessibilityLabel(card.markWatchedLabel)
        } else {
            countdown.hidden()
        }
    }

    private var menuButton: some View {
        Group {
            if !card.menuItems.isEmpty {
                Menu {
                    EpisodeRowMenuButtons(items: card.menuItems)
                } label: {
                    ellipsis
                }
                .menuOrder(.fixed)
            } else if let onMenuClick = card.onMenuClick {
                Button(action: onMenuClick) {
                    ellipsis
                }
            } else {
                ellipsis
                    .accessibilityAddTraits(.isButton)
                    .disabled(true)
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(card.moreLabel)
        .testTag(card.menuButtonTestTag)
    }

    private var ellipsis: some View {
        Image(systemName: "ellipsis")
            .textStyle(theme.typography.titleMedium)
            .foregroundStyle(.appOnScrim)
            .frame(width: touchTarget, height: touchTarget)
            .contentShape(Rectangle())
    }
}

private enum DimensionConstants {
    static let imageSize = CGSize(width: 300, height: 300 / ImageDimens.backdropAspect)
    static let minHeight: CGFloat = 340
    static let touchTarget: CGFloat = 44
    static let checkSize: CGFloat = 22
    static let badgeHeight: CGFloat = 18
    static let imageFadeStart: CGFloat = 2 / 3
    static let backdropOverscan: CGFloat = 1.25
    static let backdropBlur: CGFloat = 40
    static let backdropDim = 0.7
    static let mutedAlpha = 0.7
    static let watchedBadgeAlpha = 0.2
    static let minimumTextScale: CGFloat = 0.5
}

#Preview {
    ScrollView(.horizontal) {
        HStack {
            DetailedEpisodeCard(
                imageUrl: nil,
                episodeNumber: "S01 | E05",
                episodeTitle: "Solitude",
                overview: "Determined to find answers, Jonah pieces together a chilling theory about Jurek's true motive.",
                isWatched: false,
                hasAired: true,
                daysUntilAir: nil,
                dayLabelFormat: { count in count == 1 ? "day" : "days" },
                tbdLabel: "TBD",
                markWatchedLabel: "Mark watched",
                markWatchedLongPressLabel: "Custom watch date",
                moreLabel: "More",
                badge: "Up Next",
                airDate: "Nov 19, 2026",
                runtime: "54m",
                rating: 7.5,
                onClick: {},
                onMarkWatched: {}
            )

            DetailedEpisodeCard(
                imageUrl: nil,
                episodeNumber: "S01 | E06",
                episodeTitle: "Only Connect",
                overview: "Jonah makes a grim discovery in the woods. Saga goes to extreme lengths to win Jurek over.",
                isWatched: false,
                hasAired: false,
                daysUntilAir: 7,
                dayLabelFormat: { count in count == 1 ? "day" : "days" },
                tbdLabel: "TBD",
                markWatchedLabel: "Mark watched",
                markWatchedLongPressLabel: "Custom watch date",
                moreLabel: "More",
                airDate: "Nov 26, 2026",
                runtime: "45m",
                onClick: {},
                onMarkWatched: {}
            )
        }
        .fixedSize(horizontal: false, vertical: true)
    }
    .padding()
    .appPreview()
}
