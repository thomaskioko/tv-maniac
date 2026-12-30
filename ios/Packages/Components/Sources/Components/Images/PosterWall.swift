import DesignSystem
import NukeUI
import SwiftUI

/// Tilted columns of posters that drift up and down and fade out towards the bottom.
///
/// The wall is decoration: it draws nothing for an empty list, takes no touch, and VoiceOver skips it.
/// It stands still when Reduce Motion is on.
public struct PosterWall: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.appTheme) private var theme

    private let posterUrls: [String]

    public init(posterUrls: [String]) {
        self.posterUrls = posterUrls
    }

    public var body: some View {
        if !posterUrls.isEmpty {
            GeometryReader { geometry in
                wall(size: geometry.size)
            }
            .mask(fade)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
        }
    }

    private func wall(size: CGSize) -> some View {
        let spacing = theme.spacing.xSmall
        let posterWidth = max(0, (size.width - spacing * CGFloat(columnCount - 1)) / CGFloat(columnCount))

        return HStack(alignment: .top, spacing: spacing) {
            ForEach(0 ..< columnCount, id: \.self) { column in
                let motion = ColumnMotion(
                    column: column,
                    posterCount: posters(in: column).count,
                    posterStep: posterWidth / ImageDimens.posterAspect + spacing,
                    isDrifting: !reduceMotion
                )
                PosterColumn(
                    posterUrls: posters(in: column),
                    posterWidth: posterWidth,
                    spacing: spacing,
                    wallHeight: size.height,
                    motion: motion
                )
                .id(motion)
            }
        }
        .frame(width: size.width, height: size.height, alignment: .top)
        .scaleEffect(tiltScale)
        .rotationEffect(.degrees(tiltDegrees))
    }

    private func posters(in column: Int) -> [String] {
        let posters = posterUrls.enumerated().filter { $0.offset % columnCount == column }.map(\.element)
        return posters.isEmpty ? posterUrls : posters
    }

    private var fade: some View {
        LinearGradient(
            stops: [
                .init(color: .black, location: 0),
                .init(color: .black.opacity(0.85), location: 0.45),
                .init(color: .black.opacity(0.12), location: 0.7),
                .init(color: .clear, location: 1),
            ],
            startPoint: .top,
            endPoint: .bottom
        )
    }
}

private struct PosterColumn: View {
    @State private var isAtLoopEnd = false

    let posterUrls: [String]
    let posterWidth: CGFloat
    let spacing: CGFloat
    let wallHeight: CGFloat
    let motion: ColumnMotion

    var body: some View {
        VStack(spacing: spacing) {
            ForEach(0 ..< motion.visiblePosterCount(wallHeight: wallHeight), id: \.self) { index in
                WallPoster(url: posterUrls[(motion.firstPoster + index) % posterUrls.count], width: posterWidth)
            }
        }
        .transaction(value: isAtLoopEnd) { $0.animation = nil }
        .geometryGroup()
        .offset(y: motion.offset(isAtLoopEnd: isAtLoopEnd))
        .animation(motion.animation, value: isAtLoopEnd)
        .onAppear { isAtLoopEnd = motion.isDrifting }
    }
}

private struct ColumnMotion: Hashable {
    let column: Int
    let posterCount: Int
    let posterStep: CGFloat
    let isDrifting: Bool

    var firstPoster: Int {
        Int(start)
    }

    var animation: Animation? {
        isDrifting ? .linear(duration: loopHeight / driftPointsPerSecond).repeatForever(autoreverses: false) : nil
    }

    func visiblePosterCount(wallHeight: CGFloat) -> Int {
        posterCount + Int((wallHeight / posterStep).rounded(.up)) + 1
    }

    func offset(isAtLoopEnd: Bool) -> CGFloat {
        let nearOffset = -(start - CGFloat(firstPoster)) * posterStep
        return isAtLoopEnd == movesUp ? nearOffset - loopHeight : nearOffset
    }

    private var movesUp: Bool {
        column.isMultiple(of: 2)
    }

    private var loopHeight: CGFloat {
        posterStep * CGFloat(posterCount)
    }

    private var start: CGFloat {
        let shift = (CGFloat(column) * columnShift).truncatingRemainder(dividingBy: 1)
        return CGFloat(posterCount) * (movesUp ? shift : 1 - shift)
    }
}

private struct WallPoster: View {
    @Environment(\.appTheme) private var theme

    let url: String
    let width: CGFloat

    var body: some View {
        let size = CGSize(width: width, height: width / ImageDimens.posterAspect)

        LazyImage(
            url: ImageConfiguration.transformURL(url, imageType: .smallPoster),
            transaction: Transaction(animation: .easeOut(duration: 0.2))
        ) { state in
            if let image = state.image {
                image
                    .resizable()
                    .scaledToFill()
            }
        }
        .processors([.resize(size: size, unit: .points)])
        .frame(width: size.width, height: size.height)
        .background(theme.colors.onSurface.opacity(0.08))
        .clipShape(RoundedRectangle(cornerRadius: ImageDimens.posterCornerRadius, style: .continuous))
    }
}

private let columnCount = 4
private let columnShift: CGFloat = 0.3
private let driftPointsPerSecond: CGFloat = 12
private let tiltDegrees = 12.0
private let tiltScale: CGFloat = 1.3

#if DEBUG
    #Preview("Posters") {
        PosterWall(
            posterUrls: [
                "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg",
                "https://image.tmdb.org/t/p/w780/9Piw6Zju39bn3enIDLZzPfjMTBR.jpg",
            ]
        )
        .frame(height: 360)
        .appPreview()
    }

    #Preview("No posters") {
        PosterWall(posterUrls: [])
            .appPreview()
    }
#endif
