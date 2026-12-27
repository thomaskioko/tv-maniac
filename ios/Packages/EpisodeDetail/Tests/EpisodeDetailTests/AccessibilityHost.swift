import DesignSystem
import SwiftUI
import XCTest

@MainActor
class AccessibilityHostTestCase: XCTestCase {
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

    func host(_ view: some View, height: CGFloat = 1400) {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 402, height: height))
        window.rootViewController = UIHostingController(rootView: view.appTheme(DarkTheme()))
        window.makeKeyAndVisible()
        self.window = window
        settle()
    }

    func settle(_ seconds: TimeInterval = 0.5) {
        RunLoop.main.run(until: Date(timeIntervalSinceNow: seconds))
    }

    func nodes() -> [NSObject] {
        window.map(nodes) ?? []
    }

    func nodes(labelled label: String) -> [NSObject] {
        nodes().filter { $0.accessibilityLabel == label }
    }

    func node(_ label: String, file: StaticString = #filePath, line: UInt = #line) throws -> NSObject {
        try XCTUnwrap(nodes(labelled: label).first, "Nothing is labelled \(label).", file: file, line: line)
    }

    private func nodes(_ root: NSObject) -> [NSObject] {
        let children = (root.accessibilityElements as? [NSObject]) ?? (root as? UIView)?.subviews ?? []
        return [root] + children.flatMap(nodes)
    }

    private func setAccessibilityAutomation(_ isOn: Bool) throws {
        let root = ProcessInfo.processInfo.environment["IPHONE_SIMULATOR_ROOT"] ?? ""
        let library = try XCTUnwrap(dlopen(root + "/usr/lib/libAccessibility.dylib", RTLD_NOW))
        let symbol = try XCTUnwrap(dlsym(library, "_AXSSetAutomationEnabled"))
        unsafeBitCast(symbol, to: (@convention(c) (Int32) -> Void).self)(isOn ? 1 : 0)
    }
}
