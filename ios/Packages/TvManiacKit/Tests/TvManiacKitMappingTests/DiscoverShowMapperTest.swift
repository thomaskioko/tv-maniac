import Models
import TvManiac
@testable import TvManiacKit
import XCTest

final class DiscoverShowMapperTest: XCTestCase {
    func test_shouldKeepTheLogoAndTheHeaderImageGivenAShowThatHasThem() {
        let show = DiscoverShow(
            showId: 1,
            tmdbId: 1,
            title: "Loki",
            posterImageUrl: "poster.jpg",
            inLibrary: false,
            overView: nil,
            logoImageUrl: "logo.png",
            headerImageUrl: "header.jpg"
        ).toSwift()

        XCTAssertEqual(show.logoUrl, "logo.png")
        XCTAssertEqual(show.headerImageUrl, "header.jpg")
    }
}
