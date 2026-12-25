import Components
import DesignSystem
import Models
import SwiftUI

public struct CastListSheet: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private static let searchFieldID = "searchField"

    private let state: State
    private let tags: Tags
    private let onDismiss: () -> Void
    private let onQueryChanged: (String) -> Void
    private let onTabSelected: (SwiftCastTab) -> Void
    private let onPersonClicked: (Int64) -> Void

    @SwiftUI.State private var query: String
    @SwiftUI.State private var scrollPosition = ScrollPosition(edge: .top)
    @FocusState private var isSearchFocused: Bool

    public init(
        state: State,
        tags: Tags = Tags(),
        onDismiss: @escaping () -> Void = {},
        onQueryChanged: @escaping (String) -> Void = { _ in },
        onTabSelected: @escaping (SwiftCastTab) -> Void = { _ in },
        onPersonClicked: @escaping (Int64) -> Void = { _ in }
    ) {
        self.state = state
        self.tags = tags
        self.onDismiss = onDismiss
        self.onQueryChanged = onQueryChanged
        self.onTabSelected = onTabSelected
        self.onPersonClicked = onPersonClicked
        _query = .init(initialValue: state.query)
    }

    public var body: some View {
        VStack(alignment: .leading, spacing: theme.spacing.small) {
            if !dynamicTypeSize.isAccessibilitySize {
                controls
            }

            rows
        }
        .padding(.top, theme.spacing.large)
        .background(theme.colors.background)
        .screenTag(tags.sheet)
    }

    @ViewBuilder
    private var controls: some View {
        header

        if state.isShowingTabs {
            tabs
        }

        searchField
            .id(Self.searchFieldID)
    }

    private var header: some View {
        HStack(spacing: theme.spacing.xSmall) {
            VStack(alignment: .leading, spacing: 0) {
                Text(state.title)
                    .textStyle(theme.typography.titleLarge)
                    .foregroundStyle(theme.colors.onSurface)
                    .accessibilityAddTraits(.isHeader)

                if !state.showTitle.isEmpty {
                    Text(state.showTitle)
                        .textStyle(theme.typography.bodyMedium)
                        .foregroundStyle(theme.colors.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Button(action: onDismiss) {
                Image(systemName: "xmark")
                    .frame(minWidth: theme.spacing.xxLarge, minHeight: theme.spacing.xxLarge)
                    .contentShape(Rectangle())
            }
            .foregroundStyle(theme.colors.onSurface)
            .accessibilityLabel(state.closeLabel)
            .testTag(tags.closeButton)
        }
        .padding(.leading, theme.spacing.medium)
        .padding(.trailing, theme.spacing.xxSmall)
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
        tabChip(.cast, icon: "person.2.fill", label: state.castLabel)
        tabChip(.crew, icon: "video.fill", label: state.crewLabel)
    }

    private func tabChip(_ tab: SwiftCastTab, icon: String, label: String) -> some View {
        IconChip(icon: icon, label: label, isSelected: state.selectedTab == tab, action: { onTabSelected(tab) })
            .testTag(tags.tab(tab))
    }

    private var searchField: some View {
        HStack(spacing: theme.spacing.xSmall) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(theme.colors.onSurfaceVariant)
                .accessibilityHidden(true)
                .allowsHitTesting(false)

            TextField(state.searchHint, text: $query)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(theme.colors.onSurface)
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .submitLabel(.search)
                .focused($isSearchFocused)
                .testTag(tags.searchField)

            if !query.isEmpty {
                Button(action: { query = "" }) {
                    Image(systemName: "xmark.circle.fill")
                        .frame(minWidth: theme.spacing.xxLarge, minHeight: theme.spacing.xxLarge)
                        .contentShape(Rectangle())
                }
                .foregroundStyle(theme.colors.onSurfaceVariant)
                .accessibilityLabel(state.clearLabel)
            }
        }
        .padding(.leading, theme.spacing.small)
        .frame(minHeight: theme.spacing.xxLarge)
        .background {
            RoundedRectangle(cornerRadius: theme.shapes.medium)
                .fill(theme.colors.surfaceVariant)
                .onTapGesture { isSearchFocused = true }
        }
        .padding(.horizontal, theme.spacing.medium)
        .onChange(of: query) { _, text in onQueryChanged(text) }
    }

    private var rows: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: theme.spacing.small) {
                if dynamicTypeSize.isAccessibilitySize {
                    controls
                }

                LazyVStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                    if let emptyLabel = state.emptyLabel {
                        Text(emptyLabel)
                            .textStyle(theme.typography.bodyMedium)
                            .foregroundStyle(theme.colors.onSurfaceVariant)
                            .multilineTextAlignment(.center)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, theme.spacing.large)
                            .testTag(tags.emptyLabel)
                    }

                    switch state.selectedTab {
                    case .cast:
                        castRows
                    case .crew:
                        crewRows
                    }
                }
                .padding(.horizontal, theme.spacing.medium)
                .padding(.bottom, theme.spacing.xSmall)
            }
            .scrollTargetLayout()
        }
        .scrollPosition($scrollPosition)
        .scrollDismissesKeyboard(.immediately)
        .screenTag(tags.list)
        .onChange(of: state.query) {
            if dynamicTypeSize.isAccessibilitySize {
                scrollPosition.scrollTo(id: Self.searchFieldID, anchor: .top)
            } else {
                scrollPosition.scrollTo(edge: .top)
            }
        }
        .onChange(of: state.selectedTab) { scrollPosition.scrollTo(edge: .top) }
    }

    private var castRows: some View {
        ForEach(state.casts) { cast in
            CastRowView(
                profileUrl: cast.profileUrl,
                name: cast.name,
                details: [cast.characterName, cast.episodeCount ?? ""],
                action: { openPerson(cast.castId) }
            )
            .testTag(tags.row(cast.castId))
        }
    }

    private var crewRows: some View {
        ForEach(state.crew) { department in
            Text(department.title)
                .textStyle(theme.typography.titleSmall)
                .foregroundStyle(theme.colors.onSurface)
                .padding(.top, theme.spacing.xSmall)
                .accessibilityAddTraits(.isHeader)

            ForEach(department.members.map { (id: "\(department.id)_\($0.id)", member: $0) }, id: \.id) { row in
                CastRowView(profileUrl: row.member.profileUrl, name: row.member.name, details: [row.member.job]) {
                    openPerson(row.member.id)
                }
                .testTag(tags.row(row.member.id))
            }
        }
    }

    private func openPerson(_ id: Int64) {
        isSearchFocused = false
        onPersonClicked(id)
    }
}

public extension CastListSheet {
    struct State: Equatable {
        public let title: String
        public let showTitle: String
        public let closeLabel: String
        public let searchHint: String
        public let clearLabel: String
        public let castLabel: String
        public let crewLabel: String
        public let query: String
        public let selectedTab: SwiftCastTab
        public let isShowingTabs: Bool
        public let casts: [SwiftCast]
        public let crew: [SwiftCrewDepartment]
        public let emptyLabel: String?

        public init(
            title: String,
            showTitle: String,
            closeLabel: String,
            searchHint: String,
            clearLabel: String,
            castLabel: String,
            crewLabel: String,
            query: String = "",
            selectedTab: SwiftCastTab = .cast,
            isShowingTabs: Bool = false,
            casts: [SwiftCast] = [],
            crew: [SwiftCrewDepartment] = [],
            emptyLabel: String? = nil
        ) {
            self.title = title
            self.showTitle = showTitle
            self.closeLabel = closeLabel
            self.searchHint = searchHint
            self.clearLabel = clearLabel
            self.castLabel = castLabel
            self.crewLabel = crewLabel
            self.query = query
            self.selectedTab = selectedTab
            self.isShowingTabs = isShowingTabs
            self.casts = casts
            self.crew = crew
            self.emptyLabel = emptyLabel
        }
    }
}

public extension CastListSheet {
    struct Tags {
        public let sheet: String?
        public let closeButton: String?
        public let searchField: String?
        public let list: String?
        public let emptyLabel: String?
        public let tab: (SwiftCastTab) -> String?
        public let row: (Int64) -> String?

        public init(
            sheet: String? = nil,
            closeButton: String? = nil,
            searchField: String? = nil,
            list: String? = nil,
            emptyLabel: String? = nil,
            tab: @escaping (SwiftCastTab) -> String? = { _ in nil },
            row: @escaping (Int64) -> String? = { _ in nil }
        ) {
            self.sheet = sheet
            self.closeButton = closeButton
            self.searchField = searchField
            self.list = list
            self.emptyLabel = emptyLabel
            self.tab = tab
            self.row = row
        }
    }
}
