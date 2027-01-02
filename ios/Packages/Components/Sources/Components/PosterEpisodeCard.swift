import DesignSystem
import SwiftUI

public struct PosterEpisodeCard: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    private let title: String
    private let episodeNumber: String
    private let imageUrl: String?
    private let runtime: String?
    private let longPressLabel: String
    private let onClick: () -> Void
    private let onLongClick: (() -> Void)?
    private let isWatched: Bool
    private let hasAired: Bool
    private let daysUntilAir: Int?
    private let dayLabelFormat: (_ count: Int) -> String
    private let tbdLabel: String
    private let watchedMarkLabel: String
    private let openHint: String
    private let testTag: String?

    private var scaledImageWidth: CGFloat {
        DimensionConstants.imageWidth * ImageDimens.landscapeWidthScale
    }

    private var scaledImageHeight: CGFloat {
        DimensionConstants.imageHeight * ImageDimens.landscapeWidthScale
    }

    public init(
        title: String,
        episodeNumber: String,
        imageUrl: String?,
        runtime: String?,
        longPressLabel: String = "",
        isWatched: Bool = false,
        hasAired: Bool = true,
        daysUntilAir: Int? = nil,
        dayLabelFormat: @escaping (_ count: Int) -> String = { "\($0)" },
        tbdLabel: String = "",
        watchedMarkLabel: String = "",
        openHint: String = "",
        testTag: String? = nil,
        onClick: @escaping () -> Void,
        onLongClick: (() -> Void)? = nil
    ) {
        self.title = title
        self.episodeNumber = episodeNumber
        self.imageUrl = imageUrl
        self.runtime = runtime
        self.longPressLabel = longPressLabel
        self.onClick = onClick
        self.onLongClick = onLongClick
        self.isWatched = isWatched
        self.hasAired = hasAired
        self.daysUntilAir = daysUntilAir
        self.dayLabelFormat = dayLabelFormat
        self.tbdLabel = tbdLabel
        self.watchedMarkLabel = watchedMarkLabel
        self.openHint = openHint
        self.testTag = testTag
    }

    public var body: some View {
        tappableCard
            .accessibilityElement(children: .combine)
            .contentShape(.accessibility, Rectangle())
            .accessibilityAddTraits(.isButton)
            .accessibilityHint(openHint)
            .testTag(testTag)
    }

    @ViewBuilder
    private var tappableCard: some View {
        if let onLongClick {
            card
                .onTapGesture(perform: onClick)
                .onLongPressGesture {
                    Haptics.impact(isEnabled: hapticFeedbackEnabled, style: .medium)
                    onLongClick()
                }
                .accessibilityAction(named: Text(longPressLabel), onLongClick)
        } else {
            card
                .onTapGesture(perform: onClick)
        }
    }

    private var timeLabel: String? {
        guard !hasAired else { return runtime }
        guard let daysUntilAir, daysUntilAir > 0 else { return tbdLabel }
        return "\(daysUntilAir) \(dayLabelFormat(daysUntilAir))"
    }

    private var card: some View {
        ZStack {
            LazyResizableImage(
                url: imageUrl,
                imageType: .backdrop,
                size: CGSize(width: scaledImageWidth, height: scaledImageHeight)
            )
            .scaledToFill()
            .frame(width: scaledImageWidth, height: scaledImageHeight)
            .blurEffect(isWatched: isWatched)
            .clipped()
            .accessibilityHidden(true)

            LinearGradient(
                colors: [.clear, theme.colors.scrim.opacity(TvManiacOpacity.muted)],
                startPoint: .top,
                endPoint: .bottom
            )
            .frame(height: DimensionConstants.scrimHeight)
            .frame(
                width: scaledImageWidth,
                height: scaledImageHeight,
                alignment: .bottom
            )

            if let timeLabel {
                VStack {
                    HStack {
                        Spacer()
                        Text(timeLabel)
                            .textStyle(theme.typography.labelSmall)
                            .foregroundStyle(.appOnScrim)
                            .padding(.horizontal, theme.spacing.xxSmall + 2)
                            .padding(.vertical, theme.spacing.xxxSmall)
                            .background(theme.colors.scrim.opacity(0.6))
                            .cornerRadius(theme.shapes.small)
                            .padding(theme.spacing.xSmall)
                    }
                    Spacer()
                }
            }

            if isWatched {
                VStack {
                    HStack {
                        watchedMark
                        Spacer()
                    }
                    Spacer()
                }
            }

            VStack {
                Spacer()
                HStack {
                    VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                        Text(title)
                            .textStyle(theme.typography.titleMedium)
                            .foregroundStyle(.appOnScrim)
                            .lineLimit(1)

                        Text(episodeNumber)
                            .textStyle(theme.typography.labelLarge)
                            .foregroundStyle(.appOnScrim.opacity(TvManiacOpacity.strong))
                            .lineLimit(1)
                    }
                    Spacer()
                }
                .padding(theme.spacing.small)
            }
        }
        .frame(width: scaledImageWidth, height: scaledImageHeight)
        .contentShape(Rectangle())
        .cornerRadius(theme.shapes.small)
        .appShadow(theme.shadows.medium)
    }

    private var watchedMark: some View {
        Image(systemName: "checkmark")
            .textStyle(theme.typography.labelMedium)
            .foregroundStyle(.appScrim)
            .frame(width: theme.spacing.large, height: theme.spacing.large)
            .background(.appSuccess, in: Circle())
            .padding(theme.spacing.xSmall)
            .accessibilityLabel(watchedMarkLabel)
    }
}

private enum DimensionConstants {
    static let imageWidth: CGFloat = 300
    static let imageHeight: CGFloat = 160
    static let scrimHeight: CGFloat = 80
}

#Preview {
    VStack {
        PosterEpisodeCard(
            title: "The Walking Dead: Daryl Dixon",
            episodeNumber: "S02E01",
            imageUrl: "/still.jpg",
            runtime: "45m",
            longPressLabel: "More",
            onClick: {},
            onLongClick: {}
        )
        .padding()

        PosterEpisodeCard(
            title: "Circle of Life",
            episodeNumber: "S02E02",
            imageUrl: nil,
            runtime: "45m",
            isWatched: true,
            watchedMarkLabel: "Watched",
            onClick: {}
        )
        .padding()
    }
    .appPreview()
}
