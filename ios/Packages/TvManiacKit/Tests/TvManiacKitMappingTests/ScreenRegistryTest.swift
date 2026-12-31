import SwiftUI
import TvManiacKit
import XCTest

final class ScreenRegistryTest: XCTestCase {
    func test_shouldPresentFullScreen_givenTheEntryOfTheChildAsksForIt() {
        XCTAssertEqual(registry().presentation(for: "cover"), .fullScreen)
    }

    func test_shouldPresentASheet_givenTheEntryOfTheChildHasNoPresentation() {
        XCTAssertEqual(registry().presentation(for: "sheet"), .sheet)
    }

    private func registry() -> ScreenRegistry {
        let registry = ScreenRegistry()
        registry.registerSheet(
            build: { $0 as? String == "sheet" ? AnyView(EmptyView()) : nil },
            dismiss: { _ in false }
        )
        registry.registerSheet(
            presentation: .fullScreen,
            build: { $0 as? String == "cover" ? AnyView(EmptyView()) : nil },
            dismiss: { _ in false }
        )
        return registry
    }
}
