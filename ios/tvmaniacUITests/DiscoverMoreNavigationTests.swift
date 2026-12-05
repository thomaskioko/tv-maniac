import TvManiacTestTags
import XCTest

final class DiscoverMoreNavigationTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Discover_UpNextMoreOpensTheUpNextList() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapMore(of: DiscoverTestTags.shared.ROW_KEY_UP_NEXT)

        app.awaitScreen(UpNextTestTags.shared.SCREEN_TEST_TAG)
        XCTAssertTrue(
            app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
                .waitForExistence(timeout: UITestTimeouts.screen),
            "The Up Next list never showed the episode of the show that the account is watching."
        )
    }

    func test_Discover_StartWatchingMoreOpensTheStartWatchingList() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapMore(of: DiscoverTestTags.shared.ROW_KEY_START_WATCHING)

        app.awaitScreen(MoreShowsTestTags.shared.GRID_TEST_TAG)
        XCTAssertTrue(
            app.element(MoreShowsTestTags.shared.showCard(traktId: FixtureData.unstartedShowId))
                .waitForExistence(timeout: UITestTimeouts.screen),
            "The Start Watching list never showed the show that the account saved and did not start."
        )
    }
}

private extension XCUIApplication {
    func tapMore(of rowKey: String, file: StaticString = #filePath, line: UInt = #line) {
        let button = element(DiscoverTestTags.shared.moreButton(rowKey: rowKey))
        var swipes = 0
        while !(button.waitForExistence(timeout: UITestTimeouts.shortProbe) && button.isHittable), swipes < 8 {
            swipeUp()
            swipes += 1
        }
        XCTAssertTrue(
            button.exists && button.isHittable,
            "Discover never showed the More button of the \(rowKey) row.",
            file: file,
            line: line
        )
        button.tap()
    }
}
