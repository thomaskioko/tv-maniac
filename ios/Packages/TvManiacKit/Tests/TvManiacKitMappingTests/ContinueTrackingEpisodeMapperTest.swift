import Models
import TvManiac
@testable import TvManiacKit
import XCTest

final class ContinueTrackingEpisodeMapperTest: XCTestCase {
    func test_shouldKeepEachDetailGivenACardThatHasThemAll() {
        let card = model(
            badge: EpisodeCardBadge(type: .upNext, label: "Up Next"),
            airDate: "Nov 19, 2026",
            overview: "Walt and Jesse clean up.",
            runtime: "54m",
            rating: 8.2,
            isMarkPending: false
        ).toSwift()

        XCTAssertEqual(card.badge, SwiftEpisodeCardBadge(type: .upNext, label: "Up Next"))
        XCTAssertEqual(card.airDate, "Nov 19, 2026")
        XCTAssertEqual(card.overview, "Walt and Jesse clean up.")
        XCTAssertEqual(card.runtime, "54m")
        XCTAssertEqual(card.rating, 8.2)
        XCTAssertFalse(card.isMarkPending)
    }

    func test_shouldKeepNoDetailGivenACardThatHasNone() {
        let card = model().toSwift()

        XCTAssertNil(card.badge)
        XCTAssertNil(card.airDate)
        XCTAssertNil(card.overview)
        XCTAssertNil(card.runtime)
        XCTAssertNil(card.rating)
        XCTAssertNil(card.watchedLabel)
        XCTAssertFalse(card.isMarkPending)
    }

    func test_shouldShowAWatchedBadgeGivenAPendingMark() {
        let card = model(
            badge: EpisodeCardBadge(type: .watched, label: "Watched"),
            isMarkPending: true,
            watchedLabel: "Watched S01E01 · Pilot"
        ).toSwift()

        XCTAssertEqual(card.badge, SwiftEpisodeCardBadge(type: .watched, label: "Watched"))
        XCTAssertTrue(card.isMarkPending)
        XCTAssertEqual(card.watchedLabel, "Watched S01E01 · Pilot")
    }

    private func model(
        badge: EpisodeCardBadge? = nil,
        airDate: String? = nil,
        overview: String? = nil,
        runtime: String? = nil,
        rating: Double? = nil,
        isMarkPending: Bool = false,
        watchedLabel: String? = nil
    ) -> ContinueTrackingEpisodeModel {
        ContinueTrackingEpisodeModel(
            episodeId: 1,
            seasonId: 1,
            showId: 1,
            episodeNumber: 1,
            seasonNumber: 1,
            episodeNumberFormatted: "S01 | E01",
            episodeTitle: "Pilot",
            imageUrl: nil,
            isWatched: false,
            daysUntilAir: nil,
            hasAired: true,
            menuItems: [],
            badge: badge,
            airDate: airDate,
            overview: overview,
            runtime: runtime,
            rating: rating.map(KotlinDouble.init(value:)),
            isMarkPending: isMarkPending,
            watchedLabel: watchedLabel
        )
    }
}
