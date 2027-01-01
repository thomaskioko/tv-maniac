import SwiftUI
import XCTest

public extension XCTestCase {
    @MainActor
    func withNodes<Result>(
        of view: some View,
        size: CGSize = CGSize(width: 400, height: 800),
        read: ([NSObject]) throws -> Result
    ) throws -> Result {
        try setAccessibilityAutomation(true)
        defer { try? setAccessibilityAutomation(false) }
        let window = UIWindow(frame: CGRect(origin: .zero, size: size))
        window.rootViewController = UIHostingController(rootView: view)
        window.makeKeyAndVisible()
        defer { window.isHidden = true }
        window.layoutIfNeeded()
        let deadline = Date(timeIntervalSinceNow: 20)
        var tree: [NSObject]
        repeat {
            RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))
            tree = nodes(window)
        } while Date() < deadline && tree.allSatisfy({ $0 is UIView })
        return try read(tree)
    }

    func identifier(of node: NSObject) -> String? {
        let identifier = #selector(getter: UIAccessibilityIdentification.accessibilityIdentifier)
        return node.responds(to: identifier) ? node.value(forKey: "accessibilityIdentifier") as? String : nil
    }

    func perform(_ name: String, on node: NSObject) throws {
        let action = try XCTUnwrap(node.accessibilityCustomActions?.first { $0.name == name }, "No \(name) action.")
        if let handler = action.actionHandler {
            _ = handler(action)
        } else {
            _ = (action.target as? NSObject)?.perform(action.selector, with: action)
        }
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
