@testable import Components
import DesignSystem
import ImageIO
import SnapshotTestingLib
import SwiftUI
import UniformTypeIdentifiers
import XCTest

@MainActor
final class TintedPageTest: XCTestCase {
    private let size = CGSize(width: 100, height: 100)

    func test_shouldGiveEveryPixelInArgbOrderGivenAnImageOfOneColor() throws {
        let pixels = try pixels(of: flatImageUrl(color(0x336699), size: CGSize(width: 185, height: 278)))

        XCTAssertEqual(pixels.count, 3456)
        XCTAssertEqual(Set(pixels), [Int32(bitPattern: 0xFF33_6699)])
    }

    func test_shouldGiveTheSameSrgbColorGivenAP3Image() throws {
        let space = try XCTUnwrap(CGColorSpace(name: CGColorSpace.displayP3))
        let url = try imageUrl(space: space, components: [0.5, 0.3, 0.2, 1], alpha: .premultipliedLast)
        var (red, green, blue, alpha) = (CGFloat(0), CGFloat(0), CGFloat(0), CGFloat(0))
        UIColor(displayP3Red: 0.5, green: 0.3, blue: 0.2, alpha: 1).getRed(&red, green: &green, blue: &blue, alpha: &alpha)

        let pixel = try channels(XCTUnwrap(pixels(of: url).first))

        for (channel, expected) in zip(pixel, [1, red, green, blue]) {
            XCTAssertEqual(Double(channel), Double(expected) * 255, accuracy: 2, "\(pixel)")
        }
    }

    func test_shouldGiveAGraySrgbColorGivenAGrayImage() throws {
        let space = try XCTUnwrap(CGColorSpace(name: CGColorSpace.genericGrayGamma2_2))
        let url = try imageUrl(space: space, components: [0.5, 1], alpha: .none)

        let pixel = try channels(XCTUnwrap(pixels(of: url).first))

        XCTAssertEqual(pixel[0], 255)
        XCTAssertEqual(pixel[1], pixel[2])
        XCTAssertEqual(pixel[2], pixel[3])
        XCTAssertEqual(Double(pixel[1]), 128, accuracy: 2)
    }

    func test_shouldKeepTheFullColorGivenAHalfClearImage() throws {
        let space = try XCTUnwrap(CGColorSpace(name: CGColorSpace.sRGB))
        let url = try imageUrl(space: space, components: [1, 0, 0, 0.5], alpha: .premultipliedLast)

        let pixel = try channels(XCTUnwrap(pixels(of: url).first))

        XCTAssertEqual(Double(pixel[0]), 128, accuracy: 1)
        XCTAssertEqual(Array(pixel.dropFirst()), [255, 0, 0])
    }

    func test_shouldAskForTheW185ImageAndNotWriteItToTheMemoryCacheGivenATmdbImage() throws {
        let request = try XCTUnwrap(PagePixels.request(for: "https://image.tmdb.org/t/p/w780/header.jpg"))

        XCTAssertEqual(request.url?.absoluteString, "https://image.tmdb.org/t/p/w185/header.jpg")
        XCTAssertTrue(request.options.contains(.disableMemoryCacheWrites))
    }

    func test_shouldPickTheColorsAwayFromTheMainThreadGivenAnImage() throws {
        let onMain = Locked<Bool?>(nil)
        let view = try HostedView(page(imageUrl: redImage()) { _, _ in
            onMain.value = Thread.isMainThread
            return nil
        }, size: size)

        wait(view) { onMain.value != nil }

        XCTAssertEqual(onMain.value, false)
    }

    func test_shouldTintThePageGivenAnImage() throws {
        let view = try HostedView(page(imageUrl: redImage()), size: size)

        wait(view) { self.shows(.testImage, in: view) }

        XCTAssertTrue(shows(.testImage, in: view), "\(view.pixel(x: 50, y: 50))")
    }

    func test_shouldPickForADarkPageGivenADarkTheme() throws {
        for (theme, expected) in [(DarkTheme() as TvManiacTheme, true), (LightTheme(), false), (AutumnTheme(), false)] {
            let isDark = Locked<Bool?>(nil)
            let view = try HostedView(page(imageUrl: redImage(), theme: theme) { _, dark in
                isDark.value = dark
                return nil
            }, size: size)

            wait(view) { isDark.value != nil }

            XCTAssertEqual(isDark.value, expected, "\(theme)")
        }
    }

    func test_shouldKeepTheThemeGivenTheImageFailsToLoad() {
        let picks = Locked(0)
        let view = HostedView(page(imageUrl: missingImage()) { pixels, _ in
            picks.value += 1
            return Self.colors(of: pixels)
        }, size: size)

        assertStays(background(LightTheme()), in: view)

        XCTAssertEqual(picks.value, 0)
    }

    func test_shouldKeepTheThemeGivenNoImage() {
        let view = HostedView(page(imageUrl: nil), size: size)

        assertStays(background(LightTheme()), in: view)
    }

    func test_shouldGoBackToTheThemeGivenANewImageThatFailsToLoad() throws {
        let view = try HostedView(page(imageUrl: redImage()), size: size)
        wait(view) { self.shows(.testImage, in: view) }

        view.update(page(imageUrl: missingImage()))
        wait(view) { self.shows(self.background(LightTheme()), in: view) }

        XCTAssertTrue(shows(background(LightTheme()), in: view), "\(view.pixel(x: 50, y: 50))")
    }

    func test_shouldKeepThePresentTintUntilItLoadsGivenANewImage() throws {
        let gate = Gate()
        let view = try HostedView(page(imageUrl: redImage()), size: size)
        wait(view) { self.shows(.testImage, in: view) }

        try view.update(page(imageUrl: orangeImage(), pickColors: gate.holding(Self.pickColorOfTheImage)))
        view.settle()

        XCTAssertTrue(shows(.testImage, in: view), "\(view.pixel(x: 50, y: 50))")
        gate.open()
        wait(view) { self.shows(.testLogo, in: view) }
        XCTAssertTrue(shows(.testLogo, in: view), "\(view.pixel(x: 50, y: 50))")
    }

    func test_shouldIgnoreTheResultGivenItIsForAnOldImage() throws {
        let gate = Gate()
        let view = try HostedView(page(imageUrl: redImage(), pickColors: gate.holding(Self.pickColorOfTheImage)), size: size)
        wait(view) { gate.isHolding }

        view.update(page(imageUrl: missingImage()))
        view.settle()
        gate.open()

        assertStays(background(LightTheme()), in: view)
    }

    func test_shouldShowTheNewThemeUntilItsTintLoadsGivenTheModeChanges() throws {
        for (from, to) in [(DarkTheme() as TvManiacTheme, LightTheme() as TvManiacTheme), (LightTheme(), DarkTheme())] {
            let gate = Gate()
            let url = try redImage()
            let view = HostedView(page(imageUrl: url, theme: from), size: size)
            wait(view) { self.shows(.testImage, in: view) }

            view.update(page(imageUrl: url, theme: to, pickColors: gate.holding(Self.pickColorOfTheImage)))
            view.settle(0.1)

            XCTAssertTrue(shows(background(to), in: view), "\(to): \(view.pixel(x: 50, y: 50))")
            gate.open()
            wait(view) { self.shows(.testImage, in: view) }
            XCTAssertTrue(shows(.testImage, in: view), "\(to): \(view.pixel(x: 50, y: 50))")
        }
    }

    func test_shouldShowASavedTintAtOnceGivenThePageOpensAgain() throws {
        let url = try redImage()
        let first = HostedView(page(imageUrl: url), size: size)
        wait(first) { self.shows(.testImage, in: first) }

        let gate = Gate()
        defer { gate.open() }
        let again = HostedView(page(imageUrl: url, pickColors: gate.holding(Self.pickColorOfTheImage)), size: size)

        XCTAssertTrue(shows(.testImage, in: again), "\(again.pixel(x: 50, y: 50))")
    }

    func test_shouldShowASavedTintAtOnceGivenTheModeChangesBackBeforeTheOtherTintLoads() throws {
        let gate = Gate()
        defer { gate.open() }
        let url = try redImage()
        let view = HostedView(page(imageUrl: url), size: size)
        wait(view) { self.shows(.testImage, in: view) }
        view.update(page(imageUrl: url, theme: DarkTheme(), pickColors: gate.holding(Self.pickColorOfTheImage)))
        wait(view) { gate.isHolding }

        view.update(page(imageUrl: url))
        view.settle(0.05)

        XCTAssertTrue(shows(.testImage, in: view), "\(view.pixel(x: 50, y: 50))")
    }

    func test_shouldShowASavedTintAtOnceGivenTheImageChanges() throws {
        let orange = try orangeImage()
        let first = HostedView(page(imageUrl: orange), size: size)
        wait(first) { self.shows(.testLogo, in: first) }
        let view = try HostedView(page(imageUrl: redImage()), size: size)
        wait(view) { self.shows(.testImage, in: view) }

        view.update(page(imageUrl: orange))
        view.settle(0.05)

        XCTAssertTrue(shows(.testLogo, in: view), "\(view.pixel(x: 50, y: 50))")
    }

    func test_shouldFadeTheTintInGivenItLoads() throws {
        XCTAssertTrue(try showsAFadeStep(reducesMotion: false))
    }

    func test_shouldFadeTheTintInGivenTheSameImageLoadsAfterItFailed() throws {
        let url = try redImage()
        let failed = Locked(false)
        let view = HostedView(page(imageUrl: url) { _, _ in
            failed.value = true
            return nil
        }, size: size)
        wait(view) { failed.value }
        view.update(page(imageUrl: nil))
        view.settle()

        view.update(page(imageUrl: url))

        XCTAssertTrue(showsAFadeStep(in: view))
    }

    func test_shouldShowTheTintAtOnceGivenReduceMotionIsOn() throws {
        XCTAssertFalse(try showsAFadeStep(reducesMotion: true))
    }

    func test_shouldResizeTheHeaderAtOnceGivenTheTintFadesIn() throws {
        let page = try HeaderThatGrowsWithTheTint()
            .tintedPage(imageUrl: redImage(), pickColors: Self.pickColorOfTheImage)
            .appTheme(LightTheme())
        let view = HostedView(page, size: size)
        let start = background(LightTheme())
        let deadline = Date(timeIntervalSinceNow: 2)
        var sawStep = false
        while Date() < deadline {
            view.settle(0.01)
            let color = view.pixel(x: 50, y: 90)
            if !color.isClose(to: start, tolerance: 3) {
                sawStep = sawStep || !color.isClose(to: .testImage, tolerance: 3)
                XCTAssertTrue(view.pixel(x: 50, y: 70).isClose(to: .testPage), "\(view.pixel(x: 50, y: 70)) under \(color)")
            }
        }
        XCTAssertTrue(sawStep, "The color never faded.")
    }

    func test_shouldKeepEveryOtherColorOfTheThemeGivenPageColors() {
        let colors = (1 ... 24).map { Color(argb: Int32(bitPattern: 0xFF00_0000 | UInt32($0))) }
        let theme = TvManiacColorScheme(
            primary: colors[0], primaryContainer: colors[1], onPrimary: colors[2], secondary: colors[3],
            onSecondary: colors[4], error: colors[5], onError: colors[6], background: colors[7],
            onBackground: colors[8], surface: colors[9], onSurface: colors[10], surfaceVariant: colors[11],
            onSurfaceVariant: colors[12], outline: colors[13], accent: colors[14], onAccent: colors[15],
            buttonBackground: colors[16], onButtonBackground: colors[17], success: colors[18], onSuccess: colors[19],
            syncing: colors[20], grey: colors[21], scrim: colors[22], onScrim: colors[23]
        )
        let page = PageColors(
            background: .testPage,
            surface: .testBackdrop,
            surfaceVariant: .testPage,
            pill: .testBackdrop,
            onPill: .testPage
        )

        let tinted = theme.withPageColors(page)

        XCTAssertEqual(tinted.background, page.background)
        XCTAssertEqual(tinted.surface, page.surface)
        XCTAssertEqual(tinted.surfaceVariant, page.surfaceVariant)
        XCTAssertEqual(tinted.pill, page.pill)
        XCTAssertEqual(tinted.onPill, page.onPill)
        let others = zip(Mirror(reflecting: theme).children, Mirror(reflecting: tinted).children)
            .filter { !["background", "surface", "surfaceVariant", "pill", "onPill"].contains($0.0.label) }
        XCTAssertEqual(others.count, 21)
        for (before, after) in others {
            XCTAssertEqual(before.value as? Color, after.value as? Color, before.label ?? "")
        }
    }

    private static let pickColorOfTheImage: PickPageColors = { pixels, _ in colors(of: pixels) }

    private nonisolated static func colors(of pixels: [Int32]) -> PageColors? {
        pixels.first.map { PageColors(background: Color(argb: $0), surface: Color(argb: $0), surfaceVariant: Color(argb: $0)) }
    }

    private func page(
        imageUrl: String?,
        theme: TvManiacTheme = LightTheme(),
        reducesMotion: Bool = false,
        pickColors: @escaping PickPageColors = TintedPageTest.pickColorOfTheImage
    ) -> some View {
        Color.clear
            .background(.appBackground)
            .tintedPage(imageUrl: imageUrl, pickColors: pickColors)
            .appTheme(theme)
            .environment(\._accessibilityReduceMotion, reducesMotion)
    }

    private func pixels(of imageUrl: String) throws -> [Int32] {
        let pixels = Locked<[Int32]>([])
        let view = HostedView(page(imageUrl: imageUrl) { sample, _ in
            pixels.value = sample
            return nil
        }, size: size)
        wait(view) { !pixels.value.isEmpty }
        return try XCTUnwrap(pixels.value.isEmpty ? nil : pixels.value, "No pixels were picked.")
    }

    private func showsAFadeStep(reducesMotion: Bool) throws -> Bool {
        try showsAFadeStep(in: HostedView(page(imageUrl: redImage(), reducesMotion: reducesMotion), size: size))
    }

    private func showsAFadeStep(in view: HostedView<some View>) -> Bool {
        let start = background(LightTheme())
        let deadline = Date(timeIntervalSinceNow: 2)
        var sawStep = false
        while Date() < deadline {
            view.settle(0.01)
            if !shows(start, in: view), !shows(.testImage, in: view) {
                sawStep = true
            }
        }
        XCTAssertTrue(shows(.testImage, in: view), "The tint never showed.")
        return sawStep
    }

    private func assertStays(_ color: UIColor, in view: HostedView<some View>, file: StaticString = #filePath, line: UInt = #line) {
        for _ in 0 ..< 30 {
            view.settle(0.05)
            XCTAssertTrue(shows(color, in: view), "\(view.pixel(x: 50, y: 50))", file: file, line: line)
        }
    }

    private func wait(_ view: HostedView<some View>, until condition: () -> Bool) {
        let deadline = Date(timeIntervalSinceNow: 5)
        while !condition(), Date() < deadline {
            view.settle(0.05)
        }
        view.settle(0.5)
    }

    private func shows(_ color: UIColor, in view: HostedView<some View>) -> Bool {
        view.pixel(x: 50, y: 50).isClose(to: color, tolerance: 3)
    }

    private func background(_ theme: TvManiacTheme) -> UIColor {
        UIColor(theme.colors.background)
    }

    private func color(_ rgb: UInt32) -> UIColor {
        UIColor(Color(argb: Int32(bitPattern: 0xFF00_0000 | rgb)))
    }

    private func redImage() throws -> String {
        try flatImageUrl(.testImage, size: CGSize(width: 185, height: 278))
    }

    private func orangeImage() throws -> String {
        try flatImageUrl(.testLogo, size: CGSize(width: 185, height: 278))
    }

    private func missingImage() -> String {
        FileManager.default.temporaryDirectory.appendingPathComponent("\(UUID().uuidString).png").absoluteString
    }

    private func imageUrl(space: CGColorSpace, components: [CGFloat], alpha: CGImageAlphaInfo) throws -> String {
        let context = try XCTUnwrap(CGContext(
            data: nil,
            width: 48,
            height: 72,
            bitsPerComponent: 8,
            bytesPerRow: 0,
            space: space,
            bitmapInfo: alpha.rawValue
        ))
        try context.setFillColor(XCTUnwrap(CGColor(colorSpace: space, components: components)))
        context.fill(CGRect(x: 0, y: 0, width: 48, height: 72))
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("\(UUID().uuidString).png")
        let destination = try XCTUnwrap(CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil))
        try CGImageDestinationAddImage(destination, XCTUnwrap(context.makeImage()), nil)
        XCTAssertTrue(CGImageDestinationFinalize(destination))
        return url.absoluteString
    }

    private func channels(_ pixel: Int32) -> [Int] {
        [24, 16, 8, 0].map { Int((UInt32(bitPattern: pixel) >> $0) & 0xFF) }
    }
}

private struct HeaderThatGrowsWithTheTint: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        let isTinted = theme.colors.background.resolve(in: EnvironmentValues()).green < 0.98
        let height: CGFloat = isTinted ? 80 : 20

        VStack(spacing: 0) {
            GlassHeaderView(imageUrl: nil, height: height) {
                Color.testPage.frame(height: height)
            }
            Color.clear
        }
        .background(.appBackground)
    }
}

private final class Locked<Value>: @unchecked Sendable {
    private let lock = NSLock()
    private var stored: Value

    init(_ value: Value) {
        stored = value
    }

    var value: Value {
        get { lock.withLock { stored } }
        set { lock.withLock { stored = newValue } }
    }
}

private final class Gate: @unchecked Sendable {
    private let semaphore = DispatchSemaphore(value: 0)
    private let held = Locked(false)

    var isHolding: Bool {
        held.value
    }

    func holding(_ pickColors: @escaping PickPageColors) -> PickPageColors {
        { pixels, isDark in
            self.held.value = true
            _ = self.semaphore.wait(timeout: .now() + 10)
            self.semaphore.signal()
            return pickColors(pixels, isDark)
        }
    }

    func open() {
        semaphore.signal()
    }
}
