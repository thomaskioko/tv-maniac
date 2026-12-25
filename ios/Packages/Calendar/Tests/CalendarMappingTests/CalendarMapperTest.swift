import Calendar
import CalendarUI
import TvManiac
import XCTest

final class CalendarMapperTest: XCTestCase {
    func test_should_keep_episode_given_it_has_no_id() {
        let dateGroup = CalendarDateGroup(
            dateLabel: "Today, Jan 31, 2026",
            episodes: [
                CalendarEpisodeItem(
                    showId: 1,
                    episodeId: nil,
                    showTitle: "Severance",
                    posterUrl: nil,
                    episodeInfo: "S02E01",
                    airTime: "03:00",
                    network: nil,
                    additionalEpisodesCount: 0,
                    overview: nil,
                    rating: nil,
                    votes: nil,
                    runtime: nil,
                    formattedAirDate: nil,
                    seasonId: nil,
                    seasonNumber: 2,
                    episodeNumber: 1,
                    isWatched: false,
                    hasAired: true,
                    isShowFollowed: true,
                    menuItems: []
                ),
            ]
        )

        let episodes = dateGroup.toSwift().episodes

        XCTAssertEqual(episodes.map(\.showTitle), ["Severance"])
        XCTAssertEqual(episodes.map(\.episodeId), [nil])
    }
}
