import TvManiacTestTags
import XCTest

final class UpNextWatchDateTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_UpNext_MarksTheEpisodeFromTheDateSheetAndShowsTheNextOne() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.openTab(.progress)

        let row = app.element(UpNextTestTags.shared.episodeRow(showId: FixtureData.breakingBadId))
        XCTAssertTrue(row.waitForExistence(timeout: UITestTimeouts.screen), "Up Next never listed the show.")
        XCTAssertTrue(row.text(containing: "E02").exists, "Up Next did not start at episode 2.")

        let watchedButton = app.element(UpNextTestTags.shared.watchedButton(showId: FixtureData.breakingBadId))
        XCTAssertTrue(watchedButton.waitUntilHittable(timeout: UITestTimeouts.screen), "The check button was not hittable.")
        watchedButton.press(forDuration: 1.2)

        let justNow = app.element(WatchDateSelectionTestTags.shared.JUST_NOW)
        XCTAssertTrue(justNow.waitForExistence(timeout: UITestTimeouts.screen), "Holding the check button opened no date sheet.")
        let longAgo = app.element(WatchDateSelectionTestTags.shared.UNKNOWN_DATE)
        XCTAssertTrue(justNow.isSelected, "Just now was not selected when the sheet opened.")
        XCTAssertFalse(longAgo.isSelected, "Very long time ago was selected before a tap.")
        XCTAssertEqual(longAgo.value as? String, "Not selected", "VoiceOver has no value for a row that is not selected.")

        longAgo.tap()

        XCTAssertTrue(longAgo.isSelected, "A tap did not select Very long time ago.")
        XCTAssertFalse(justNow.isSelected, "Just now stayed selected.")

        let otherDate = app.element(WatchDateSelectionTestTags.shared.OTHER_DATE)
        otherDate.tap()
        let cancel = app.element(WatchDateSelectionTestTags.shared.PICKER_CANCEL)
        XCTAssertTrue(cancel.waitForExistence(timeout: UITestTimeouts.screen), "The date picker never opened.")
        XCTAssertTrue(cancel.isHittable, "The Cancel button of the date picker is off screen.")
        cancel.tap()
        XCTAssertTrue(longAgo.waitForExistence(timeout: UITestTimeouts.screen), "Cancel did not return to the options.")
        XCTAssertTrue(longAgo.isSelected, "Cancel changed the selected option.")

        otherDate.tap()
        let picked = app.element(WatchDateSelectionTestTags.shared.PICKER_CONFIRM)
        XCTAssertTrue(picked.waitForExistence(timeout: UITestTimeouts.screen), "The date picker never opened again.")
        picked.tap()
        XCTAssertTrue(otherDate.waitForExistence(timeout: UITestTimeouts.screen), "OK did not return to the options.")
        XCTAssertTrue(otherDate.isSelected, "OK did not select the picked date.")
        longAgo.tap()

        app.element(WatchDateSelectionTestTags.shared.CONFIRM).tap()

        XCTAssertTrue(
            row.text(containing: "E03").waitForExistence(timeout: UITestTimeouts.screen),
            "Up Next never showed the next episode."
        )
    }

    func test_UpNext_KeepsThePickedYearWhenTheDeviceUsesTheJapaneseCalendar() {
        let app = XCUIApplication.launchTvManiac(
            scenario: StubScenario.authenticatedTrakt,
            arguments: ["-AppleLocale", "en_US@calendar=japanese"]
        )
        app.openTab(.progress)

        let watchedButton = app.element(UpNextTestTags.shared.watchedButton(showId: FixtureData.breakingBadId))
        XCTAssertTrue(watchedButton.waitUntilHittable(timeout: UITestTimeouts.screen), "The check button was not hittable.")
        watchedButton.press(forDuration: 1.2)

        let otherDate = app.element(WatchDateSelectionTestTags.shared.OTHER_DATE)
        XCTAssertTrue(otherDate.waitForExistence(timeout: UITestTimeouts.screen), "Holding the check button opened no date sheet.")
        otherDate.tap()
        let confirm = app.element(WatchDateSelectionTestTags.shared.PICKER_CONFIRM)
        XCTAssertTrue(confirm.waitForExistence(timeout: UITestTimeouts.screen), "The date picker never opened.")
        confirm.tap()

        XCTAssertTrue(otherDate.waitForExistence(timeout: UITestTimeouts.screen), "OK did not return to the options.")
        let year = Calendar(identifier: .gregorian).component(.year, from: .now)
        XCTAssertTrue(otherDate.label.contains(" \(year)"), "The row shows \(otherDate.label), not the year \(year).")
    }
}

private extension XCUIElement {
    func text(containing text: String) -> XCUIElement {
        staticTexts.matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }
}
