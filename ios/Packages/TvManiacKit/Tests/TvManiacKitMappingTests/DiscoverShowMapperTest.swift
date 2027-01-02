import Models
import TvManiac
@testable import TvManiacKit
import XCTest

final class DiscoverShowMapperTest: XCTestCase {
    func test_shouldKeepTheScoreAndTheLogoAndTheHeaderImageGivenAShowThatHasThem() {
        let show = DiscoverShow(
            showId: 1,
            tmdbId: 1,
            title: "Loki",
            posterImageUrl: "poster.jpg",
            inLibrary: false,
            score: 7.5,
            overView: nil,
            logoImageUrl: "logo.png",
            headerImageUrl: "header.jpg"
        ).toSwift()

        XCTAssertEqual(show.score, 7.5)
        XCTAssertEqual(show.logoUrl, "logo.png")
        XCTAssertEqual(show.headerImageUrl, "header.jpg")
    }
}
