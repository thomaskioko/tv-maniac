import SwiftUI
import UIKit
import XCTest

public extension UIColor {
    static let testImage = UIColor.red
    static let testLogo = UIColor.orange
    static let testPage = UIColor(Color.testPage)
}

public extension Color {
    static let testPage = Color.blue
    static let testBackdrop = Color.black
}

public extension XCTestCase {
    func flatImageUrl(_ color: UIColor, size: CGSize) throws -> String {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.preferredRange = .standard
        let data = UIGraphicsImageRenderer(size: size, format: format).pngData { context in
            color.setFill()
            context.fill(CGRect(origin: .zero, size: size))
        }
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("\(UUID().uuidString).png")
        try data.write(to: url)
        return url.absoluteString
    }
}

public struct RenderedPixel {
    public let red: Int
    public let green: Int
    public let blue: Int

    public func isClose(to color: UIColor, tolerance: Int = 6) -> Bool {
        var (r, g, b, alpha) = (CGFloat(0), CGFloat(0), CGFloat(0), CGFloat(0))
        color.getRed(&r, green: &g, blue: &b, alpha: &alpha)
        let expected = [r, g, b].map { Int(($0 * 255).rounded()) }
        return abs(red - expected[0]) <= tolerance && abs(green - expected[1]) <= tolerance && abs(blue - expected[2]) <= tolerance
    }
}

@MainActor
public final class HostedView<Content: View> {
    private let window: UIWindow
    private let host: UIHostingController<Content>

    public init(_ content: Content, size: CGSize, keepsSafeArea: Bool = false) {
        window = UIWindow(frame: CGRect(origin: .zero, size: size))
        host = UIHostingController(rootView: content)
        if !keepsSafeArea {
            host.safeAreaRegions = []
        }
        window.rootViewController = host
        window.isHidden = false
        window.layoutIfNeeded()
    }

    public func update(_ content: Content) {
        host.rootView = content
    }

    public func settle(_ seconds: TimeInterval = 0.8) {
        RunLoop.main.run(until: Date(timeIntervalSinceNow: seconds))
    }

    public func pixel(x: CGFloat, y: CGFloat) -> RenderedPixel {
        var data = [UInt8](repeating: 0, count: 4)
        let context = CGContext(
            data: &data,
            width: 1,
            height: 1,
            bitsPerComponent: 8,
            bytesPerRow: 4,
            space: CGColorSpace(name: CGColorSpace.sRGB)!,
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        )!
        context.translateBy(x: -x, y: y + 1)
        context.scaleBy(x: 1, y: -1)
        (window.layer.presentation() ?? window.layer).render(in: context)
        return RenderedPixel(red: Int(data[0]), green: Int(data[1]), blue: Int(data[2]))
    }

    public func scrollView() throws -> UIScrollView {
        try XCTUnwrap(descendants(window).compactMap { $0 as? UIScrollView }.first)
    }

    public func blurFilters() -> [(filter: NSObject, frame: CGRect)] {
        blurFilters(window.layer)
    }

    private func blurFilters(_ layer: CALayer) -> [(filter: NSObject, frame: CGRect)] {
        let own = (layer.filters ?? [])
            .compactMap { $0 as? NSObject }
            .filter { "\($0)" == "gaussianBlur" }
            .map { (filter: $0, frame: layer.convert(layer.bounds, to: window.layer)) }
        return own + (layer.sublayers ?? []).flatMap(blurFilters)
    }

    public func navigationBar() throws -> UINavigationBar {
        try XCTUnwrap(descendants(window).compactMap { $0 as? UINavigationBar }.first)
    }

    private func descendants(_ view: UIView) -> [UIView] {
        [view] + view.subviews.flatMap(descendants)
    }
}
