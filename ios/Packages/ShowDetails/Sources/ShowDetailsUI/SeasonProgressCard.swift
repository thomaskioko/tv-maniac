import Components
import DesignSystem
import Models
import SwiftUI

public struct SeasonProgressCard: View {
    @Environment(\.appTheme) private var theme

    private let season: SwiftSeason
    private let isSelected: Bool
    private let testTag: String?
    private let onClick: () -> Void

    public init(
        season: SwiftSeason,
        isSelected: Bool,
        testTag: String? = nil,
        onClick: @escaping () -> Void
    ) {
        self.season = season
        self.isSelected = isSelected
        self.testTag = testTag
        self.onClick = onClick
    }

    public var body: some View {
        ChipView(
            label: season.name,
            isSelected: isSelected,
            action: onClick
        )
        .testTag(testTag)
    }
}

#Preview {
    VStack(spacing: TvManiacSpacingScheme.default.medium) {
        SeasonProgressCard(
            season: SwiftSeason(
                tvShowId: 1,
                seasonId: 1,
                seasonNumber: 1,
                name: "Season 1",
                watchedCount: 4,
                totalCount: 6,
                progressPercentage: 0.67
            ),
            isSelected: false,
            onClick: {}
        )

        SeasonProgressCard(
            season: SwiftSeason(
                tvShowId: 1,
                seasonId: 2,
                seasonNumber: 2,
                name: "Season 2",
                watchedCount: 6,
                totalCount: 6,
                progressPercentage: 1.0
            ),
            isSelected: true,
            onClick: {}
        )
    }
    .padding()
    .appPreview(DarkTheme())
}
