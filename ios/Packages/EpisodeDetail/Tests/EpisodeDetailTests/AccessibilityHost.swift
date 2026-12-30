import DesignSystem
import SwiftUI
import XCTest

struct Pixels {
    struct Colour: Equatable {
        let red: Int
        let green: Int
        let blue: Int
    }

    private let bytes: [UInt8]
    private let width: Int
    private let height: Int

    init(_ image: CGImage) throws {
        width = image.width
        height = image.height
        var bytes = [UInt8](repeating: 0, count: width * height * 4)
        let context = try XCTUnwrap(
            CGContext(
                data: &bytes,
                width: width,
                height: height,
                bitsPerComponent: 8,
                bytesPerRow: width * 4,
                space: XCTUnwrap(CGColorSpace(name: CGColorSpace.sRGB)),
                bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
            )
        )
        context.draw(image, in: CGRect(x: 0, y: 0, width: width, height: height))
        self.bytes = bytes
    }

    subscript(x: Int, y: Int) -> Colour {
        let offset = (min(max(y, 0), height - 1) * width + min(max(x, 0), width - 1)) * 4
        return Colour(red: Int(bytes[offset]), green: Int(bytes[offset + 1]), blue: Int(bytes[offset + 2]))
    }
}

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

    func host(_ view: some View, height: CGFloat = 1400, settling seconds: TimeInterval = 0.5) {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 402, height: height))
        window.rootViewController = UIHostingController(rootView: view.appTheme(DarkTheme()))
        window.makeKeyAndVisible()
        self.window = window
        window.layoutIfNeeded()
        settle(seconds)
    }

    func resize(width: CGFloat) {
        window?.frame.size.width = width
        settle()
    }

    func blurredImageCentres() -> [CGFloat] {
        window.map { blurredCentres($0.layer, in: $0.layer) } ?? []
    }

    private func blurredCentres(_ layer: CALayer, in root: CALayer) -> [CGFloat] {
        let isBlurred = layer.filters?.contains { "\($0)" == "gaussianBlur" } ?? false
        let centre = isBlurred ? [layer.convert(layer.bounds, to: root).midX.rounded()] : []
        return centre + (layer.sublayers ?? []).flatMap { blurredCentres($0, in: root) }
    }

    func blurredImageFrames() -> [CGRect] {
        let frames = window.map { blurredFrames($0.layer, in: $0.layer) } ?? []
        return frames.sorted { $0.minX < $1.minX }
    }

    private func blurredFrames(_ layer: CALayer, in root: CALayer) -> [CGRect] {
        let isBlurred = layer.filters?.contains { "\($0)" == "gaussianBlur" } ?? false
        let frame = isBlurred ? [layer.convert(layer.bounds, to: root)] : []
        return frame + (layer.sublayers ?? []).flatMap { blurredFrames($0, in: root) }
    }

    func pixels() throws -> Pixels {
        let window = try XCTUnwrap(window)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.preferredRange = .standard
        let image = UIGraphicsImageRenderer(bounds: window.bounds, format: format).image {
            window.layer.render(in: $0.cgContext)
        }
        return try Pixels(XCTUnwrap(image.cgImage))
    }

    func scrollViews() -> [UIScrollView] {
        window.map(scrollViews) ?? []
    }

    private func scrollViews(_ view: UIView) -> [UIScrollView] {
        (view as? UIScrollView).map { [$0] } ?? view.subviews.flatMap(scrollViews)
    }

    func settle(_ seconds: TimeInterval = 0.5) {
        guard seconds > 0 else { return }
        RunLoop.main.run(until: Date(timeIntervalSinceNow: seconds))
    }

    func nodes() -> [NSObject] {
        window.map(nodes) ?? []
    }

    func presentedNodes() -> [NSObject] {
        window?.rootViewController?.presentedViewController.map { nodes($0.view) } ?? []
    }

    func presentedDetentCount() -> Int? {
        window?.rootViewController?.presentedViewController?.sheetPresentationController?.detents.count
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
