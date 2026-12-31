import Components
import DesignSystem
import Models
import ShowDetailsUI
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
class HeaderViewTest: SnapshotTestCase {
    func test_HeaderView() throws {
        try assertSnapshot(of: header(headerImageUrl: imageUrl(), logoImageUrl: logoUrl()), testName: "HeaderView")
    }

    func test_HeaderView_Title() throws {
        try assertSnapshot(of: header(headerImageUrl: imageUrl()), testName: "HeaderView_Title")
    }

    func test_HeaderView_LongTitle() throws {
        try assertSnapshot(of: header(title: longTitle, headerImageUrl: imageUrl()), testName: "HeaderView_LongTitle")
    }

    func test_HeaderView_NoImage() {
        assertSnapshot(of: header(), testName: "HeaderView_NoImage")
    }

    func test_HeaderView_NoCommunityRating() throws {
        try assertSnapshot(of: header(headerImageUrl: imageUrl(), communityRating: nil), testName: "HeaderView_NoCommunityRating")
    }

    func test_HeaderView_RatingOnSecondLine() throws {
        try assertSnapshot(
            of: header(headerImageUrl: imageUrl(), status: "Returning Series", language: nil, seasonCount: 0)
                .environment(\.dynamicTypeSize, .accessibility3),
            testName: "HeaderView_RatingOnSecondLine"
        )
    }

    func test_shouldEndTheLogoAreaAtItsShareOfTheImageGivenALowWideWindow() throws {
        for window in [CGSize(width: 844, height: 390), CGSize(width: 700, height: 390)] {
            let imageHeight = GlassHeaderDefaults.imageHeight(width: window.width, windowHeight: window.height)
            let view = header(imageHeight: imageHeight).frame(maxHeight: .infinity, alignment: .top).ignoresSafeArea()

            try withNodes(of: view, size: window) { nodes in
                let logo = try XCTUnwrap(nodes.first { $0.accessibilityTraits.contains(.header) })
                XCTAssertEqual(logo.accessibilityFrame.maxY, 0.76 * 390 * 2 / 3, accuracy: 1, "\(window)")
                XCTAssertGreaterThanOrEqual(logo.accessibilityFrame.minY, 0, "\(window)")
            }
        }
    }

    func test_shouldKeepTheLogoAreaHeightGivenALogoOrATitle() throws {
        let logo = try logoUrl()
        let loaded = HostedView(header(logoImageUrl: logo).frame(maxHeight: .infinity, alignment: .top), size: CGSize(width: 400, height: 800))
        loaded.settle()
        XCTAssertTrue(loaded.pixel(x: 200, y: 370).isClose(to: .testLogo), "\(loaded.pixel(x: 200, y: 370))")

        let areas = try [header(logoImageUrl: logo), header(), header(title: longTitle)].map { header in
            try withNodes(of: header.frame(maxHeight: .infinity, alignment: .top)) { nodes in
                let title = try XCTUnwrap(nodes.first { $0.accessibilityTraits.contains(.header) })
                let year = try XCTUnwrap(nodes.first { $0.accessibilityLabel == "2024" })
                return [title.accessibilityFrame.height.rounded(), year.accessibilityFrame.minY.rounded()]
            }
        }

        XCTAssertEqual(areas[0][0], 100)
        XCTAssertEqual(areas[1], areas[0])
        XCTAssertEqual(areas[2], areas[0])
    }

    func test_shouldPutNoDotAfterTheYearGivenNoLanguageAndNoRating() throws {
        try withNodes(of: header(language: "", communityRating: nil, seasonCount: 0)) { nodes in
            let status = try XCTUnwrap(nodes.first { $0.accessibilityLabel == "Returning" })
            let year = try XCTUnwrap(nodes.first { $0.accessibilityLabel == "2024" })
            let dots = dots(in: nodes)
            XCTAssertEqual(dots.count, 1)
            let dot = try XCTUnwrap(dots.first).accessibilityFrame
            XCTAssertGreaterThanOrEqual(dot.minX, status.accessibilityFrame.maxX)
            XCTAssertLessThanOrEqual(dot.maxX, year.accessibilityFrame.minX)
        }
    }

    func test_shouldPutNoDotGivenOnlyALanguage() throws {
        try withNodes(of: header(status: nil, year: "", communityRating: nil, seasonCount: 0)) { nodes in
            XCTAssertEqual(dots(in: nodes).count, 0)
        }
    }

    func test_shouldPutNoDotAtTheEndOfALineGivenTheRatingMovesToASecondLine() throws {
        let view = header(status: "Returning Series", language: nil, seasonCount: 0).environment(\.dynamicTypeSize, .accessibility3)

        try withNodes(of: view) { nodes in
            let year = try XCTUnwrap(nodes.first { $0.accessibilityLabel == "2024" })
            let rating = try XCTUnwrap(nodes.first { $0.accessibilityLabel?.hasPrefix("8.8") == true })
            XCTAssertGreaterThan(rating.accessibilityFrame.midY, year.accessibilityFrame.maxY)

            let dots = dots(in: nodes)
            XCTAssertEqual(dots.count, 1)
            for dot in dots {
                XCTAssertTrue(
                    nodes.contains { node in
                        node.accessibilityLabel == "2024" && node.accessibilityFrame.minX > dot.accessibilityFrame.maxX
                            && node.accessibilityFrame.minY < dot.accessibilityFrame.midY
                            && node.accessibilityFrame.maxY > dot.accessibilityFrame.midY
                    }
                )
            }
        }
    }

    func test_shouldKeepTheOverviewBelowTheLogoGivenAccessibilityTextSize() throws {
        let view = header(title: longTitle).environment(\.dynamicTypeSize, .accessibility3)

        try withNodes(of: view) { nodes in
            let logo = try XCTUnwrap(nodes.first { $0.accessibilityTraits.contains(.header) })
            let text = try XCTUnwrap(nodes.first { $0.accessibilityLabel == overview })
            XCTAssertGreaterThanOrEqual(text.accessibilityFrame.minY, logo.accessibilityFrame.maxY)
        }
    }

    private let overview = "Set in Utopian Piltover and the oppressed underground of Zaun, the story follows the origins of two iconic League of Legends champions and the power that will tear them apart."

    private let longTitle = "The Lord of the Rings: The Rings of Power and the Fellowship of the Ring"

    private func dots(in nodes: [NSObject]) -> [NSObject] {
        nodes.filter { $0.accessibilityLabel == "•" }
    }

    private func imageUrl() throws -> String {
        try flatImageUrl(.testImage, size: CGSize(width: 780, height: 1170))
    }

    private func logoUrl() throws -> String {
        try flatImageUrl(.testLogo, size: CGSize(width: 500, height: 200))
    }

    private func assertSnapshot(of view: some View, testName: String, file: StaticString = #file, line: UInt = #line) {
        view.appPreview()
            .assertSnapshot(layout: .defaultDevice, settleSystemSearch: true, file: file, line: line, testName: testName)
    }

    private func header(
        title: String = "Arcane",
        headerImageUrl: String? = nil,
        logoImageUrl: String? = nil,
        status: String? = "Returning",
        year: String = "2024",
        language: String? = "EN",
        communityRating: Double? = 8.8,
        seasonCount: Int = 2,
        imageHeight: CGFloat = 500
    ) -> some View {
        HeaderView(
            title: title,
            overview: overview,
            showMoreLabel: "Show more",
            showLessLabel: "Show less",
            headerImageUrl: headerImageUrl,
            logoImageUrl: logoImageUrl,
            status: status,
            year: year,
            language: language,
            communityRating: communityRating,
            communityVotes: 15000,
            seasonCount: seasonCount,
            seasonCountFormat: { count in count == 1 ? "\(count) Season" : "\(count) Seasons" },
            votesCountFormat: { "\($0) votes" },
            imageHeight: imageHeight
        )
    }
}
