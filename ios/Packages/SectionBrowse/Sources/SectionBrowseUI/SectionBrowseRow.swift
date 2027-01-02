import Components
import DesignSystem
import SwiftUI

struct SectionBrowseRow: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.widthSizeClass) private var widthSizeClass

    let row: SectionBrowseScreen.Row
    let seeAllLabel: String
    let retryLabel: String
    let captionLabels: PosterCaptionLabels
    let tags: SectionBrowseScreen.Tags?
    let onShowClicked: (Int64) -> Void
    let onSeeAllClicked: () -> Void
    let onRetryClicked: () -> Void

    var body: some View {
        if row.isLoading || row.error != nil {
            VStack(alignment: .leading, spacing: 0) {
                ChevronTitle(
                    title: row.title,
                    chevronStyle: .withTitle(seeAllLabel),
                    moreTag: tags?.seeAll(row.id),
                    action: onSeeAllClicked
                )
                .padding(.vertical, theme.spacing.xSmall)

                if let error = row.error {
                    SectionBrowseLoadingCards()
                        .hidden()
                        .overlay {
                            InlineSectionError(
                                message: error,
                                retryLabel: retryLabel,
                                retryTestTag: tags?.rowRetry(row.id),
                                onRetry: onRetryClicked
                            )
                        }
                } else {
                    SectionBrowseLoadingCards()
                }
            }
            .padding(.bottom, theme.spacing.large)
        } else {
            HorizontalShowContentView(
                title: row.title,
                chevronStyle: .withTitle(seeAllLabel),
                cardStyle: .poster,
                items: row.shows,
                captionLabels: captionLabels,
                onClick: onShowClicked,
                onMoreClicked: onSeeAllClicked,
                cardTag: { showId in tags?.showCard(row.id, showId) ?? "" },
                moreTag: tags?.seeAll(row.id)
            )
        }
    }
}

struct SectionBrowseLoadingRow: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            ChevronTitle(title: " ")
                .overlay(alignment: .leading) {
                    ShimmerView()
                        .frame(width: DimensionConstants.titleWidth)
                        .padding(.leading, theme.spacing.medium)
                }
                .padding(.vertical, theme.spacing.xSmall)
            SectionBrowseLoadingCards()
        }
        .padding(.bottom, theme.spacing.large)
        .accessibilityHidden(true)
    }
}

private struct SectionBrowseLoadingCards: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.widthSizeClass) private var widthSizeClass

    var body: some View {
        let width = ImageType.poster.width(widthSizeClass)

        ScrollView(.horizontal, showsIndicators: false) {
            HStack(alignment: .top, spacing: theme.spacing.small) {
                ForEach(0 ..< DimensionConstants.cards, id: \.self) { _ in
                    PosterCaptionView(title: "", posterUrl: nil, posterWidth: width)
                        .hidden()
                        .overlay(alignment: .top) {
                            ShimmerView(cornerRadius: theme.shapes.medium)
                                .aspectRatio(ImageType.poster.aspect, contentMode: .fit)
                        }
                }
            }
            .padding(.leading, theme.spacing.medium)
        }
        .scrollDisabled(true)
        .accessibilityHidden(true)
    }
}

private enum DimensionConstants {
    static let cards = 8
    static let titleWidth: CGFloat = 120
}

#Preview("Loading") {
    SectionBrowseLoadingRow()
        .appPreview()
}

#Preview("Error") {
    SectionBrowseRow(
        row: .init(id: "all", title: "All", shows: [], error: "Couldn't load shows."),
        seeAllLabel: "See All",
        retryLabel: "Retry",
        captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library"),
        tags: nil,
        onShowClicked: { _ in },
        onSeeAllClicked: {},
        onRetryClicked: {}
    )
    .appPreview()
}
