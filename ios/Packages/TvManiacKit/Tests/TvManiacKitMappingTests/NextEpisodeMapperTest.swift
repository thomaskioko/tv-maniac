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

    func test_shouldKeepTheNewSeasonTheTimeLeftAndTheVoiceOverTextOfAnUpNextRow() {
        let row = UpNextEpisodeUiModel(
            showId: 1,
            showName: "Breaking Bad",
            imageUrl: nil,
            showStatus: nil,
            showYear: nil,
            episodeId: 1,
            episodeName: "Seven Thirty-Seven",
            seasonId: 1,
            seasonNumber: 2,
            episodeNumber: 1,
            runtime: nil,
            overview: nil,
            firstAired: nil,
            seasonCount: 5,
            episodeCount: 13,
            watchedCount: 7,
            totalCount: 62,
            formattedEpisodeNumber: "S02E01",
            remainingEpisodes: 55,
            formattedRuntime: nil,
            contentDescription: "Breaking Bad, S02E01",
            isNewSeason: true,
            timeLeft: "43h left",
            rating: nil,
            voteCount: nil,
            menuItems: [],
            watchedLabel: nil
        ).toSwift()

        XCTAssertTrue(row.isNewSeason)
        XCTAssertEqual(row.timeLeft, "43h left")
        XCTAssertEqual(row.contentDescription, "Breaking Bad, S02E01")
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
