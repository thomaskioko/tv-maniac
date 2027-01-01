@testable import Components
import SwiftUI
import XCTest

@MainActor
final class CarouselViewTest: XCTestCase {
    func test_shouldShowTheOnlyItemGivenTheSavedPageIsPastTheList() {
        let holder = CarouselHolder(items: ["Severance"], currentIndex: 1)
        let window = show(holder)

        waitUntil { holder.activeItem == "Severance" }

        XCTAssertEqual(holder.currentIndex, 0)
        window.isHidden = true
    }

    func test_shouldShowTheLastItemGivenTheListGetsShorterThanThePage() {
        let holder = CarouselHolder(items: ["Severance", "Silo", "Fallout"], currentIndex: 2)
        let window = show(holder)
        waitUntil { holder.activeItem == "Fallout" }

        holder.items = ["Severance", "Silo"]
        waitUntil { holder.activeItem == "Silo" }

        XCTAssertEqual(holder.currentIndex, 1)
        window.isHidden = true
    }

    func test_shouldStartAnAutoscrollGivenASecondItemArrives() {
        let holder = CarouselHolder(items: ["Severance"], currentIndex: 0)
        let window = show(holder)
        waitUntil { holder.activeItem == "Severance" }

        holder.items = ["Severance", "Silo"]
        waitUntil(timeout: 8) { holder.activeItem == "Silo" }

        window.isHidden = true
    }

    func test_shouldStopTheAutoscrollGivenOneItemRemains() {
        let holder = CarouselHolder(items: ["Severance", "Silo"], currentIndex: 0)
        let window = show(holder)
        waitUntil { holder.activeItem == "Severance" }

        holder.activeItem = nil
        holder.items = ["Severance"]
        waitUntil { holder.activeItem == "Severance" }
        let moved = expectation(for: NSPredicate { _, _ in holder.activeItem != "Severance" }, evaluatedWith: nil)
        moved.isInverted = true
        wait(for: [moved], timeout: 7)

        window.isHidden = true
    }

    func test_shouldNeverLeaveAPageEdgeGivenItAdvancesOnItsOwn() throws {
        let holder = CarouselHolder(items: ["Severance", "Silo"], currentIndex: 0)
        let window = show(holder)
        let scrollView = try awaitScrollView(in: window, contentWidth: 800)
        var offsets: [CGFloat] = []
        let observation = scrollView.observe(\.contentOffset, options: .new) { _, change in
            if let x = change.newValue?.x {
                offsets.append(x)
            }
        }

        waitUntil(timeout: 8) { holder.activeItem == "Silo" }
        letTheViewSettle()
        XCTAssertEqual(scrollView.contentOffset.x, 400)

        waitUntil(timeout: 8) { holder.activeItem == "Severance" }
        letTheViewSettle()
        XCTAssertEqual(scrollView.contentOffset.x, 0)

        XCTAssertEqual(offsets.filter { $0 != 0 && $0 != 400 }, [])
        observation.invalidate()
        window.isHidden = true
    }

    func test_shouldLeaveTheFirstStepOfADragAloneGivenNoScrollPhaseYet() throws {
        let holder = CarouselHolder(items: ["Severance", "Silo"], currentIndex: 0)
        let window = show(holder)
        let scrollView = try awaitScrollView(in: window, contentWidth: 800)

        scrollView.contentOffset.x = 10
        letTheViewSettle()

        XCTAssertEqual(scrollView.contentOffset.x, 10)
        window.isHidden = true
    }

    func test_shouldNotSnapBackGivenAnItemArrivesDuringADrag() throws {
        let holder = CarouselHolder(items: ["Severance", "Silo"], currentIndex: 0)
        let window = show(holder)
        let scrollView = try awaitScrollView(in: window, contentWidth: 800)
        holder.motion.isMoving = true
        scrollView.contentOffset.x = 100
        waitUntil { holder.motion.offset.x == 100 }

        holder.items = ["Severance", "Silo", "Fallout"]
        waitUntil { holder.motion.offset.contentWidth == 1200 }
        letTheViewSettle()

        XCTAssertEqual(scrollView.contentOffset.x, 100)
        window.isHidden = true
    }

    private func awaitScrollView(in window: UIWindow, contentWidth: CGFloat) throws -> UIScrollView {
        waitUntil { window.firstScrollView?.contentSize.width == contentWidth }
        letTheViewSettle()
        return try XCTUnwrap(window.firstScrollView)
    }

    private func letTheViewSettle() {
        RunLoop.main.run(until: Date().addingTimeInterval(0.3))
    }

    private func show(_ holder: CarouselHolder) -> UIWindow {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
        window.rootViewController = UIHostingController(rootView: CarouselHost(holder: holder))
        window.makeKeyAndVisible()
        return window
    }

    private func waitUntil(timeout: TimeInterval = 3, _ condition: @escaping () -> Bool) {
        let reached = expectation(for: NSPredicate { _, _ in condition() }, evaluatedWith: nil)
        wait(for: [reached], timeout: timeout)
    }
}

private extension UIView {
    var firstScrollView: UIScrollView? {
        self as? UIScrollView ?? subviews.lazy.compactMap(\.firstScrollView).first
    }
}

@MainActor
private final class CarouselHolder: ObservableObject {
    @Published var items: [String]
    @Published var currentIndex: Int
    var activeItem: String?
    let motion = CarouselMotion()

    init(items: [String], currentIndex: Int) {
        self.items = items
        self.currentIndex = currentIndex
    }
}

private struct CarouselHost: View {
    @ObservedObject var holder: CarouselHolder

    var body: some View {
        CarouselView(
            items: holder.items,
            currentIndex: $holder.currentIndex,
            motion: holder.motion,
            onItemScrolled: { holder.activeItem = $0 },
            poster: { Text(holder.items[$0]) },
            info: { _, _ in EmptyView() }
        )
    }
}
