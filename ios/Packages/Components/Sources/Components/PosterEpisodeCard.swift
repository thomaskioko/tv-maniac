import DesignSystem
import SwiftUI

public struct PosterEpisodeCard: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    private let showName: String
    private let episodeNumber: String
    private let imageUrl: String?
    private let runtime: String?
    private let longPressLabel: String
    private let onClick: () -> Void
    private let onLongClick: () -> Void

    private var scaledImageWidth: CGFloat {
        DimensionConstants.imageWidth * ImageDimens.landscapeWidthScale
    }

    private var scaledImageHeight: CGFloat {
        DimensionConstants.imageHeight * ImageDimens.landscapeWidthScale
    }

    public init(
        showName: String,
        episodeNumber: String,
        imageUrl: String?,
        runtime: String?,
        longPressLabel: String,
        onClick: @escaping () -> Void,
        onLongClick: @escaping () -> Void
    ) {
        self.showName = showName
        self.episodeNumber = episodeNumber
        self.imageUrl = imageUrl
        self.runtime = runtime
        self.longPressLabel = longPressLabel
        self.onClick = onClick
        self.onLongClick = onLongClick
    }

    public var body: some View {
        card
            .onTapGesture {
                onClick()
            }
            .onLongPressGesture {
                Haptics.impact(isEnabled: hapticFeedbackEnabled, style: .medium)
                onLongClick()
            }
            .accessibilityAction(named: Text(longPressLabel), onLongClick)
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
            .blurEffect()
            .clipped()

            LinearGradient(
                colors: [.clear, theme.colors.scrim.opacity(0.7)],
                startPoint: .top,
                endPoint: .bottom
            )
            .frame(height: DimensionConstants.scrimHeight)
            .frame(
                width: scaledImageWidth,
                height: scaledImageHeight,
                alignment: .bottom
            )

            if let runtime {
                VStack {
                    HStack {
                        Spacer()
                        Text(runtime)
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

            VStack {
                Spacer()
                HStack {
                    VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                        Text(showName)
                            .textStyle(theme.typography.titleMedium)
                            .foregroundStyle(.appOnScrim)
                            .lineLimit(1)

                        Text(episodeNumber)
                            .textStyle(theme.typography.labelLarge)
                            .foregroundStyle(.appOnScrim.opacity(0.8))
                            .lineLimit(1)
                    }
                    Spacer()
                }
                .padding(theme.spacing.small)
            }
        }
        .frame(width: scaledImageWidth, height: scaledImageHeight)
        .cornerRadius(theme.shapes.small)
        .appShadow(theme.shadows.medium)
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
            showName: "The Walking Dead: Daryl Dixon",
            episodeNumber: "S02E01",
            imageUrl: "/still.jpg",
            runtime: "45 min",
            longPressLabel: "More",
            onClick: {},
            onLongClick: {}
        )
        .padding()
    }
    .appPreview()
}
