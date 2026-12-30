import DesignSystem
@testable import OnboardingUI
import SwiftUI
import XCTest

@MainActor
class OnboardingHostTestCase: XCTestCase {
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

    func host(_ view: some View, height: CGFloat = 874) {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 390, height: height))
        window.rootViewController = UIHostingController(rootView: view)
        window.makeKeyAndVisible()
        self.window = window
        window.layoutIfNeeded()
        settle(0.5)
    }

    func settle(_ seconds: TimeInterval) {
        RunLoop.main.run(until: Date(timeIntervalSinceNow: seconds))
    }

    func wait(until condition: () -> Bool) -> Bool {
        let end = Date(timeIntervalSinceNow: 5)
        while !condition(), Date() < end {
            settle(0.02)
        }
        return condition()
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

    func tap(_ label: String, file: StaticString = #filePath, line: UInt = #line) throws {
        _ = try node(label, file: file, line: line).accessibilityActivate()
        settle(0.05)
    }

    func touchedView(at point: CGPoint) -> UIView? {
        window?.hitTest(point, with: nil)
    }

    func scrollViews() -> [UIScrollView] {
        window.map(scrollViews) ?? []
    }

    func color(at point: CGPoint) throws -> [UInt8] {
        let window = try XCTUnwrap(window)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.preferredRange = .standard
        let image = UIGraphicsImageRenderer(bounds: window.bounds, format: format).image {
            window.layer.render(in: $0.cgContext)
        }
        let pixel = try XCTUnwrap(image.cgImage?.cropping(to: CGRect(origin: point, size: CGSize(width: 1, height: 1))))
        var bytes = [UInt8](repeating: 0, count: 4)
        let context = try XCTUnwrap(
            CGContext(
                data: &bytes,
                width: 1,
                height: 1,
                bitsPerComponent: 8,
                bytesPerRow: 4,
                space: XCTUnwrap(CGColorSpace(name: CGColorSpace.sRGB)),
                bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
            )
        )
        context.draw(pixel, in: CGRect(x: 0, y: 0, width: 1, height: 1))
        return bytes
    }

    func switches() -> [UISwitch] {
        window.map(switches) ?? []
    }

    private func nodes(_ root: NSObject) -> [NSObject] {
        let children = (root.accessibilityElements as? [NSObject]) ?? (root as? UIView)?.subviews ?? []
        return [root] + children.flatMap(nodes)
    }

    private func scrollViews(_ view: UIView) -> [UIScrollView] {
        (view as? UIScrollView).map { [$0] } ?? view.subviews.flatMap(scrollViews)
    }

    private func switches(_ view: UIView) -> [UISwitch] {
        (view as? UISwitch).map { [$0] } ?? view.subviews.flatMap(switches)
    }

    private func setAccessibilityAutomation(_ isOn: Bool) throws {
        let root = ProcessInfo.processInfo.environment["IPHONE_SIMULATOR_ROOT"] ?? ""
        let library = try XCTUnwrap(dlopen(root + "/usr/lib/libAccessibility.dylib", RTLD_NOW))
        let symbol = try XCTUnwrap(dlsym(library, "_AXSSetAutomationEnabled"))
        unsafeBitCast(symbol, to: (@convention(c) (Int32) -> Void).self)(isOn ? 1 : 0)
    }
}
