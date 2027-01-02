import Components
import DesignSystem
import SwiftUI
import XCTest

@MainActor
final class ProgressEpisodeRowWatchedRowTest: XCTestCase {
    private let points = [
        CGPoint(x: 60, y: 70),
        CGPoint(x: 200, y: 70),
    ]

    func test_shouldOpenNoMenuGivenTheRowIsGreen() {
        let row = RowModel()
        let window = show(row)
        defer { window.isHidden = true }
        for point in points {
            XCTAssertTrue(waits { window.opensMenu(at: point) }, "The row opened no menu at \(point).")
        }

        row.watchedLabel = "Watched S06E01 · Circle of Life"
        for point in points {
            XCTAssertTrue(waits { !window.opensMenu(at: point) }, "The green row opened its menu at \(point).")
        }

        row.watchedLabel = nil
        for point in points {
            XCTAssertTrue(waits { window.opensMenu(at: point) }, "The next row opened no menu at \(point).")
        }
    }

    private func show(_ row: RowModel) -> UIWindow {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 400, height: 140))
        window.rootViewController = UIHostingController(rootView: RowHost(row: row).ignoresSafeArea())
        window.makeKeyAndVisible()
        window.layoutIfNeeded()
        return window
    }

    private func waits(until condition: () -> Bool) -> Bool {
        let deadline = Date(timeIntervalSinceNow: 5)
        repeat {
            RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.01))
            if condition() {
                return true
            }
        } while Date() < deadline
        return false
    }
}

private final class RowModel: ObservableObject {
    @Published var watchedLabel: String?
}

private struct RowHost: View {
    @ObservedObject var row: RowModel

    var body: some View {
        ProgressEpisodeRow(
            showName: "The Lion King",
            episodeNumber: "S06E01",
            remainingEpisodes: 7,
            runtime: "45m",
            episodeTitle: "Circle of Life",
            imageUrl: nil,
            watchedCount: 3,
            totalCount: 10,
            showProgressBar: true,
            timeLeft: nil,
            newSeasonLabel: nil,
            contentDescription: "",
            markWatchedLabel: "",
            markWatchedLongPressLabel: "",
            watchedLabel: row.watchedLabel,
            menuItems: [EpisodeRowMenuItem(id: "OpenShow", label: "Open show")],
            onClick: {},
            onShowTitleClick: {},
            onMarkWatched: {}
        )
    }
}

private extension UIView {
    func opensMenu(at point: CGPoint) -> Bool {
        var view = hitTest(point, with: nil)
        while let current = view {
            for case let interaction as UIContextMenuInteraction in current.interactions {
                let location = current.convert(point, from: self)
                if interaction.delegate?.contextMenuInteraction(interaction, configurationForMenuAtLocation: location) != nil {
                    return true
                }
            }
            view = current.superview
        }
        return false
    }
}
