import Components
import DesignSystem
import Models
import SwiftUI

public struct ProgressScreen<UpNextContent: View, UpcomingContent: View, CalendarContent: View>: View {
    public struct State: Equatable {
        public let title: String
        public let isLoading: Bool
        public let selectedPage: Int
        public let upNextTabTitle: String
        public let upcomingTabTitle: String
        public let calendarTabTitle: String

        public init(
            title: String,
            isLoading: Bool,
            selectedPage: Int,
            upNextTabTitle: String,
            upcomingTabTitle: String,
            calendarTabTitle: String
        ) {
            self.title = title
            self.isLoading = isLoading
            self.selectedPage = selectedPage
            self.upNextTabTitle = upNextTabTitle
            self.upcomingTabTitle = upcomingTabTitle
            self.calendarTabTitle = calendarTabTitle
        }
    }

    @Environment(\.appTheme) private var theme

    private let state: State
    private let upNextTabTag: String?
    private let upcomingTabTag: String?
    private let calendarTabTag: String?
    private let onPageChanged: (Int) -> Void
    @ViewBuilder private let upNextContent: () -> UpNextContent
    @ViewBuilder private let upcomingContent: () -> UpcomingContent
    @ViewBuilder private let calendarContent: () -> CalendarContent

    public init(
        state: State,
        upNextTabTag: String? = nil,
        upcomingTabTag: String? = nil,
        calendarTabTag: String? = nil,
        onPageChanged: @escaping (Int) -> Void,
        @ViewBuilder upNextContent: @escaping () -> UpNextContent,
        @ViewBuilder upcomingContent: @escaping () -> UpcomingContent,
        @ViewBuilder calendarContent: @escaping () -> CalendarContent
    ) {
        self.state = state
        self.upNextTabTag = upNextTabTag
        self.upcomingTabTag = upcomingTabTag
        self.calendarTabTag = calendarTabTag
        self.onPageChanged = onPageChanged
        self.upNextContent = upNextContent
        self.upcomingContent = upcomingContent
        self.calendarContent = calendarContent
    }

    public var body: some View {
        VStack(spacing: 0) {
            pagePicker

            TabView(selection: Binding(
                get: { state.selectedPage },
                set: { onPageChanged($0) }
            )) {
                upNextContent()
                    .tag(0)

                upcomingContent()
                    .tag(1)

                calendarContent()
                    .tag(2)
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
        }
        .appScreen()
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .principal) {
                titleView
            }
        }
    }

    private var titleView: some View {
        HStack(spacing: theme.spacing.xSmall) {
            Text(state.title)
                .textStyle(theme.typography.titleMedium)
                .lineLimit(1)
                .foregroundStyle(.appOnSurface)

            if state.isLoading {
                ProgressView()
                    .progressViewStyle(CircularProgressViewStyle(tint: theme.colors.accent))
                    .scaleEffect(0.7)
            }
        }
    }

    private var pagePicker: some View {
        Picker("", selection: Binding(
            get: { state.selectedPage },
            set: { onPageChanged($0) }
        )) {
            Text(state.upNextTabTitle).tag(0)
                .testTag(upNextTabTag)
            Text(state.upcomingTabTitle).tag(1)
                .testTag(upcomingTabTag)
            Text(state.calendarTabTitle).tag(2)
                .testTag(calendarTabTag)
        }
        .pickerStyle(.segmented)
        .padding(.horizontal)
        .padding(.vertical, theme.spacing.xSmall)
    }
}

#Preview("Up Next Selected") {
    NavigationStack {
        ProgressScreen(
            state: ProgressScreen.State(
                title: "Up Next",
                isLoading: false,
                selectedPage: 0,
                upNextTabTitle: "Up Next",
                upcomingTabTitle: "Upcoming",
                calendarTabTitle: "Calendar"
            ),
            onPageChanged: { _ in },
            upNextContent: {
                Text("Up Next Content")
            },
            upcomingContent: {
                Text("Upcoming Content")
            },
            calendarContent: {
                Text("Calendar Content")
            }
        )
    }
    .appPreview()
}

#Preview("Loading") {
    NavigationStack {
        ProgressScreen(
            state: ProgressScreen.State(
                title: "Up Next",
                isLoading: true,
                selectedPage: 0,
                upNextTabTitle: "Up Next",
                upcomingTabTitle: "Upcoming",
                calendarTabTitle: "Calendar"
            ),
            onPageChanged: { _ in },
            upNextContent: {
                Text("Up Next Content")
            },
            upcomingContent: {
                Text("Upcoming Content")
            },
            calendarContent: {
                Text("Calendar Content")
            }
        )
    }
    .appPreview()
}
