import DesignSystem
import NukeUI
import SwiftUI

/// Tilted columns of posters that drift up and down, and fade at the top and towards the bottom.
///
/// The wall is decoration: it draws nothing for an empty list, takes no touch, and VoiceOver skips it.
/// It stands still when Reduce Motion is on.
public struct PosterWall: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.appTheme) private var theme
    @State private var driftStart = Date.now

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
        let spacing = theme.spacing.small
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
                    motion: motion,
                    driftStart: driftStart
                )
                .id(motion)
            }
        }
        .frame(width: size.width, height: size.height, alignment: .top)
        .scaleEffect(tiltScale(size: size))
        .rotationEffect(.degrees(tiltDegrees))
    }

    private func tiltScale(size: CGSize) -> CGFloat {
        guard size.width > 0, size.height > 0 else { return 1 }
        let angle = abs(tiltDegrees) * .pi / 180
        let aspect = size.width / size.height
        return cos(angle) + sin(angle) * max(aspect, 1 / aspect)
    }

    private func posters(in column: Int) -> [String] {
        let posters = posterUrls.enumerated().filter { $0.offset % columnCount == column }.map(\.element)
        return posters.isEmpty ? posterUrls : posters
    }

    private var fade: some View {
        LinearGradient(
            stops: [
                .init(color: .black.opacity(0.4), location: 0),
                .init(color: .black.opacity(0.9), location: 0.2),
                .init(color: .black.opacity(0.8), location: 0.55),
                .init(color: .black.opacity(0.12), location: 0.8),
                .init(color: .clear, location: 1),
            ],
            startPoint: .top,
            endPoint: .bottom
        )
    }
}

private struct PosterColumn: View {
    @State private var isAtLoopEnd = false
    @State private var start: CGFloat

    private let posterUrls: [String]
    private let posterWidth: CGFloat
    private let spacing: CGFloat
    private let wallHeight: CGFloat
    private let motion: ColumnMotion

    init(
        posterUrls: [String],
        posterWidth: CGFloat,
        spacing: CGFloat,
        wallHeight: CGFloat,
        motion: ColumnMotion,
        driftStart: Date
    ) {
        self.posterUrls = posterUrls
        self.posterWidth = posterWidth
        self.spacing = spacing
        self.wallHeight = wallHeight
        self.motion = motion
        _start = State(initialValue: motion.start(after: Date.now.timeIntervalSince(driftStart)))
    }

    var body: some View {
        VStack(spacing: spacing) {
            ForEach(0 ..< motion.visiblePosterCount(wallHeight: wallHeight), id: \.self) { index in
                WallPoster(url: posterUrls[(Int(start) + index) % posterUrls.count], width: posterWidth)
            }
        }
        .transaction(value: isAtLoopEnd) { $0.animation = nil }
        .geometryGroup()
        .offset(y: motion.offset(start: start, isAtLoopEnd: isAtLoopEnd))
        .animation(motion.animation, value: isAtLoopEnd)
        .onAppear { isAtLoopEnd = motion.isDrifting }
    }
}

private struct ColumnMotion: Hashable {
    let column: Int
    let posterCount: Int
    let posterStep: CGFloat
    let isDrifting: Bool

    var animation: Animation? {
        isDrifting ? .linear(duration: loopHeight / driftPointsPerSecond).repeatForever(autoreverses: false) : nil
    }

    func visiblePosterCount(wallHeight: CGFloat) -> Int {
        posterCount + Int((wallHeight / posterStep).rounded(.up)) + 1
    }

    func start(after elapsed: TimeInterval) -> CGFloat {
        guard posterStep > 0 else { return 0 }
        let drift = isDrifting ? CGFloat(elapsed) * driftPointsPerSecond / posterStep : 0
        let position = CGFloat(column) * columnShift + (movesUp ? drift : -drift)
        let remainder = position.truncatingRemainder(dividingBy: CGFloat(posterCount))
        return remainder < 0 ? remainder + CGFloat(posterCount) : remainder
    }

    func offset(start: CGFloat, isAtLoopEnd: Bool) -> CGFloat {
        let nearOffset = -start.truncatingRemainder(dividingBy: 1) * posterStep
        return isAtLoopEnd == movesUp ? nearOffset - loopHeight : nearOffset
    }

    private var movesUp: Bool {
        column.isMultiple(of: 2)
    }

    private var loopHeight: CGFloat {
        posterStep * CGFloat(posterCount)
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
private let columnShift: CGFloat = 1.3
private let driftPointsPerSecond: CGFloat = 12
private let tiltDegrees = -6.0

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
