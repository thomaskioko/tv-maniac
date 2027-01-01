import DesignSystem
import Nuke
import NukeUI
import SwiftUI

public enum GlassHeaderDefaults {
    public static let blurRadius: CGFloat = 28
    public static let sharpFade: ClosedRange<CGFloat> = 0.52 ... 0.74
    public static let blurredFade: ClosedRange<CGFloat> = 0.56 ... 0.96
    public static let blurredTintOpacity: Double = 0.35
    public static let imageHeightToWidth: CGFloat = 1.35
    public static let imageMaxWindowHeight: CGFloat = 2 / 3
    public static let logoBottom: CGFloat = 0.76
    public static let logoWidth: CGFloat = 0.7
    public static let logoHeightToHeaderWidth: CGFloat = 0.25
    public static let logoFadeDuration: Double = 0.3
    public static let shadowRadius: CGFloat = 8
    public static let shadowOpacity: Double = 0.45
    public static let titleShadowOpacity: Double = 0.8

    public static func imageHeight(width: CGFloat, windowHeight: CGFloat) -> CGFloat {
        min(width * imageHeightToWidth, windowHeight * imageMaxWindowHeight)
    }
}

public struct GlassHeaderView<Content: View>: View {
    @Environment(\.appTheme) private var theme

    private let imageUrl: String?
    private let height: CGFloat
    private let pageColor: Color?
    private let blurRadius: CGFloat
    private let sharpFade: ClosedRange<CGFloat>
    private let blurredFade: ClosedRange<CGFloat>
    private let content: Content

    public init(
        imageUrl: String?,
        height: CGFloat,
        pageColor: Color? = nil,
        blurRadius: CGFloat = GlassHeaderDefaults.blurRadius,
        sharpFade: ClosedRange<CGFloat> = GlassHeaderDefaults.sharpFade,
        blurredFade: ClosedRange<CGFloat> = GlassHeaderDefaults.blurredFade,
        @ViewBuilder content: () -> Content = { EmptyView() }
    ) {
        self.imageUrl = imageUrl
        self.height = height
        self.pageColor = pageColor
        self.blurRadius = blurRadius
        self.sharpFade = sharpFade
        self.blurredFade = blurredFade
        self.content = content()
    }

    public var body: some View {
        ZStack(alignment: .top) {
            Color.clear.frame(height: height)
            content
        }
        .frame(maxWidth: .infinity)
        .background {
            GeometryReader { proxy in
                let pull = max(0, -(proxy.bounds(of: .scrollView)?.minY ?? 0))

                layers(width: proxy.size.width, height: height + pull)
                    .offset(y: -pull)
            }
        }
        .animation(nil, value: height)
        .background(page)
    }

    private var page: Color {
        pageColor ?? theme.colors.background
    }

    private func layers(width: CGFloat, height: CGFloat) -> some View {
        LazyImage(request: request(width: width)) { state in
            if let image = state.image {
                let picture = image
                    .resizable()
                    .scaledToFill()
                    .frame(width: width, height: height, alignment: .top)
                    .clipped()

                ZStack {
                    picture
                        .blur(radius: blurRadius, opaque: true)
                        .clipped()
                        .overlay(page.opacity(GlassHeaderDefaults.blurredTintOpacity))
                        .mask(fade(blurredFade))

                    picture.mask(fade(sharpFade))
                }
            } else {
                PosterPlaceholder(posterWidth: width, posterHeight: height, shadowToken: TvManiacShadowToken.none)
                    .mask(fade(sharpFade.lowerBound ... blurredFade.upperBound))
            }
        }
        .frame(width: width, height: height)
        .accessibilityHidden(true)
    }

    private func request(width: CGFloat) -> ImageRequest? {
        ImageConfiguration.transformURL(imageUrl ?? "", imageType: .backdrop).map { url in
            ImageRequest(url: url, processors: [.resize(size: CGSize(width: width, height: height), unit: .points)])
        }
    }

    private func fade(_ range: ClosedRange<CGFloat>) -> LinearGradient {
        let steps = 8
        let stops = (0 ... steps).map { step in
            let progress = CGFloat(step) / CGFloat(steps)
            return Gradient.Stop(
                color: .black.opacity(1 - progress * progress * (3 - 2 * progress)),
                location: range.lowerBound + progress * (range.upperBound - range.lowerBound)
            )
        }
        return LinearGradient(stops: stops, startPoint: .top, endPoint: .bottom)
    }
}

#Preview("With an image and a logo") {
    GlassHeaderView(imageUrl: "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg", height: 526) {
        ShowLogoView(title: "Arcane", logoUrl: "https://image.tmdb.org/t/p/w500/wheCC4cPW4dQ1fNZzBsZ5BBbsUJ.png")
            .frame(height: 400, alignment: .bottom)
    }
    .appPreview()
}

#Preview("No image and no logo") {
    GlassHeaderView(imageUrl: nil, height: 526) {
        ShowLogoView(title: "Arcane", logoUrl: nil)
            .frame(height: 400, alignment: .bottom)
    }
    .appPreview()
}
