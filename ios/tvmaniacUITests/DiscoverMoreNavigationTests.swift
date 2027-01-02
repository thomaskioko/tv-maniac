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

        let screen = app.awaitScreen(UpNextTestTags.shared.SCREEN_TEST_TAG)
        XCTAssertTrue(
            app.staticTexts["Up Next"].waitToAppear(timeout: UITestTimeouts.screen),
            "The Up Next list never showed its title."
        )
        XCTAssertTrue(
            app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The Up Next list never showed the episode of the show that the account is watching."
        )

        app.buttons[UpNextTestTags.shared.BACK_BUTTON_TEST_TAG].tap()

        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        XCTAssertTrue(
            screen.waitToDisappear(timeout: UITestTimeouts.screen),
            "The Up Next list stayed on screen after its back button was tapped."
        )
    }

    func test_Discover_UpNextListShowsTheErrorWhenARefreshFails() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapMore(of: DiscoverTestTags.shared.ROW_KEY_UP_NEXT)

        let screen = app.awaitScreen(UpNextTestTags.shared.SCREEN_TEST_TAG)
        XCTAssertTrue(
            app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The Up Next list never showed the episode of the show that the account is watching."
        )
        app.pullToRefresh(in: screen)

        let toast = app.element(DesignComponentTestTags.shared.SNACKBAR_TEST_TAG)
        XCTAssertTrue(
            toast.waitToAppear(timeout: UITestTimeouts.screen),
            "The Up Next list never showed the error of the refresh that failed."
        )
        XCTAssertTrue(
            toast.waitUntilHittable(timeout: UITestTimeouts.screen),
            "The error of the refresh that failed was covered by another view and could not take a tap."
        )
    }

    func test_Discover_StartWatchingMoreOpensTheStartWatchingList() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapMore(of: DiscoverTestTags.shared.ROW_KEY_START_WATCHING)

        app.awaitScreen(MoreShowsTestTags.shared.GRID_TEST_TAG)
        XCTAssertTrue(
            app.element(MoreShowsTestTags.shared.showCard(traktId: FixtureData.unstartedShowId))
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The Start Watching list never showed the show that the account saved and did not start."
        )
    }

    func test_Discover_TrendingMoreOpensTheSectionPageAndItsChipsShowTheirRow() {
        let app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapMore(of: DiscoverTestTags.shared.ROW_KEY_TRENDING)

        let tags = SectionBrowseTestTags.shared
        app.awaitScreen(tags.SCREEN_TEST_TAG)
        XCTAssertTrue(
            app.element(tags.showCard(rowId: "all", showId: FixtureData.breakingBadId)).waitToAppear(timeout: UITestTimeouts.screen),
            "The section page never showed the trending show."
        )

        let chips = app.element(tags.CHIPS_TEST_TAG)
        let lastChip = app.buttons[tags.chip(rowId: "genre:\(FixtureData.lastGenreSlug)")]
        XCTAssertTrue(lastChip.waitToAppear(timeout: UITestTimeouts.screen), "The chips never showed the last genre.")
        for _ in 0 ..< 5 where lastChip.frame.maxX > app.frame.maxX {
            chips.swipeLeft()
        }
        lastChip.tap()

        let row = app.element(tags.row(rowId: "genre:\(FixtureData.lastGenreSlug)"))
        XCTAssertTrue(
            row.waitToAppear(timeout: UITestTimeouts.screen) && row.waitUntilHittable(timeout: UITestTimeouts.screen),
            "The page never showed the row of the last genre."
        )
        XCTAssertGreaterThanOrEqual(row.frame.minY, chips.frame.maxY - 1, "The chips covered the row of the last genre.")
        XCTAssertTrue(lastChip.isSelected, "The chip of the last genre was not selected.")

        app.buttons[tags.BACK_BUTTON_TEST_TAG].tap()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
    }
}

private extension XCUIApplication {
    func tapMore(of rowKey: String, file: StaticString = #filePath, line: UInt = #line) {
        let button = element(DiscoverTestTags.shared.moreButton(rowKey: rowKey))
        for _ in 0 ..< 8 {
            let found = button.waitToAppear(timeout: UITestTimeouts.shortProbe)
            if found, button.isHittable {
                break
            }

            let scrollBack = found && button.frame.midY < frame.midY
            let start = coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))
            let end = coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: scrollBack ? 0.75 : 0.25))
            start.press(forDuration: 0.1, thenDragTo: end, withVelocity: .slow, thenHoldForDuration: 0.2)
        }
        XCTAssertTrue(
            button.exists && button.isHittable,
            "Discover never showed the See All button of the \(rowKey) row.",
            file: file,
            line: line
        )
        button.tap()
    }
}
