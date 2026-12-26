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
        waitUntil(timeout: 8) { holder.motion.isMoving }

        window.isHidden = true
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
            content: { Text(holder.items[$0]) }
        )
    }
}
