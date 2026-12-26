import TvManiacTestTags
import XCTest

final class ShowDetailsTests: XCTestCase {
    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    func test_ShowDetails_ShowsSeasonsAndGoesBackToSearch() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.openShowDetailsFromSearch()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)

        XCTAssertTrue(
            app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1))
                .waitForExistence(timeout: UITestTimeouts.screen),
            "Show details never listed season 1. The app is not reading the saved responses."
        )

        let backButton = app.element(ShowDetailsTestTags.shared.BACK_BUTTON_TEST_TAG)
        XCTAssertTrue(
            backButton.waitForExistence(timeout: UITestTimeouts.screen),
            "Show details never showed its back button."
        )
        backButton.tap()

        app.awaitScreen(SearchTestTags.shared.SCREEN_TEST_TAG)
    }

    func test_ShowDetails_ShowsTheDirectorOnTheCrewTab() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.openShowDetailsFromSearch()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)

        let crewChip = app.element(ShowDetailsTestTags.shared.CREW_TAB_CHIP_TEST_TAG)
        XCTAssertTrue(
            crewChip.waitForExistence(timeout: UITestTimeouts.screen),
            "Show details never showed the Crew chip."
        )
        for _ in 0 ..< 10 where !crewChip.isHittable {
            app.swipeUp()
        }
        crewChip.tap()

        let director = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", FixtureData.directorName))
            .firstMatch
        XCTAssertTrue(
            director.waitForExistence(timeout: UITestTimeouts.screen),
            "The Crew tab never listed \(FixtureData.directorName)."
        )
    }

    func test_SeasonDetails_ShowsTheUnairedMessage() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.unairedSeason)
        app.openShowDetailsFromSearch()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        app.buttons["Track"].firstMatch.tap()
        app.dismissNotificationRationaleIfPresent()
        XCTAssertTrue(
            app.buttons["Stop Tracking"].firstMatch.waitForExistence(timeout: UITestTimeouts.screen),
            "Show details never showed that the show is tracked."
        )

        app.element(ShowDetailsTestTags.shared.REFRESH_BUTTON_TEST_TAG).tap()
        let loadError = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH %@", "Couldn't load")).firstMatch
        XCTAssertFalse(
            loadError.waitForExistence(timeout: UITestTimeouts.refresh),
            "Show details shows an error for a season that has not aired."
        )

        let seasonChip = app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 2))
        XCTAssertTrue(
            seasonChip.waitForExistence(timeout: UITestTimeouts.screen),
            "Show details never listed season 2."
        )
        seasonChip.tap()

        let unairedMessage = app.element(SeasonDetailsTestTags.shared.UNAIRED_MESSAGE_TEST_TAG)
        XCTAssertTrue(
            unairedMessage.waitForExistence(timeout: UITestTimeouts.screen),
            "Season details never said that the season has not aired."
        )
        XCTAssertFalse(
            app.buttons["Retry"].waitForExistence(timeout: UITestTimeouts.refresh),
            "Season details shows an error for a season that has not aired."
        )
        XCTAssertTrue(unairedMessage.exists, "The message went away after the season loaded.")
    }

    func test_SeasonDetails_ClosesTheImageGallery() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.openShowDetailsFromSearch()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1)).tap()
        let rateButton = app.element(SeasonDetailsTestTags.shared.RATE_BUTTON_TEST_TAG)
        XCTAssertTrue(
            rateButton.waitForExistence(timeout: UITestTimeouts.screen),
            "Season details never opened."
        )

        app.staticTexts.matching(NSPredicate(format: "label ENDSWITH 'Images'")).firstMatch.tap()
        let closeButton = app.buttons["Dismiss"]
        XCTAssertTrue(
            closeButton.waitForExistence(timeout: UITestTimeouts.screen),
            "The image gallery never showed its close button."
        )
        closeButton.tap()

        XCTAssertTrue(
            closeButton.waitForNonExistence(timeout: UITestTimeouts.screen),
            "The image gallery stayed open."
        )
        XCTAssertTrue(rateButton.isHittable, "Season details is not back on screen.")
    }
}
