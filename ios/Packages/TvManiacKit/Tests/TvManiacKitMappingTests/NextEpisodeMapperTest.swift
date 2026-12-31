import Models
import TvManiac
@testable import TvManiacKit
import XCTest

final class NextEpisodeMapperTest: XCTestCase {
    func test_shouldKeepTheAirDateAndTheGreenTextGivenAMarkedCard() {
        let card = model(airDate: "Nov 19, 2026", watchedLabel: "Watched S1E1 · Pilot").toSwift()

        XCTAssertEqual(card.airDate, "Nov 19, 2026")
        XCTAssertEqual(card.watchedLabel, "Watched S1E1 · Pilot")
    }

    func test_shouldKeepNoAirDateAndNoGreenTextGivenACardThatHasNone() {
        let card = model().toSwift()

        XCTAssertNil(card.airDate)
        XCTAssertNil(card.watchedLabel)
    }

    func test_shouldShowTheCardStyleOfDiscover() {
        XCTAssertEqual(DiscoverCardStyle.detailed.toSwift(), .detailed)
        XCTAssertEqual(DiscoverCardStyle.compact.toSwift(), .compact)
        XCTAssertEqual(DiscoverCardStyle.poster.toSwift(), .poster)
    }

    private func model(airDate: String? = nil, watchedLabel: String? = nil) -> NextEpisodeUiModel {
        NextEpisodeUiModel(
            showId: 1,
            showName: "Breaking Bad",
            imageUrl: nil,
            episodeId: 1,
            episodeTitle: "Pilot",
            episodeNumberFormatted: "S1E1",
            seasonId: 1,
            seasonNumber: 1,
            episodeNumber: 1,
            runtime: nil,
            overview: "",
            isNew: false,
            rating: nil,
            voteCount: nil,
            airDate: airDate,
            watchedLabel: watchedLabel
        )
    }
}
