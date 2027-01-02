import DesignSystem
import SwiftUI
import YouTubePlayerKit

public struct YoutubeItemView: View {
    @Environment(\.appTheme) private var theme
    @State private var player: YouTubePlayer?

    private let openInYouTube: Bool
    private let key: String
    private let name: String
    private let thumbnailUrl: String
    private let onError: ((Error) -> Void)?

    private var scaledImageWidth: CGFloat {
        DimensionConstants.imageWidth * ImageDimens.landscapeWidthScale
    }

    private var scaledImageHeight: CGFloat {
        DimensionConstants.imageHeight * ImageDimens.landscapeWidthScale
    }

    public init(
        openInYouTube: Bool,
        key: String,
        name: String,
        thumbnailUrl: String,
        onError: ((Error) -> Void)? = nil
    ) {
        self.openInYouTube = openInYouTube
        self.key = key
        self.name = name
        self.thumbnailUrl = thumbnailUrl
        self.onError = onError
    }

    public var body: some View {
        VStack {
            if let player {
                YouTubePlayerView(player)
                    .frame(
                        width: scaledImageWidth,
                        height: scaledImageHeight
                    )
                    .clipShape(
                        RoundedRectangle(
                            cornerRadius: theme.shapes.medium,
                            style: .continuous
                        )
                    )
            } else {
                LazyResizableImage(
                    url: thumbnailUrl,
                    size: CGSize(width: scaledImageWidth, height: scaledImageHeight),
                    placeholderIcon: "play.fill"
                )
                .aspectRatio(contentMode: .fill)
                .frame(
                    width: scaledImageWidth,
                    height: scaledImageHeight
                )
                .clipShape(
                    RoundedRectangle(
                        cornerRadius: theme.shapes.medium,
                        style: .continuous
                    )
                )
                .overlay {
                    overlay
                }
                .appShadow(theme.shadows.small)
                .onTapGesture(perform: openVideo)
            }

            HStack {
                Text(name)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurfaceVariant)
                    .lineLimit(DimensionConstants.lineLimits)
                    .padding([.trailing], theme.spacing.medium)

                Spacer()
            }
        }
        .frame(width: scaledImageWidth)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(name)
    }

    private var overlay: some View {
        ZStack {
            theme.colors.scrim.opacity(DimensionConstants.overlayOpacity)

            Image(systemName: "play.circle.fill")
                .resizable()
                .frame(
                    width: DimensionConstants.overlayWidth,
                    height: DimensionConstants.overlayHeight,
                    alignment: .center
                )
                .symbolRenderingMode(.palette)
                .foregroundStyle(.appOnScrim, .appScrim.opacity(TvManiacOpacity.half))
                .scaledToFit()
                .imageScale(.medium)
                .padding(theme.spacing.medium)
        }
        .frame(
            width: scaledImageWidth,
            height: scaledImageHeight
        )
        .clipShape(
            RoundedRectangle(
                cornerRadius: theme.shapes.medium,
                style: .continuous
            )
        )
    }

    private func openVideo() {
        if openInYouTube {
            if let url = urlBuilder(path: key) {
                UIApplication.shared.open(url)
            }
        } else {
            let newPlayer = YouTubePlayer(
                source: .video(id: key),
                parameters: .init(
                    autoPlay: false,
                    loopEnabled: true,
                    showControls: true
                ),
                configuration: .init(
                    fullscreenMode: .system,
                    allowsPictureInPictureMediaPlayback: false,
                    automaticallyAdjustsContentInsets: true
                )
            )
            player = newPlayer
            Task { @MainActor in
                do {
                    try await newPlayer.play()
                } catch {
                    player = nil
                    onError?(error)
                }
            }
        }
    }
}

private func urlBuilder(path: String? = nil) -> URL? {
    guard let path else {
        return nil
    }
    var components = URLComponents()
    components.scheme = "https"
    components.host = "www.youtube.com"
    components.path = "/embed/\(path)"
    return components.url
}

private enum DimensionConstants {
    static let imageWidth: CGFloat = 260
    static let imageHeight: CGFloat = 140
    static let overlayOpacity: Double = 0.2
    static let overlayWidth: CGFloat = 50
    static let overlayHeight: CGFloat = 50
    static let lineLimits: Int = 1
}

#Preview {
    YoutubeItemView(
        openInYouTube: false,
        key: "XZ8daibM3AE",
        name: "Series Trailer",
        thumbnailUrl: "https://i.ytimg.com/vi/XZ8daibM3AE/hqdefault.jpg"
    )
}
