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
        let card = app.element(MoreShowsTestTags.shared.showCard(traktId: FixtureData.unstartedShowId))
        XCTAssertTrue(
            card.waitToAppear(timeout: UITestTimeouts.screen),
            "The Start Watching list never showed the show that the account saved and did not start."
        )
        XCTAssertEqual(card.label, "Test Unstarted Show, 2020, In your library")
    }

    func test_Discover_TrendingMoreOpensTheSectionPageAndItsChipsShowTheirRow() {
        let app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapMore(of: DiscoverTestTags.shared.ROW_KEY_TRENDING)

        let tags = SectionBrowseTestTags.shared
        let screen = app.awaitScreen(tags.SCREEN_TEST_TAG)
        XCTAssertTrue(
            screen.staticTexts["Trending Today"].waitToAppear(timeout: UITestTimeouts.screen),
            "The section page never showed the title of Trending."
        )
        XCTAssertTrue(
            app.element(tags.showCard(rowId: "all", showId: FixtureData.breakingBadId)).waitToAppear(timeout: UITestTimeouts.screen),
            "The section page never showed the trending show."
        )

        let chips = app.element(tags.CHIPS_TEST_TAG)
        let secondChip = app.buttons[tags.chip(rowId: "genre:\(FixtureData.secondGenreSlug)")]
        XCTAssertTrue(secondChip.waitToAppear(timeout: UITestTimeouts.screen), "The chips never showed the second genre.")
        let gap = app.element(tags.row(rowId: "all")).frame.minY - chips.frame.maxY
        secondChip.tap()
        let secondRow = app.element(tags.row(rowId: "genre:\(FixtureData.secondGenreSlug)"))
        XCTAssertTrue(secondRow.waitUntilHittable(timeout: UITestTimeouts.screen), "The page never showed the row of the second genre.")
        XCTAssertEqual(
            secondRow.frame.minY - chips.frame.maxY,
            gap,
            accuracy: 2,
            "The row of the second genre was not directly below the chips."
        )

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

    func test_Discover_ComingSoonMoreOpensTheMonthsAndTheListOfAMonth() throws {
        let app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        app.tapMore(of: DiscoverTestTags.shared.ROW_KEY_UPCOMING)

        let tags = SectionBrowseTestTags.shared
        let screen = app.awaitScreen(tags.SCREEN_TEST_TAG)
        XCTAssertTrue(screen.staticTexts["Coming Soon"].waitToAppear(timeout: UITestTimeouts.screen), "The page never showed its title.")
        XCTAssertTrue(screen.staticTexts["By month"].exists, "The page never showed its subtitle.")

        let calendar = Calendar(identifier: .gregorian)
        let firstOfMonth = try XCTUnwrap(calendar.dateInterval(of: .month, for: .now)?.start)
        let nextMonth = try XCTUnwrap(calendar.date(byAdding: .month, value: 1, to: firstOfMonth))
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyy-MM"
        let rowId = "month:\(formatter.string(from: nextMonth))"
        formatter.dateFormat = "MMMM"
        let monthName = formatter.string(from: nextMonth)

        app.buttons[tags.chip(rowId: rowId)].tap()
        let card = app.element(tags.showCard(rowId: rowId, showId: FixtureData.betterCallSaulId))
        XCTAssertTrue(card.waitToAppear(timeout: UITestTimeouts.screen), "The row of \(monthName) never showed its show.")
        XCTAssertEqual(card.label, "Better Call Saul, Starts \(monthName.prefix(3)) 1")

        app.buttons[tags.seeAll(rowId: rowId)].tap()
        app.awaitScreen(MoreShowsTestTags.shared.GRID_TEST_TAG)
        let listCard = app.element(MoreShowsTestTags.shared.showCard(traktId: FixtureData.betterCallSaulId))
        XCTAssertTrue(listCard.waitToAppear(timeout: UITestTimeouts.screen), "The list of \(monthName) never showed its show.")
        XCTAssertEqual(listCard.label, "Better Call Saul, Starts \(monthName.prefix(3)) 1")
        XCTAssertTrue(
            app.navigationBars.staticTexts.matching(NSPredicate(format: "label BEGINSWITH %@", monthName)).firstMatch.exists,
            "The list has no title with \(monthName)."
        )
        app.navigationBars.buttons.firstMatch.tap()

        app.awaitScreen(tags.SCREEN_TEST_TAG)
        app.buttons[tags.BACK_BUTTON_TEST_TAG].tap()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
    }

    func test_Discover_SectionPageKeepsTheChipOfTheTopRowAfterItsListIsClosed() {
        let app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        app.tapMore(of: DiscoverTestTags.shared.ROW_KEY_TRENDING)

        let tags = SectionBrowseTestTags.shared
        app.awaitScreen(tags.SCREEN_TEST_TAG)
        let topSeeAll = app.buttons[tags.seeAll(rowId: "genre:\(FixtureData.secondGenreSlug)")]
        let nextSeeAll = app.buttons[tags.seeAll(rowId: "genre:\(FixtureData.thirdGenreSlug)")]
        let topChip = app.buttons[tags.chip(rowId: "genre:\(FixtureData.secondGenreSlug)")]
        let chips = app.element(tags.CHIPS_TEST_TAG)
        XCTAssertTrue(chips.waitToAppear(timeout: UITestTimeouts.screen), "The section page never showed its chips.")
        for _ in 0 ..< 12 where !topSeeAll.exists || topSeeAll.frame.maxY > chips.frame.maxY {
            let start = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.7))
            let end = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.6))
            start.press(forDuration: 0.1, thenDragTo: end, withVelocity: .slow, thenHoldForDuration: 0.2)
        }
        XCTAssertTrue(topChip.isSelected, "The chip of the top row was not selected after the page moved.")

        nextSeeAll.tap()
        XCTAssertTrue(chips.waitToDisappear(timeout: UITestTimeouts.screen), "See All of the genre opened no list.")
        app.navigationBars.buttons.firstMatch.tap()

        app.awaitScreen(tags.SCREEN_TEST_TAG)
        XCTAssertTrue(topChip.waitToAppear(timeout: UITestTimeouts.screen), "The chip disappeared.")
        XCTAssertTrue(topChip.isSelected, "The page lost the chip of the top row after the list was closed.")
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
