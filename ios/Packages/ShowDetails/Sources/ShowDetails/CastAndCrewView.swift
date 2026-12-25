import Components
import DesignSystem
import Models
import SwiftUI
import TvManiacKit

public struct CastAndCrewView: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let castLabel: String
    private let crewLabel: String
    private let listStyleLabel: String
    private let seeAllLabel: String
    private let casts: [SwiftCast]
    private let crew: [SwiftCrewDepartment]
    private let selectedTab: SwiftCastTab
    private let isListStyle: Bool
    private let onTabSelected: (SwiftCastTab) -> Void
    private let onListStyleToggled: () -> Void
    private let onSeeAllClicked: () -> Void

    public init(
        title: String,
        castLabel: String,
        crewLabel: String,
        listStyleLabel: String,
        seeAllLabel: String,
        casts: [SwiftCast],
        crew: [SwiftCrewDepartment],
        selectedTab: SwiftCastTab = .cast,
        isListStyle: Bool = false,
        onTabSelected: @escaping (SwiftCastTab) -> Void = { _ in },
        onListStyleToggled: @escaping () -> Void = {},
        onSeeAllClicked: @escaping () -> Void = {}
    ) {
        self.title = title
        self.castLabel = castLabel
        self.crewLabel = crewLabel
        self.listStyleLabel = listStyleLabel
        self.seeAllLabel = seeAllLabel
        self.casts = casts
        self.crew = crew
        self.selectedTab = selectedTab
        self.isListStyle = isListStyle
        self.onTabSelected = onTabSelected
        self.onListStyleToggled = onListStyleToggled
        self.onSeeAllClicked = onSeeAllClicked
    }

    private var shownTab: SwiftCastTab {
        if crew.isEmpty {
            return .cast
        }
        if casts.isEmpty {
            return .crew
        }
        return selectedTab
    }

    public var body: some View {
        if !casts.isEmpty || !crew.isEmpty {
            VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                header

                if !casts.isEmpty, !crew.isEmpty {
                    tabs
                }

                if shownTab == .crew {
                    crewList
                } else if isListStyle {
                    castList
                } else {
                    CastListView(casts: casts)
                }
            }
            .screenTag(ShowDetailsTestTags.shared.CAST_LIST_TEST_TAG)
        }
    }

    private var header: some View {
        ViewThatFits(in: .horizontal) {
            HStack {
                headerTitle
                Spacer()
                headerButtons
            }

            VStack(alignment: .leading, spacing: 0) {
                headerTitle
                headerButtons
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
        }
        .frame(minHeight: theme.spacing.xxLarge)
        .padding(.leading, theme.spacing.medium)
        .padding(.trailing, theme.spacing.xxSmall)
    }

    private var headerTitle: some View {
        Text(title)
            .textStyle(theme.typography.titleMedium)
            .accessibilityAddTraits(.isHeader)
    }

    private var headerButtons: some View {
        HStack(spacing: 0) {
            Button(action: onSeeAllClicked) {
                Text(seeAllLabel)
                    .textStyle(theme.typography.labelLarge)
                    .padding(.horizontal, theme.spacing.xSmall)
                    .frame(minWidth: theme.spacing.xxLarge, minHeight: theme.spacing.xxLarge)
                    .contentShape(Rectangle())
            }
            .foregroundStyle(theme.colors.secondary)
            .testTag(ShowDetailsTestTags.shared.CAST_SEE_ALL_BUTTON_TEST_TAG)

            if shownTab == .cast {
                Button(action: onListStyleToggled) {
                    Image(systemName: isListStyle ? "rectangle.grid.2x2" : "list.bullet")
                        .frame(minWidth: theme.spacing.xxLarge, minHeight: theme.spacing.xxLarge)
                        .contentShape(Rectangle())
                }
                .foregroundStyle(theme.colors.onSurface)
                .accessibilityLabel(listStyleLabel)
                .testTag(ShowDetailsTestTags.shared.CAST_LIST_STYLE_BUTTON_TEST_TAG)
            }
        }
    }

    private var tabs: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: theme.spacing.xSmall) {
                tabChips
            }

            VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                tabChips
            }
        }
        .padding(.horizontal, theme.spacing.medium)
    }

    @ViewBuilder
    private var tabChips: some View {
        tabChip(.cast, label: castLabel, testTag: ShowDetailsTestTags.shared.CAST_TAB_CHIP_TEST_TAG)
        tabChip(.crew, label: crewLabel, testTag: ShowDetailsTestTags.shared.CREW_TAB_CHIP_TEST_TAG)
    }

    private func tabChip(_ tab: SwiftCastTab, label: String, testTag: String) -> some View {
        ChipView(label: label, isSelected: shownTab == tab, action: { onTabSelected(tab) })
            .accessibilityAddTraits(shownTab == tab ? .isSelected : [])
            .testTag(testTag)
    }

    private var castList: some View {
        VStack(spacing: theme.spacing.xxSmall) {
            ForEach(casts) { cast in
                CastRowView(
                    profileUrl: cast.profileUrl,
                    name: cast.name,
                    details: [cast.characterName, cast.episodeCount ?? ""]
                )
            }
        }
        .padding(.horizontal, theme.spacing.medium)
    }

    private var crewList: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            ForEach(crew) { department in
                Text(department.title)
                    .textStyle(theme.typography.titleSmall)
                    .foregroundStyle(theme.colors.onSurface)
                    .padding(.top, theme.spacing.xSmall)
                    .accessibilityAddTraits(.isHeader)

                ForEach(department.members) { member in
                    CastRowView(profileUrl: member.profileUrl, name: member.name, details: [member.job])
                }
            }
        }
        .padding(.horizontal, theme.spacing.medium)
    }
}

private let previewCasts: [SwiftCast] = [
    .init(castId: 1, name: "Tom Hiddleston", characterName: "Loki", profileUrl: nil, episodeCount: "12 Episodes"),
    .init(castId: 2, name: "Sophia Di Martino", characterName: "Sylvie", profileUrl: nil, episodeCount: nil),
]

private let previewCrew: [SwiftCrewDepartment] = [
    .init(title: "Directing", members: [.init(id: 3, name: "Kate Herron", profileUrl: nil, job: "Director")]),
    .init(title: "Writing", members: [.init(id: 4, name: "Michael Waldron", profileUrl: nil, job: "Writer")]),
]

private func previewSection(selectedTab: SwiftCastTab = .cast, isListStyle: Bool = false) -> some View {
    CastAndCrewView(
        title: "Cast & crew",
        castLabel: "Cast",
        crewLabel: "Crew",
        listStyleLabel: "Toggle list style",
        seeAllLabel: "See all",
        casts: previewCasts,
        crew: previewCrew,
        selectedTab: selectedTab,
        isListStyle: isListStyle
    )
    .appPreview()
}

#Preview("Cards") {
    previewSection()
}

#Preview("List") {
    previewSection(isListStyle: true)
}

#Preview("Crew") {
    previewSection(selectedTab: .crew)
}
