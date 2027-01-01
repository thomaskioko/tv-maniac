import DesignSystem
import DiscoverUI
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
final class DiscoverFeaturedHeroTest: XCTestCase {
    private let size = CGSize(width: 390, height: 844)

    func test_shouldShowTheHeaderImageDownToWhereItTurnsSoftGivenAShowWithOne() throws {
        let page = try hostedHero(show())

        XCTAssertTrue(page.pixel(x: 8, y: 2).isClose(to: .testImage), "\(page.pixel(x: 8, y: 2))")
        XCTAssertTrue(page.pixel(x: 8, y: 300).isClose(to: .testImage), "\(page.pixel(x: 8, y: 300))")
    }

    func test_shouldKeepTheImageOverTheWholeHeroGivenThePageIsPulledDown() throws {
        let page = try hostedHero(show())
        let fadeAtRest = try XCTUnwrap(fadeStart(page))

        let scrollView = try page.scrollView()
        scrollView.contentOffset.y = -100
        page.settle(0)

        XCTAssertTrue(page.pixel(x: 8, y: 2).isClose(to: .testImage), "\(page.pixel(x: 8, y: 2))")
        XCTAssertEqual(try XCTUnwrap(fadeStart(page)), fadeAtRest * 680 / 580, accuracy: 3)
    }

    func test_shouldEndTheLogoWhereTheImageTurnsSoftGivenAShowWithALogo() throws {
        let logoUrl = try flatImageUrl(.testLogo, size: CGSize(width: 400, height: 100))
        let page = try hostedHero(show(logoUrl: logoUrl))

        XCTAssertEqual(try XCTUnwrap(logoBottom(page)), 580 * 0.76, accuracy: 2)
    }

    func test_shouldMoveTheLogoAndTheDotsDownWithTheImageGivenThePageIsPulledDown() throws {
        let logoUrl = try flatImageUrl(.testLogo, size: CGSize(width: 400, height: 100))
        let page = try hostedHero(show(logoUrl: logoUrl))
        let logoAtRest = try XCTUnwrap(logoBottom(page))
        let dotsAtRest = try XCTUnwrap(dotsBottom(page))

        let scrollView = try page.scrollView()
        scrollView.contentOffset.y = -100
        page.settle(0)

        XCTAssertEqual(try XCTUnwrap(logoBottom(page)), logoAtRest + 100, accuracy: 2)
        XCTAssertEqual(try XCTUnwrap(dotsBottom(page)), dotsAtRest + 100, accuracy: 2)
    }

    func test_shouldKeepTheLogoAreaAsWideAsTheHeroIsTallGivenAWideWindow() throws {
        let logoUrl = try flatImageUrl(.testLogo, size: CGSize(width: 400, height: 100))
        let page = try hostedHero(show(logoUrl: logoUrl), size: CGSize(width: 844, height: 700))

        let logoWidth = stride(from: CGFloat(0), to: 844, by: 1).filter { isLogo(page.pixel(x: $0, y: 580 * 0.76 - 20)) }.count

        XCTAssertEqual(CGFloat(logoWidth), 580 * 0.7, accuracy: 3)
    }

    private func show(logoUrl: String? = nil) throws -> SwiftShow {
        try SwiftShow(
            showId: 1,
            title: "Loki",
            posterUrl: nil,
            inLibrary: false,
            overview: String(repeating: "After stealing the Tesseract, Loki is brought before the Time Variance Authority. ", count: 4),
            logoUrl: logoUrl,
            headerImageUrl: flatImageUrl(.testImage, size: CGSize(width: 780, height: 1170))
        )
    }

    private func hero(_ show: SwiftShow) -> some View {
        ScrollView {
            DiscoverFeaturedContent(
                shows: [show],
                currentIndex: .constant(0),
                onShowClicked: { _ in },
                onIndexChanged: { _ in }
            )
        }
        .coordinateSpace(name: "discoverScroll")
        .appPreview(LightTheme())
    }

    private func hostedHero(_ show: SwiftShow, size: CGSize? = nil) -> HostedView<some View> {
        let page = HostedView(hero(show), size: size ?? self.size)
        page.settle(1.5)
        return page
    }

    private func logoBottom(_ page: HostedView<some View>) -> CGFloat? {
        stride(from: CGFloat(700), to: 100, by: -1).first { y in
            isLogo(page.pixel(x: 195, y: y))
        }
    }

    private func isLogo(_ pixel: RenderedPixel) -> Bool {
        pixel.green - pixel.blue > 60
    }

    private func dotsBottom(_ page: HostedView<some View>) -> CGFloat? {
        stride(from: CGFloat(700), to: 500, by: -1).first { y in
            let pixel = page.pixel(x: 195, y: y)
            let edge = page.pixel(x: 8, y: y)
            return abs(pixel.red - edge.red) + abs(pixel.green - edge.green) + abs(pixel.blue - edge.blue) > 30
        }
    }

    private func fadeStart(_ page: HostedView<some View>) -> CGFloat? {
        stride(from: CGFloat(2), to: 580, by: 1).first { !page.pixel(x: 8, y: $0).isClose(to: .testImage, tolerance: 10) }
    }
}
