import DesignSystem
import SwiftUI

public struct PosterCaptionLabels {
    private let scoreFormat: (_ score: String) -> String
    private let dateFormat: (_ date: String) -> String
    private let inLibrary: String

    public init(
        scoreFormat: @escaping (_ score: String) -> String,
        dateFormat: @escaping (_ date: String) -> String = { $0 },
        inLibrary: String
    ) {
        self.scoreFormat = scoreFormat
        self.dateFormat = dateFormat
        self.inLibrary = inLibrary
    }

    func spokenText(title: String, score: Double?, date: String?, isInLibrary: Bool) -> String {
        [
            title,
            date.map(dateFormat) ?? score.map { scoreFormat($0.scoreText) },
            isInLibrary ? inLibrary : nil,
        ]
        .compactMap { $0 }
        .joined(separator: ", ")
    }
}

public struct PosterCaptionView: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let posterUrl: String?
    private let score: Double?
    private let date: String?
    private let isInLibrary: Bool
    private let libraryImageOverlay: String
    private let posterWidth: CGFloat

    public init(
        title: String,
        posterUrl: String?,
        score: Double? = nil,
        date: String? = nil,
        isInLibrary: Bool = false,
        libraryImageOverlay: String = "square.stack.fill",
        posterWidth: CGFloat
    ) {
        self.title = title
        self.posterUrl = posterUrl
        self.score = score
        self.date = date
        self.isInLibrary = isInLibrary
        self.libraryImageOverlay = libraryImageOverlay
        self.posterWidth = posterWidth
    }

    public var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            PosterItemView(
                title: nil,
                posterUrl: posterUrl,
                libraryImageOverlay: libraryImageOverlay,
                isInLibrary: isInLibrary,
                posterWidth: posterWidth,
                aspectRatio: ImageType.poster.aspect
            )

            ZStack(alignment: .topLeading) {
                Text(verbatim: " \n \n ")
                    .hidden()
                    .padding(.top, theme.spacing.xxSmall)
                VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                    Text(title)
                        .foregroundStyle(theme.colors.onSurface)
                        .lineLimit(DimensionConstants.titleLines)
                        .multilineTextAlignment(.leading)
                    caption
                        .foregroundStyle(theme.colors.onSurfaceVariant.opacity(DimensionConstants.mutedAlpha))
                        .lineLimit(1)
                }
            }
            .textStyle(theme.typography.bodySmall)
            .fixedSize(horizontal: false, vertical: true)
            .padding(.top, theme.spacing.xSmall)
        }
        .frame(width: posterWidth, alignment: .leading)
    }

    @ViewBuilder
    private var caption: some View {
        if let date {
            Text(date)
        } else if let score {
            HStack(spacing: theme.spacing.xxSmall) {
                Image(systemName: "star.fill")
                Text(score.scoreText)
            }
        }
    }
}

private extension Double {
    var scoreText: String {
        formatted(.number.precision(.fractionLength(1)))
    }
}

private enum DimensionConstants {
    static let titleLines = 2
    static let mutedAlpha: Double = 0.85
}

#Preview {
    let width = ImageType.poster.width(.compact)
    HStack(alignment: .top) {
        PosterCaptionView(title: "Loki", posterUrl: nil, score: 8.2, posterWidth: width)
        PosterCaptionView(title: "Star Wars: Maul - Shadow Lord", posterUrl: nil, score: 7.5, isInLibrary: true, posterWidth: width)
        PosterCaptionView(title: "No Score", posterUrl: nil, posterWidth: width)
    }
    .appPreview()
}
