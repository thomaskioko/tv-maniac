import TvManiacTestTags
import XCTest

final class SearchTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Search_ShowsResultForTheStubbedQuery() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.buttons[DiscoverTestTags.shared.SEARCH_BUTTON_TEST_TAG].tap()
        app.awaitScreen(SearchTestTags.shared.SCREEN_TEST_TAG)

        let field = app.searchField()
        XCTAssertTrue(field.waitForExistence(timeout: UITestTimeouts.screen))
        field.tap()
        field.typeText(FixtureData.searchQuery)

        let result = app.element(SearchTestTags.shared.resultItem(traktId: FixtureData.breakingBadId))
        XCTAssertTrue(
            result.waitForExistence(timeout: UITestTimeouts.screen),
            "Searching for \(FixtureData.searchQuery) never showed a result from the saved responses."
        )
    }

    func test_Search_ShowsTheMostWatchedShowsGivenTheCategoryIsChosen() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.buttons[DiscoverTestTags.shared.SEARCH_BUTTON_TEST_TAG].tap()
        app.awaitScreen(SearchTestTags.shared.SCREEN_TEST_TAG)

        let filterButton = app.buttons[SearchTestTags.shared.FILTER_BUTTON_TEST_TAG]
        XCTAssertTrue(filterButton.waitForExistence(timeout: UITestTimeouts.screen))
        filterButton.tap()

        let mostWatched = app.buttons["Most Watched"]
        XCTAssertTrue(mostWatched.waitForExistence(timeout: UITestTimeouts.screen))
        mostWatched.tap()

        let show = app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", FixtureData.mostWatchedShowTitle)).firstMatch
        XCTAssertTrue(
            show.waitForExistence(timeout: UITestTimeouts.screen),
            "Choosing Most Watched never showed \(FixtureData.mostWatchedShowTitle) from the saved responses."
        )
    }
}
