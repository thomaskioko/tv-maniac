import DesignSystem
import SwiftUI

public struct OverviewBoxView: View {
    @Environment(\.appTheme) private var theme
    @State private var showFullText: Bool
    @State private var isTruncated: Bool

    private let overview: String?
    private let showMoreLabel: String
    private let showLessLabel: String
    private let lineLimit: Int

    public init(
        overview: String?,
        showMoreLabel: String,
        showLessLabel: String,
        lineLimit: Int = 4,
        showFullText: Bool = false,
        isTruncated: Bool = false
    ) {
        self.overview = overview
        self.showMoreLabel = showMoreLabel
        self.showLessLabel = showLessLabel
        self.lineLimit = lineLimit
        _showFullText = State(initialValue: showFullText)
        _isTruncated = State(initialValue: isTruncated)
    }

    public var body: some View {
        if let overview, !overview.isEmpty {
            VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                Text(overview)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurface)
                    .lineLimit(showFullText ? nil : lineLimit)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(
                        Text(overview)
                            .lineLimit(lineLimit)
                            .textStyle(theme.typography.bodyMedium)
                            .background(GeometryReader { displayedGeometry in
                                ZStack {
                                    Text(overview)
                                        .textStyle(theme.typography.bodyMedium)
                                        .background(GeometryReader { fullGeometry in
                                            Color.clear.onChange(of: fullGeometry.size.height > displayedGeometry.size.height, initial: true) {
                                                isTruncated = fullGeometry.size.height > displayedGeometry.size.height
                                            }
                                        })
                                }
                                .frame(height: .greatestFiniteMagnitude)
                            })
                            .hidden()
                    )

                if isTruncated {
                    HStack {
                        Spacer()

                        Button(
                            action: {
                                withAnimation { showFullText.toggle() }
                            }
                        ) {
                            Text(showFullText ? showLessLabel : showMoreLabel)
                                .textCase(.uppercase)
                                .textStyle(theme.typography.labelMedium)
                                .foregroundStyle(.appAccent)
                        }
                    }
                }
            }
        }
    }
}

struct CustomContainer<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        content
            .background(Color(.clear))
    }
}

#Preview {
    VStack(spacing: TvManiacSpacingScheme.default.large) {
        // Long Text
        OverviewBoxView(
            overview: "Set in the utopian region of Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League champions-and the power that will tear them apart.",
            showMoreLabel: "Show more",
            showLessLabel: "Show less"
        )

        // Short Text
        OverviewBoxView(
            overview: "Set in the utopian region of Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League.",
            showMoreLabel: "Show more",
            showLessLabel: "Show less"
        )
    }
    .padding()
}
