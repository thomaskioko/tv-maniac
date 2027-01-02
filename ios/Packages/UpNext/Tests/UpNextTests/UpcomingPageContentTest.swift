import DesignSystem
import SnapshotTestingLib
import SwiftUI
import UpNext
import XCTest

class UpcomingPageContentTest: SnapshotTestCase {
    func test_UpcomingPage_Loaded() {
        page(groups: groups)
            .assertSnapshot(layout: .defaultDevice, testName: "UpcomingPage_Loaded")
    }

    func test_UpcomingPage_GermanLargeTextTomorrow() {
        page(groups: [germanGroups[0]])
            .environment(\.dynamicTypeSize, .accessibility3)
            .assertSnapshot(layout: .smallPhone, testName: "UpcomingPage_GermanLargeTextTomorrow")
    }

    func test_UpcomingPage_GermanLargeTextDaysLeft() {
        page(groups: [germanGroups[1]])
            .environment(\.dynamicTypeSize, .accessibility3)
            .assertSnapshot(layout: .smallPhone, testName: "UpcomingPage_GermanLargeTextDaysLeft")
    }

    func test_UpcomingPage_Empty() {
        page(groups: [])
            .assertSnapshot(layout: .defaultDevice, testName: "UpcomingPage_Empty")
    }

    func test_UpcomingPage_Loading() {
        page(groups: [], isLoading: true)
            .assertSnapshot(layout: .defaultDevice, testName: "UpcomingPage_Loading")
    }

    private func page(groups: [SwiftUpcomingGroup], isLoading: Bool = false) -> some View {
        UpcomingPageContent(
            groups: groups,
            isLoading: isLoading,
            emptyText: "No upcoming episodes",
            onShowClick: { _ in }
        )
        .appPreview()
    }

    private let groups: [SwiftUpcomingGroup] = [
        .init(
            title: "This Week",
            shows: [
                show(id: 1, name: "Severance", episode: "S03E01 · Sat, Jan 2 · 21:00", text: "Today"),
                show(id: 2, name: "The Last of Us", episode: "S03E02 · Sun, Jan 3", text: "Tomorrow"),
            ]
        ),
        .init(
            title: "January",
            shows: [
                show(id: 3, name: "3 Body Problem", episode: "S02E01 - E06 · Thu, Jan 14 · 09:00", number: "12", text: "days"),
                show(
                    id: 4,
                    name: "The Lord of the Rings: The Rings of Power",
                    episode: "S03E01 · Fri, Jan 22",
                    number: "20",
                    text: "days"
                ),
            ]
        ),
        .init(
            title: "January 2028",
            shows: [show(id: 5, name: "Andor", episode: "S03E01 · Mon, Jan 3", number: "366", text: "days")]
        ),
    ]

    private let germanGroups: [SwiftUpcomingGroup] = [
        .init(title: "Diese Woche", shows: [show(id: 1, name: "Severance", episode: "S03E01 · So., 3. Jan. · 21:00", text: "Morgen")]),
        .init(
            title: "Januar",
            shows: [show(id: 2, name: "3 Body Problem", episode: "S02E01 - E06 · Do., 14. Jan. · 09:00", number: "12", text: "Tage")]
        ),
    ]

    private static func show(id: Int64, name: String, episode: String, number: String? = nil, text: String) -> SwiftUpcomingShow {
        SwiftUpcomingShow(
            showId: id,
            showName: name,
            posterUrl: nil,
            episodeText: episode,
            daysNumber: number,
            daysText: text,
            contentDescription: name
        )
    }
}
