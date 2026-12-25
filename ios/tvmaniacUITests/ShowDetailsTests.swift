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

    func test_ShowDetails_SearchesTheCastListFromSeeAll() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        let sheet = app.openCastList()
        let actor = sheet.element(labelContaining: FixtureData.castName)
        let otherActor = sheet.element(labelContaining: FixtureData.otherCastName)
        XCTAssertTrue(
            actor.waitForExistence(timeout: UITestTimeouts.screen),
            "The cast list never listed \(FixtureData.castName)."
        )
        XCTAssertTrue(otherActor.exists, "The cast list never listed \(FixtureData.otherCastName).")

        let field = app.element(CastListTestTags.shared.SEARCH_FIELD_TEST_TAG)
        field.tap()
        field.typeText(FixtureData.castName)

        XCTAssertTrue(
            otherActor.waitForNonExistence(timeout: UITestTimeouts.screen),
            "Searching for \(FixtureData.castName) kept \(FixtureData.otherCastName)."
        )
        XCTAssertTrue(actor.exists, "Searching for \(FixtureData.castName) removed the row.")
        XCTAssertEqual(field.value as? String, FixtureData.castName)
    }

    func test_ShowDetails_KeepsTheCursorWhenTheCastQueryIsEditedInTheMiddle() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.openCastList()

        let field = app.element(CastListTestTags.shared.SEARCH_FIELD_TEST_TAG)
        field.tap()
        field.typeText("Paul")
        for _ in "Paul" {
            field.typeKey(.leftArrow, modifierFlags: [])
        }
        field.typeText("Aaron ")

        XCTAssertEqual(field.value as? String, FixtureData.castName)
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

private extension XCUIApplication {
    @discardableResult
    func openCastList(
        file: StaticString = #filePath,
        line: UInt = #line
    ) -> XCUIElement {
        openShowDetailsFromSearch(file: file, line: line)
        awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG, file: file, line: line)

        let seeAll = element(ShowDetailsTestTags.shared.CAST_SEE_ALL_BUTTON_TEST_TAG)
        XCTAssertTrue(
            seeAll.waitForExistence(timeout: UITestTimeouts.screen),
            "Show details never showed the See all button.",
            file: file,
            line: line
        )
        for _ in 0 ..< 10 where !seeAll.isHittable {
            swipeUp()
        }
        seeAll.tap()

        return awaitScreen(CastListTestTags.shared.SHEET_TEST_TAG, file: file, line: line)
    }
}

private extension XCUIElement {
    func element(labelContaining text: String) -> XCUIElement {
        descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }
}
