import Components
import DesignSystem
import Models
import SwiftUI

public struct ShowHeaderInfoView: View {
    @Environment(\.appTheme) private var theme

    private let overview: String
    private let showMoreLabel: String
    private let showLessLabel: String
    private let status: String?
    private let year: String
    private let language: String?
    private let communityRating: Double?
    private let communityVotes: Int64?
    private let seasonCount: Int
    private let seasonCountFormat: (_ count: Int) -> String
    private let votesCountFormat: (_ count: Int) -> String

    public init(
        overview: String,
        showMoreLabel: String,
        showLessLabel: String,
        status: String?,
        year: String,
        language: String?,
        communityRating: Double?,
        communityVotes: Int64?,
        seasonCount: Int,
        seasonCountFormat: @escaping (_ count: Int) -> String,
        votesCountFormat: @escaping (_ count: Int) -> String
    ) {
        self.overview = overview
        self.showMoreLabel = showMoreLabel
        self.showLessLabel = showLessLabel
        self.status = status
        self.year = year
        self.language = language
        self.communityRating = communityRating
        self.communityVotes = communityVotes
        self.seasonCount = seasonCount
        self.seasonCountFormat = seasonCountFormat
        self.votesCountFormat = votesCountFormat
    }

    public var body: some View {
        VStack(spacing: 0) {
            showDetailMetadata
                .padding(.horizontal, theme.spacing.medium)
                .padding(.vertical, theme.spacing.xSmall)

            OverviewBoxView(
                overview: overview,
                showMoreLabel: showMoreLabel,
                showLessLabel: showLessLabel
            )
            .padding(.horizontal, theme.spacing.medium)
            .padding(.bottom, theme.spacing.small)
        }
    }

    private var showDetailMetadata: some View {
        ViewThatFits(in: .horizontal) {
            HStack(alignment: .center) {
                detailsRow

                if communityRating != nil, !details.isEmpty {
                    dot
                }

                rating
            }

            VStack(spacing: theme.spacing.xxSmall) {
                HStack(alignment: .center) {
                    detailsRow
                }

                rating
            }

            VStack(spacing: theme.spacing.xxSmall) {
                ForEach(details, id: \.self) { detail in
                    label(for: detail)
                }

                rating
            }
        }
        .lineLimit(1)
        .frame(maxWidth: .infinity, alignment: .center)
    }

    private var details: [Detail] {
        [
            status.map { Detail.status($0) },
            .year(year),
            seasonCount > 0 ? .seasons(seasonCountFormat(seasonCount)) : nil,
            language.map { Detail.language($0) },
        ]
        .compactMap { $0 }
        .filter { !$0.text.isEmpty }
    }

    private var detailsRow: some View {
        ForEach(details, id: \.self) { detail in
            if detail != details.first {
                dot
            }

            label(for: detail)
        }
    }

    private var dot: some View {
        Text("•")
            .textStyle(theme.typography.labelSmall)
            .foregroundStyle(.appAccent)
    }

    @ViewBuilder
    private func label(for detail: Detail) -> some View {
        switch detail {
        case let .status(text):
            BorderTextView(
                text: text,
                colorOpacity: 0.12,
                borderOpacity: 0.12,
                weight: .bold
            )
        case let .year(text), let .language(text):
            Text(text)
                .textStyle(theme.typography.bodyMedium)
                .layoutPriority(1)
        case let .seasons(text):
            Text(text)
                .textStyle(theme.typography.bodyMedium)
        }
    }

    @ViewBuilder
    private var rating: some View {
        if let communityRating {
            HStack(alignment: .center) {
                Image(systemName: "star.fill")
                    .resizable()
                    .frame(width: 14, height: 14)
                    .foregroundStyle(.appAccent)

                Text(communityRating.formatted(.number.precision(.fractionLength(1))))
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appAccent)
                    .accessibilityLabel(communityRatingAccessibilityLabel(communityRating))
                    .layoutPriority(1)
            }
        }
    }

    private enum Detail: Hashable {
        case status(String)
        case year(String)
        case seasons(String)
        case language(String)

        var text: String {
            switch self {
            case let .status(text), let .year(text), let .seasons(text), let .language(text): text
            }
        }
    }

    private func communityRatingAccessibilityLabel(_ communityRating: Double) -> String {
        guard let communityVotes else {
            return communityRating.formatted(.number.precision(.fractionLength(1)))
        }
        return "\(communityRating.formatted(.number.precision(.fractionLength(1)))) (\(votesCountFormat(Int(communityVotes))))"
    }
}

#Preview("Community rating") {
    VStack {
        ShowHeaderInfoView(
            overview: "Set in Utopian Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League of Legends champions and the power that will tear them apart.",
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            status: "Ended",
            year: "2024",
            language: "EN",
            communityRating: 4.8,
            communityVotes: 12500,
            seasonCount: 2,
            seasonCountFormat: { count in count == 1 ? "\(count) Season" : "\(count) Seasons" },
            votesCountFormat: { count in count == 1 ? "\(count) vote" : "\(count) votes" }
        )
    }
    .appPreview()
}

#Preview("No community rating") {
    VStack {
        ShowHeaderInfoView(
            overview: "Set in Utopian Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League of Legends champions and the power that will tear them apart.",
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            status: "Ended",
            year: "2024",
            language: "EN",
            communityRating: nil,
            communityVotes: nil,
            seasonCount: 2,
            seasonCountFormat: { count in count == 1 ? "\(count) Season" : "\(count) Seasons" },
            votesCountFormat: { count in count == 1 ? "\(count) vote" : "\(count) votes" }
        )
    }
    .appPreview()
}
