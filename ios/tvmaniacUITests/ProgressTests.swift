import TvManiacTestTags
import XCTest

final class ProgressTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_Progress_ScrollsTheEmptyUpNextStateWhenSignedOut() {
        let app = XCUIApplication.launchTvManiac()
        app.openTab(.progress)

        XCTAssertTrue(
            app.scrollViews[UpNextTestTags.shared.EMPTY_STATE_TEST_TAG].waitForExistence(timeout: UITestTimeouts.screen),
            "The empty Up Next state was not in a scroll view, so pulling it down cannot start a refresh."
        )
    }

    func test_Progress_ShowsBothPagesWhenSignedOut() {
        let app = XCUIApplication.launchTvManiac()
        app.openTab(.progress)

        XCTAssertTrue(
            app.element(UpNextTestTags.shared.EMPTY_STATE_TEST_TAG).waitForExistence(timeout: UITestTimeouts.screen),
            "Up Next never showed its empty state for a signed out account."
        )

        app.buttons[ProgressTestTags.shared.CALENDAR_TAB].tap()
        app.awaitScreen(CalendarTestTags.shared.SCREEN_TEST_TAG)

        XCTAssertTrue(
            app.element(CalendarTestTags.shared.LOGGED_OUT_STATE_TEST_TAG)
                .waitForExistence(timeout: UITestTimeouts.screen),
            "The calendar never asked a signed out account to log in."
        )
    }

    func test_Progress_MarksTheSeasonFromTheRowMenuAfterAConfirmationWithTheCount() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitForExistence(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        row.press(forDuration: 1.2)

        let markSeason = app.buttons["Mark season watched"]
        XCTAssertTrue(markSeason.waitForExistence(timeout: UITestTimeouts.screen), "Holding the row opened no menu.")
        markSeason.tap()

        let message = app.element(EpisodeActionsTestTags.shared.CONFIRMATION_MESSAGE)
        XCTAssertTrue(message.waitForExistence(timeout: UITestTimeouts.screen), "No confirmation asked before the mark.")
        XCTAssertTrue(
            app.staticTexts["Mark 6 episodes as watched?"].waitForExistence(timeout: UITestTimeouts.screen),
            "The confirmation shows \(message.label), not the count of the unwatched episodes of season 1."
        )
    }
}
