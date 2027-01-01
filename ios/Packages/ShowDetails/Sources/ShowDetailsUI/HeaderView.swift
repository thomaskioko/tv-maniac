import Components
import DesignSystem
import Models
import SwiftUI

public struct HeaderView<Content: View>: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let overview: String
    private let showMoreLabel: String
    private let showLessLabel: String
    private let headerImageUrl: String?
    private let logoImageUrl: String?
    private let status: String?
    private let year: String
    private let language: String?
    private let communityRating: Double?
    private let communityVotes: Int64?
    private let seasonCount: Int
    private let seasonCountFormat: (_ count: Int) -> String
    private let votesCountFormat: (_ count: Int) -> String
    private let imageHeight: CGFloat
    private let content: Content

    public init(
        title: String,
        overview: String,
        showMoreLabel: String,
        showLessLabel: String,
        headerImageUrl: String?,
        logoImageUrl: String?,
        status: String?,
        year: String,
        language: String?,
        communityRating: Double?,
        communityVotes: Int64?,
        seasonCount: Int,
        seasonCountFormat: @escaping (_ count: Int) -> String,
        votesCountFormat: @escaping (_ count: Int) -> String,
        imageHeight: CGFloat,
        @ViewBuilder content: () -> Content = { EmptyView() }
    ) {
        self.title = title
        self.overview = overview
        self.showMoreLabel = showMoreLabel
        self.showLessLabel = showLessLabel
        self.headerImageUrl = headerImageUrl
        self.logoImageUrl = logoImageUrl
        self.status = status
        self.year = year
        self.language = language
        self.communityRating = communityRating
        self.communityVotes = communityVotes
        self.seasonCount = seasonCount
        self.seasonCountFormat = seasonCountFormat
        self.votesCountFormat = votesCountFormat
        self.imageHeight = imageHeight
        self.content = content()
    }

    public var body: some View {
        GlassHeaderView(imageUrl: headerImageUrl, height: imageHeight) {
            VStack(spacing: 0) {
                ShowLogoView(title: title, logoUrl: logoImageUrl)
                    .frame(height: imageHeight * GlassHeaderDefaults.logoBottom, alignment: .bottom)

                ShowHeaderInfoView(
                    overview: overview,
                    showMoreLabel: showMoreLabel,
                    showLessLabel: showLessLabel,
                    status: status,
                    year: year,
                    language: language,
                    communityRating: communityRating,
                    communityVotes: communityVotes,
                    seasonCount: seasonCount,
                    seasonCountFormat: seasonCountFormat,
                    votesCountFormat: votesCountFormat
                )

                content
            }
            .padding(.bottom, theme.spacing.medium)
        }
    }
}

#Preview("Logo") {
    HeaderViewPreview(logoImageUrl: "https://image.tmdb.org/t/p/w500/wheCC4cPW4dQ1fNZzBsZ5BBbsUJ.png")
}

#Preview("No logo") {
    HeaderViewPreview(logoImageUrl: nil)
}

private struct HeaderViewPreview: View {
    let logoImageUrl: String?

    var body: some View {
        ScrollView {
            HeaderView(
                title: "Arcane",
                overview: "Set in Utopian Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League of Legends champions and the power that will tear them apart.",
                showMoreLabel: "Show more",
                showLessLabel: "Show less",
                headerImageUrl: "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg",
                logoImageUrl: logoImageUrl,
                status: "Continuing",
                year: "2024",
                language: "EN",
                communityRating: 4.8,
                communityVotes: 12500,
                seasonCount: 2,
                seasonCountFormat: { count in count == 1 ? "\(count) Season" : "\(count) Seasons" },
                votesCountFormat: { count in count == 1 ? "\(count) vote" : "\(count) votes" },
                imageHeight: 526
            )
        }
        .ignoresSafeArea()
    }
}
