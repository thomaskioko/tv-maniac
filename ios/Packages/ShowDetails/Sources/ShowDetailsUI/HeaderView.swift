import Components
import DesignSystem
import Models
import SwiftUI

public struct HeaderView: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let overview: String
    private let showMoreLabel: String
    private let showLessLabel: String
    private let backdropImageUrl: String?
    private let status: String?
    private let year: String
    private let language: String?
    private let communityRating: Double?
    private let communityVotes: Int64?
    private let seasonCount: Int
    private let seasonCountFormat: (_ count: Int) -> String
    private let votesCountFormat: (_ count: Int) -> String
    private let progress: CGFloat
    private let headerHeight: CGFloat

    public init(
        title: String,
        overview: String,
        showMoreLabel: String,
        showLessLabel: String,
        backdropImageUrl: String?,
        status: String?,
        year: String,
        language: String?,
        communityRating: Double?,
        communityVotes: Int64?,
        seasonCount: Int,
        seasonCountFormat: @escaping (_ count: Int) -> String,
        votesCountFormat: @escaping (_ count: Int) -> String,
        progress: CGFloat,
        headerHeight: CGFloat = 460
    ) {
        self.title = title
        self.overview = overview
        self.showMoreLabel = showMoreLabel
        self.showLessLabel = showLessLabel
        self.backdropImageUrl = backdropImageUrl
        self.status = status
        self.year = year
        self.language = language
        self.communityRating = communityRating
        self.communityVotes = communityVotes
        self.seasonCount = seasonCount
        self.seasonCountFormat = seasonCountFormat
        self.votesCountFormat = votesCountFormat
        self.progress = progress
        self.headerHeight = headerHeight
    }

    public var body: some View {
        ZStack(alignment: .bottom) {
            HeaderCoverArtWorkView(
                imageUrl: backdropImageUrl,
                posterHeight: headerHeight
            )
            .foregroundStyle(.ultraThinMaterial)
            .overlay(
                LinearGradient(
                    gradient: Gradient(colors: [
                        .clear,
                        .clear,
                        theme.colors.background.opacity(0.1),
                        theme.colors.background.opacity(0.3),
                        theme.colors.background.opacity(0.6),
                        theme.colors.background.opacity(0.9),
                        theme.colors.background,
                    ]),
                    startPoint: .top,
                    endPoint: .bottom
                )
            )
            .frame(height: headerHeight)

            VStack {
                Spacer()

                ShowHeaderInfoView(
                    title: title,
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
                .opacity(1 - progress)
                .padding(.bottom, theme.spacing.xxxSmall)
            }
            .frame(height: headerHeight)
        }
        .frame(height: headerHeight)
        .clipped()
    }
}

#Preview {
    VStack {
        HeaderView(
            title: "Arcane",
            overview: "Set in Utopian Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League of Legends champions and the power that will tear them apart.",
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            backdropImageUrl: "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg",
            status: "Continuing",
            year: "2024",
            language: "EN",
            communityRating: 4.8,
            communityVotes: 12500,
            seasonCount: 2,
            seasonCountFormat: { count in count == 1 ? "\(count) Season" : "\(count) Seasons" },
            votesCountFormat: { count in count == 1 ? "\(count) vote" : "\(count) votes" },
            progress: 0
        )

        Spacer()
    }
    .edgesIgnoringSafeArea(.top)
}
