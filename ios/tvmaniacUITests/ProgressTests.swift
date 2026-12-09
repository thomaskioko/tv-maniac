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
}
