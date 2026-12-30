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
            app.scrollViews[UpNextTestTags.shared.EMPTY_STATE_TEST_TAG].waitToAppear(timeout: UITestTimeouts.screen),
            "The empty Up Next state was not in a scroll view, so pulling it down cannot start a refresh."
        )
    }

    func test_Progress_ShowsBothPagesWhenSignedOut() {
        let app = XCUIApplication.launchTvManiac()
        app.openTab(.progress)

        XCTAssertTrue(
            app.element(UpNextTestTags.shared.EMPTY_STATE_TEST_TAG).waitToAppear(timeout: UITestTimeouts.screen),
            "Up Next never showed its empty state for a signed out account."
        )

        app.buttons[ProgressTestTags.shared.CALENDAR_TAB].tap()
        app.awaitScreen(CalendarTestTags.shared.SCREEN_TEST_TAG)

        XCTAssertTrue(
            app.element(CalendarTestTags.shared.LOGGED_OUT_STATE_TEST_TAG)
                .waitToAppear(timeout: UITestTimeouts.screen),
            "The calendar never asked a signed out account to log in."
        )
    }

    func test_Progress_OpensTheEpisodeScreenFromThePosterOfAnUpNextRow() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitForExistence(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        XCTAssertTrue(
            app.activityIndicators.firstMatch.waitForNonExistence(timeout: UITestTimeouts.launch),
            "The first sync never ended."
        )
        row.coordinate(withNormalizedOffset: CGVector(dx: 0.15, dy: 0.5)).tap()

        app.assertEpisodeScreen(title: FixtureData.secondEpisodeTitle)
    }

    func test_Progress_CoversAMarkedRowInGreenAndThenShowsTheNextEpisode() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        XCTAssertTrue(row.text(containing: "E02").exists, "Up Next did not start at episode 2.")
        XCTAssertTrue(
            app.activityIndicators.firstMatch.waitForNonExistence(timeout: UITestTimeouts.launch),
            "The first sync never ended."
        )

        let watchedButton = app.element(UpNextTestTags.shared.watchedButton(showId: FixtureData.breakingBadId))
        XCTAssertTrue(watchedButton.waitUntilHittable(timeout: UITestTimeouts.screen), "The check button was not hittable.")
        watchedButton.doubleTap()

        let watchedRow = app.element(
            EpisodeActionsTestTags.shared.watchedRow(episodeId: FixtureData.breakingBadSecondEpisodeId)
        )
        XCTAssertTrue(watchedRow.pollForExistence(timeout: UITestTimeouts.screen), "The marked row never turned green.")
        XCTAssertTrue(
            row.text(containing: "E03").waitToAppear(timeout: UITestTimeouts.screen),
            "Two taps on the check button did not end at episode 3."
        )
    }

    func test_Progress_IgnoresATapAndAHoldOnAGreenRow() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        XCTAssertTrue(
            app.activityIndicators.firstMatch.waitForNonExistence(timeout: UITestTimeouts.launch),
            "The first sync never ended."
        )

        let watchedButton = app.element(UpNextTestTags.shared.watchedButton(showId: FixtureData.breakingBadId))
        XCTAssertTrue(watchedButton.waitUntilHittable(timeout: UITestTimeouts.screen), "The check button was not hittable.")
        let rowCenter = app.coordinate(withNormalizedOffset: .zero)
            .withOffset(CGVector(dx: row.frame.midX, dy: row.frame.midY))
        watchedButton.tap()

        let watchedRow = app.element(
            EpisodeActionsTestTags.shared.watchedRow(episodeId: FixtureData.breakingBadSecondEpisodeId)
        )
        XCTAssertTrue(watchedRow.pollForExistence(timeout: UITestTimeouts.screen), "The marked row never turned green.")
        rowCenter.tap()
        rowCenter.press(forDuration: 0.8)

        XCTAssertFalse(
            app.buttons["Mark season watched"].waitForExistence(timeout: UITestTimeouts.shortProbe),
            "Holding the green row opened its menu."
        )
        XCTAssertTrue(
            row.text(containing: "E03").waitUntilHittable(timeout: UITestTimeouts.screen),
            "A tap on the green row left Up Next."
        )
    }

    func test_Progress_MarksTheSeasonFromTheRowMenuAfterAConfirmationWithTheCount() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        row.press(forDuration: 1.2)

        let markSeason = app.buttons["Mark season watched"]
        XCTAssertTrue(markSeason.waitToAppear(timeout: UITestTimeouts.screen), "Holding the row opened no menu.")
        markSeason.tap()

        let message = app.element(EpisodeActionsTestTags.shared.CONFIRMATION_MESSAGE)
        XCTAssertTrue(message.waitToAppear(timeout: UITestTimeouts.screen), "No confirmation asked before the mark.")
        XCTAssertTrue(
            app.staticTexts["Mark 6 episodes as watched?"].waitToAppear(timeout: UITestTimeouts.screen),
            "The confirmation shows \(message.label), not the count of the unwatched episodes of season 1."
        )
    }
}
