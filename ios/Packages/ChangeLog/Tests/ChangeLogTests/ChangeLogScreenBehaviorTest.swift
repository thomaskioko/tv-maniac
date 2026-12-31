@testable import ChangeLogUI
import DesignSystem
import SwiftUI
import XCTest

@MainActor
final class ChangeLogScreenBehaviorTest: XCTestCase {
    private var window: UIWindow?

    override func setUp() async throws {
        TvManiacTypographyScheme.configureForTesting()
        try setAccessibilityAutomation(true)
    }

    override func tearDown() async throws {
        window?.isHidden = true
        window = nil
        try setAccessibilityAutomation(false)
    }

    func test_should_read_each_version_as_a_header_and_each_change_as_one_element() {
        let elements = host(ChangeLogTimeline(releases: ChangeLogFixtures.threeVersions.releases, tags: ChangeLogScreen.Tags()).appPreview())

        XCTAssertEqual(elements.map { $0.accessibilityLabel ?? "" }, [
            "0.2.0, Latest, Dec 30, 2026",
            "New, Meet the cast, Tap a person to see their other shows.",
            "Fixed, Home widget, The widget shows your next episode again.",
            "0.1.2, Nov 14, 2026",
            "Improved, Faster lists, Your lists open sooner and keep their place.",
            "0.1.1, Oct 2, 2026",
            "Fixed, Account switch, Switching accounts no longer gets stuck.",
        ])
        XCTAssertEqual(elements.map { $0.accessibilityTraits.contains(.header) }, [true, false, false, true, false, true, false])
    }

    private func host(_ view: some View) -> [NSObject] {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 402, height: 1400))
        window.rootViewController = UIHostingController(rootView: view)
        window.makeKeyAndVisible()
        self.window = window
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))
        return elements(window)
    }

    private func elements(_ root: NSObject) -> [NSObject] {
        if root.isAccessibilityElement {
            return [root]
        }
        let children = (root.accessibilityElements as? [NSObject]) ?? (root as? UIView)?.subviews ?? []
        return children.flatMap(elements)
    }

    private func setAccessibilityAutomation(_ isOn: Bool) throws {
        let root = ProcessInfo.processInfo.environment["IPHONE_SIMULATOR_ROOT"] ?? ""
        let library = try XCTUnwrap(dlopen(root + "/usr/lib/libAccessibility.dylib", RTLD_NOW))
        let symbol = try XCTUnwrap(dlsym(library, "_AXSSetAutomationEnabled"))
        unsafeBitCast(symbol, to: (@convention(c) (Int32) -> Void).self)(isOn ? 1 : 0)
    }
}
