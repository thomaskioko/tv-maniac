@testable import Components
import SwiftUI
import XCTest

class WatchedRowOverlayTest: XCTestCase {
    func test_WatchedRowOverlay_FadesForThreeHundredMilliseconds() {
        XCTAssertEqual(WatchedRowOverlay.fade(reduceMotion: false), .easeInOut(duration: 0.3))
    }

    func test_WatchedRowOverlay_HasNoFadeWithReducedMotion() {
        XCTAssertNil(WatchedRowOverlay.fade(reduceMotion: true))
    }

    @MainActor
    func test_WatchedRowOverlay_FadesInAndOutInAPagedTabView() {
        let model = PagedRowModel()
        let window = window(showing: model)
        defer { window.isHidden = true }

        model.label = "Watched S06E01 · Circle of Life"
        XCTAssertTrue(waits { window.layer.isPartlyTransparent }, "The green row did not fade in")
        XCTAssertTrue(waits { !window.layer.isPartlyTransparent })

        model.label = nil
        XCTAssertTrue(waits { window.layer.isPartlyTransparent }, "The green row did not fade out")
    }

    @MainActor
    func test_WatchedRowOverlay_ShowsNoOldGreenRowWhenItsPageComesBack() {
        let model = PagedRowModel()
        let window = window(showing: model)
        defer { window.isHidden = true }
        model.label = "Watched S06E01 · Circle of Life"
        XCTAssertTrue(waits { window.layer.isPartlyTransparent })
        XCTAssertTrue(waits { !window.layer.isPartlyTransparent })
        model.page = 1
        run(seconds: 1)
        model.label = nil
        run(seconds: 1)

        model.page = 0

        XCTAssertFalse(waits(seconds: 1) { window.layer.isPartlyTransparent }, "The old green row showed")
    }

    @MainActor
    func test_WatchedRowOverlay_DoesNotFadeAnOldGreenRowThatIsClearedAsItsPageComesBack() {
        let model = PagedRowModel()
        let window = window(showing: model)
        defer { window.isHidden = true }
        model.label = "Watched S06E01 · Circle of Life"
        XCTAssertTrue(waits { window.layer.isPartlyTransparent })
        XCTAssertTrue(waits { !window.layer.isPartlyTransparent })
        model.page = 1
        run(seconds: 1)

        model.page = 0
        run(seconds: 0.05)
        model.label = nil

        XCTAssertFalse(waits(seconds: 1) { window.layer.isPartlyTransparent }, "The old green row faded")
    }

    @MainActor
    private func window(showing model: PagedRowModel) -> UIWindow {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 390, height: 844))
        window.rootViewController = UIHostingController(rootView: PagedRow(model: model))
        window.makeKeyAndVisible()
        XCTAssertFalse(waits(seconds: 1) { window.layer.isPartlyTransparent })
        return window
    }

    private func run(seconds: TimeInterval) {
        RunLoop.main.run(until: Date(timeIntervalSinceNow: seconds))
    }

    private func waits(seconds: TimeInterval = 5, until condition: () -> Bool) -> Bool {
        let deadline = Date(timeIntervalSinceNow: seconds)
        repeat {
            RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.01))
            if condition() {
                return true
            }
        } while Date() < deadline
        return false
    }
}

private final class PagedRowModel: ObservableObject {
    @Published var label: String?
    @Published var page = 0
}

private struct PagedRow: View {
    @ObservedObject var model: PagedRowModel

    var body: some View {
        TabView(selection: $model.page) {
            ScrollView {
                LazyVStack {
                    Color.gray
                        .frame(height: 100)
                        .watchedRowOverlay(model.label, cornerRadius: 8)
                }
            }
            .tag(0)

            Color.clear
                .tag(1)
        }
        .tabViewStyle(.page(indexDisplayMode: .never))
    }
}

private extension CALayer {
    var isPartlyTransparent: Bool {
        let opacity = presentation()?.opacity ?? opacity
        return (0.01 ... 0.99).contains(opacity) || (sublayers ?? []).contains { $0.isPartlyTransparent }
    }
}
