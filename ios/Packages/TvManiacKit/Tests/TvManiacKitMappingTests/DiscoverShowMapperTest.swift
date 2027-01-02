import Models
import TvManiac
@testable import TvManiacKit
import XCTest

final class DiscoverShowMapperTest: XCTestCase {
    func test_shouldKeepTheScoreAndTheDateAndTheLogoAndTheHeaderImageGivenAShowThatHasThem() {
        let show = DiscoverShow(
            showId: 1,
            tmdbId: 1,
            title: "Loki",
            posterImageUrl: "poster.jpg",
            inLibrary: false,
            score: 7.5,
            date: "Jan 15",
            overView: nil,
            logoImageUrl: "logo.png",
            headerImageUrl: "header.jpg"
        ).toSwift()

        XCTAssertEqual(show.score, 7.5)
        XCTAssertEqual(show.date, "Jan 15")
        XCTAssertEqual(show.logoUrl, "logo.png")
        XCTAssertEqual(show.headerImageUrl, "header.jpg")
    }
}
