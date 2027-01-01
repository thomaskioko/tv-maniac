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

        let logoBottom = stride(from: CGFloat(560), to: 100, by: -1).first { y in
            let pixel = page.pixel(x: 195, y: y)
            return pixel.green - pixel.blue > 60
        }

        XCTAssertEqual(try XCTUnwrap(logoBottom), 580 * 0.76, accuracy: 2)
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

    private func hostedHero(_ show: SwiftShow) throws -> HostedView<some View> {
        let page = HostedView(
            ScrollView {
                DiscoverFeaturedContent(
                    shows: [show],
                    currentIndex: .constant(0),
                    onShowClicked: { _ in },
                    onIndexChanged: { _ in }
                )
            }
            .coordinateSpace(name: "discoverScroll")
            .appPreview(LightTheme()),
            size: size
        )
        page.settle(1.5)
        return page
    }

    private func fadeStart(_ page: HostedView<some View>) -> CGFloat? {
        stride(from: CGFloat(2), to: 580, by: 1).first { !page.pixel(x: 8, y: $0).isClose(to: .testImage, tolerance: 10) }
    }
}
