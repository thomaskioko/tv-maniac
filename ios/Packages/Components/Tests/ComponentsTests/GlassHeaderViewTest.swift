import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
final class GlassHeaderViewTest: SnapshotTestCase {
    private let size = CGSize(width: 200, height: 400)

    func test_GlassHeaderView() throws {
        try GlassHeaderView(imageUrl: imageUrl(), height: 526)
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 390, height: 526), settleSystemSearch: true, testName: "GlassHeaderView")
    }

    func test_GlassHeaderView_Content() throws {
        try GlassHeaderView(imageUrl: imageUrl(), height: 526) {
            VStack(spacing: 0) {
                Color.clear.frame(height: 400)
                Text("Overview")
                    .frame(height: 200, alignment: .top)
            }
        }
        .appPreview()
        .assertSnapshot(layout: .fixed(width: 390, height: 600), settleSystemSearch: true, testName: "GlassHeaderView_Content")
    }

    func test_GlassHeaderView_PageColor() throws {
        try GlassHeaderView(imageUrl: imageUrl(), height: 526, pageColor: .testPage)
            .appPreview()
            .assertSnapshot(layout: .fixed(width: 390, height: 526), settleSystemSearch: true, testName: "GlassHeaderView_PageColor")
    }

    func test_shouldFadeTheImageThroughItsBlurredCopyIntoThePageColorGivenAnImage() throws {
        let header = try HostedView(header(imageUrl: imageUrl()), size: size)
        header.settle()

        XCTAssertTrue(header.pixel(x: 100, y: 200).isClose(to: .testImage), "\(header.pixel(x: 100, y: 200))")
        XCTAssertTrue(header.pixel(x: 100, y: 394).isClose(to: .testPage), "\(header.pixel(x: 100, y: 394))")

        let blurredOnly = header.pixel(x: 100, y: 340)
        XCTAssertGreaterThan(blurredOnly.red, 15, "\(blurredOnly)")
        XCTAssertLessThan(blurredOnly.red, 90, "\(blurredOnly)")
    }

    func test_shouldFadeThePlaceholderToTheEndOfTheBlurredFadeGivenNoImage() {
        let header = HostedView(header(imageUrl: nil), size: size)
        header.settle()

        XCTAssertFalse(header.pixel(x: 20, y: 340).isClose(to: .testPage), "\(header.pixel(x: 20, y: 340))")
        XCTAssertTrue(header.pixel(x: 20, y: 394).isClose(to: .testPage), "\(header.pixel(x: 20, y: 394))")
    }

    func test_shouldBlurTheCopyWithAnOpaqueEdgeGivenAnImage() throws {
        let header = try HostedView(header(imageUrl: imageUrl()), size: size)
        header.settle()

        let blur = try XCTUnwrap(header.blurFilters().first)
        XCTAssertEqual(blur.filter.value(forKey: "inputRadius") as? CGFloat, GlassHeaderDefaults.blurRadius)
        XCTAssertEqual(blur.filter.value(forKey: "inputNormalizeEdges") as? Bool, true)
    }

    func test_shouldDrawNoBlurredCopyGivenNoImage() {
        let header = HostedView(header(imageUrl: nil), size: size)
        header.settle()

        XCTAssertTrue(header.blurFilters().isEmpty)
    }

    func test_shouldGrowBothLayersGivenThePageIsPulledDown() throws {
        let url = try imageUrl()
        let page = HostedView(
            ScrollView {
                GlassHeaderView(imageUrl: url, height: 200, pageColor: .testPage) {
                    Color.clear.frame(height: 800)
                }
            }
            .ignoresSafeArea(),
            size: size
        )
        page.settle()

        try page.scrollView().contentOffset.y = -100
        page.settle()

        XCTAssertTrue(page.pixel(x: 100, y: 10).isClose(to: .testImage), "\(page.pixel(x: 100, y: 10))")
        XCTAssertTrue(page.pixel(x: 100, y: 150).isClose(to: .testImage), "\(page.pixel(x: 100, y: 150))")
        XCTAssertEqual(page.blurFilters().first?.frame.minY ?? -1, 0, accuracy: 1)
        XCTAssertEqual(page.blurFilters().first?.frame.height ?? 0, 300, accuracy: 1)
    }

    private func imageUrl() throws -> String {
        try flatImageUrl(.testImage, size: CGSize(width: 780, height: 1170))
    }

    private func header(imageUrl: String?) -> some View {
        GlassHeaderView(imageUrl: imageUrl, height: size.height, pageColor: .testPage)
    }
}
