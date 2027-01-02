import Components
import DesignSystem
import Models
import Progress
import SnapshotTestingLib
import SwiftUI
import XCTest

class ProgressScreenTest: SnapshotTestCase {
    func test_ProgressScreen_UpNextSelected() {
        let view = makeScreen(selectedPage: 0, isLoading: false)
        view.assertSnapshot(layout: .defaultDevice, testName: "ProgressScreen_UpNextSelected")
    }

    func test_ProgressScreen_UpcomingSelected() {
        let view = makeScreen(selectedPage: 1, isLoading: false)
        view.assertSnapshot(layout: .defaultDevice, testName: "ProgressScreen_UpcomingSelected")
    }

    func test_ProgressScreen_CalendarSelected() {
        let view = makeScreen(selectedPage: 2, isLoading: false)
        view.assertSnapshot(layout: .defaultDevice, testName: "ProgressScreen_CalendarSelected")
    }

    func test_ProgressScreen_Loading() {
        let view = makeScreen(selectedPage: 0, isLoading: true)
        view.assertSnapshot(layout: .defaultDevice, testName: "ProgressScreen_Loading")
    }

    private func makeScreen(
        selectedPage: Int,
        isLoading: Bool
    ) -> some View {
        NavigationStack {
            ProgressScreen(
                state: .init(
                    title: "Up Next",
                    isLoading: isLoading,
                    selectedPage: selectedPage,
                    upNextTabTitle: "Up Next",
                    upcomingTabTitle: "Upcoming",
                    calendarTabTitle: "Calendar"
                ),
                onPageChanged: { _ in },
                upNextContent: {
                    Text("Up Next Content")
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                },
                upcomingContent: {
                    Text("Upcoming Content")
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                },
                calendarContent: {
                    Text("Calendar Content")
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            )
        }
        .appPreview()
    }
}
