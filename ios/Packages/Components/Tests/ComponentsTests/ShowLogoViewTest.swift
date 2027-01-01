@testable import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
final class ShowLogoViewTest: SnapshotTestCase {
    private let size = CGSize(width: 400, height: 100)

    func test_ShowLogoView_Logo() throws {
        try ShowLogoView(title: "Gravity Falls", logoUrl: logoUrl())
            .frame(width: 390)
            .background(Color.testBackdrop)
            .assertSnapshot(layout: .sizeThatFits, styles: .dark, settleSystemSearch: true, testName: "ShowLogoView_Logo")
    }

    func test_ShowLogoView_Title() {
        ShowLogoView(title: "Gravity Falls", logoUrl: nil)
            .frame(width: 390)
            .background(Color.testBackdrop)
            .assertSnapshot(layout: .sizeThatFits, styles: .dark, testName: "ShowLogoView_Title")
    }

    func test_shouldAskForALogo185PixelsWideGivenLowImageQuality() {
        let saved = UserDefaults.standard.string(forKey: "image.quality")
        defer { UserDefaults.standard.set(saved, forKey: "image.quality") }
        UserDefaults.standard.set("LOW", forKey: "image.quality")

        let logo = ShowLogoView(title: "Gravity Falls", logoUrl: "https://image.tmdb.org/t/p/original/logo.png")

        XCTAssertEqual(logo.logoAddress?.absoluteString, "https://image.tmdb.org/t/p/w185/logo.png")
    }

    func test_shouldShowTheTitleGivenNoLogo() {
        let logo = HostedView(logo(url: nil), size: size)
        logo.settle()

        XCTAssertTrue(showsTitle(logo))
    }

    func test_shouldKeepTheTitleGivenTheLogoFails() {
        let logo = HostedView(logo(url: "file:///missing/logo.png"), size: size)
        logo.settle()

        XCTAssertTrue(showsTitle(logo))
    }

    func test_shouldKeepTheWhiteTitleReadableGivenAPaleBackground() throws {
        let pale = Color(.sRGB, red: 191 / 255, green: 193 / 255, blue: 194 / 255)
        let title = ShowLogoView(title: "Gravity Falls", logoUrl: nil)
            .background(pale)
            .frame(width: 280, height: 70)
            .appTheme(LightTheme())

        XCTAssertGreaterThan(try contrastAroundTheTitle(title), 3)
    }

    func test_shouldShowTheLogoGivenItsAddressArrivesAfterTheFirstDraw() throws {
        let view = HostedView(logo(url: nil), size: size)
        view.settle()

        try view.update(logo(url: logoUrl()))
        view.settle()

        XCTAssertTrue(view.pixel(x: 200, y: 90).isClose(to: .testLogo), "\(view.pixel(x: 200, y: 90))")
        XCTAssertFalse(showsTitle(view))
    }

    func test_shouldFadeTheLogoInGivenItLoadsAfterTheFirstDraw() throws {
        XCTAssertTrue(try showsAFadeStep(of: logoUrl(), reducesMotion: false))
    }

    func test_shouldShowTheLogoAtOnceGivenReduceMotionIsOn() throws {
        XCTAssertFalse(try showsAFadeStep(of: logoUrl(), reducesMotion: true))
    }

    func test_shouldShowTheLogoAtOnceGivenReduceMotionIsTurnedOnBeforeTheAddressArrives() throws {
        let view = HostedView(logo(url: nil), size: size)
        view.settle()
        view.update(logo(url: nil, reducesMotion: true))
        view.settle()

        try view.update(logo(url: logoUrl(), reducesMotion: true))

        XCTAssertFalse(showsAFadeStep(in: view))
    }

    func test_shouldKeepTheLogoGivenReduceMotionIsTurnedOnAfterItLoads() throws {
        let url = try logoUrl()
        let view = HostedView(logo(url: url), size: size)
        view.settle()

        view.update(logo(url: url, reducesMotion: true))

        for _ in 0 ..< 30 {
            view.settle(0.01)
            XCTAssertTrue(view.pixel(x: 200, y: 90).isClose(to: .testLogo), "\(view.pixel(x: 200, y: 90))")
            XCTAssertFalse(showsTitle(view))
        }
    }

    func test_shouldShowTheLogoAtOnceGivenItIsInTheMemoryCache() throws {
        let url = try logoUrl()
        let first = HostedView(logo(url: url), size: size)
        first.settle()

        XCTAssertFalse(showsAFadeStep(of: url, reducesMotion: false))
    }

    func test_shouldReadTheTitleOnceAsAHeadingGivenNoLogo() throws {
        try assertOneHeading(of: ShowLogoView(title: "Gravity Falls", logoUrl: nil))
    }

    func test_shouldReadTheTitleOnceAsAHeadingGivenALogo() throws {
        try assertOneHeading(of: ShowLogoView(title: "Gravity Falls", logoUrl: logoUrl()))
    }

    func test_shouldReadNoHeadingGivenAnEmptyTitle() throws {
        try withNodes(of: ShowLogoView(title: "", logoUrl: nil)) { nodes in
            XCTAssertTrue(nodes.allSatisfy { !$0.accessibilityTraits.contains(.header) })
        }
    }

    func test_shouldKeepItsFullHeightGivenATitleTallerThanTheArea() {
        let host = UIHostingController(
            rootView: ShowLogoView(title: "The Lord of the Rings: The Rings of Power", logoUrl: nil)
                .environment(\.dynamicTypeSize, .accessibility3)
        )

        XCTAssertEqual(host.sizeThatFits(in: CGSize(width: 400, height: 2000)).height, 100, accuracy: 1)
    }

    func test_shouldGetNarrowerAndKeepItsShapeGivenAWideLowArea() {
        let host = UIHostingController(rootView: ShowLogoView(title: "Gravity Falls", logoUrl: nil))

        let area = host.sizeThatFits(in: CGSize(width: 800, height: 60))

        XCTAssertEqual(area.width, 240, accuracy: 1)
        XCTAssertEqual(area.height, 60, accuracy: 1)
    }

    private func contrastAroundTheTitle(_ view: some View) throws -> Double {
        let renderer = ImageRenderer(content: view)
        renderer.scale = 1
        let image = try XCTUnwrap(renderer.cgImage)
        let (width, height) = (image.width, image.height)
        var data = [UInt8](repeating: 0, count: width * height * 4)
        let context = try XCTUnwrap(CGContext(
            data: &data,
            width: width,
            height: height,
            bitsPerComponent: 8,
            bytesPerRow: width * 4,
            space: CGColorSpace(name: CGColorSpace.sRGB)!,
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ))
        context.draw(image, in: CGRect(x: 0, y: 0, width: width, height: height))

        func isTitle(_ x: Int, _ y: Int) -> Bool {
            data[(y * width + x) * 4 ..< (y * width + x) * 4 + 3].allSatisfy { $0 == 255 }
        }
        func isNearTitle(_ x: Int, _ y: Int, distance: Int) -> Bool {
            (max(y - distance, 0) ... min(y + distance, height - 1)).contains { row in
                (max(x - distance, 0) ... min(x + distance, width - 1)).contains { isTitle($0, row) }
            }
        }
        let around = (0 ..< height).flatMap { y in
            (0 ..< width)
                .filter { x in isNearTitle(x, y, distance: 2) && !isNearTitle(x, y, distance: 1) }
                .map { x in luminance(data[(y * width + x) * 4 ..< (y * width + x) * 4 + 3]) }
        }.sorted()
        let median = try XCTUnwrap(around.isEmpty ? nil : around[around.count / 2], "No white title.")
        return 1.05 / (median + 0.05)
    }

    private func luminance(_ pixel: ArraySlice<UInt8>) -> Double {
        let linear = pixel.map { channel in
            let value = Double(channel) / 255
            return value <= 0.04045 ? value / 12.92 : pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2]
    }

    private func assertOneHeading(of view: ShowLogoView) throws {
        try withNodes(of: view) { nodes in
            let titles = nodes.filter { $0.accessibilityLabel == "Gravity Falls" }
            XCTAssertEqual(titles.count, 1)
            XCTAssertEqual(titles.first?.accessibilityTraits.contains(.header), true)
        }
    }

    private func showsAFadeStep(of url: String, reducesMotion: Bool) -> Bool {
        showsAFadeStep(in: HostedView(logo(url: url, reducesMotion: reducesMotion), size: size))
    }

    private func showsAFadeStep(in view: HostedView<some View>) -> Bool {
        let deadline = Date(timeIntervalSinceNow: 2)
        var sawStep = false
        while Date() < deadline {
            view.settle(0.01)
            let pixel = view.pixel(x: 200, y: 90)
            if pixel.red > 20, pixel.red < 220, pixel.blue < 40 {
                sawStep = true
            }
        }
        XCTAssertTrue(view.pixel(x: 200, y: 90).isClose(to: .testLogo), "The logo never showed.")
        return sawStep
    }

    private func showsTitle(_ view: HostedView<some View>) -> Bool {
        stride(from: CGFloat(40), to: 360, by: 1).contains { x in
            stride(from: CGFloat(60), to: 100, by: 4).contains { y in
                view.pixel(x: x, y: y).isClose(to: .white, tolerance: 40)
            }
        }
    }

    private func logoUrl() throws -> String {
        try flatImageUrl(.testLogo, size: CGSize(width: 500, height: 200))
    }

    private func logo(url: String?, reducesMotion: Bool = false) -> some View {
        ShowLogoView(title: "Gravity Falls", logoUrl: url)
            .frame(width: size.width, height: size.height)
            .background(Color.testBackdrop)
            .environment(\._accessibilityReduceMotion, reducesMotion)
    }
}
