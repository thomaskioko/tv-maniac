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

        app.buttons["Clear Text"].tap()
        XCTAssertTrue(
            otherActor.waitForExistence(timeout: UITestTimeouts.screen),
            "Clearing the search did not bring \(FixtureData.otherCastName) back."
        )

        field.typeText("\n")
        let list = app.element(CastListTestTags.shared.LIST_TEST_TAG)
        list.swipeUp()
        list.swipeUp()
        XCTAssertFalse(otherActor.exists && otherActor.isHittable, "The cast list did not scroll.")

        app.element(CastListTestTags.shared.CREW_TAB_CHIP_TEST_TAG).tap()
        let firstCrewRow = app.element(CastListTestTags.shared.row(personId: FixtureData.firstCrewId))
        XCTAssertTrue(
            firstCrewRow.waitForExistence(timeout: UITestTimeouts.screen) && firstCrewRow.isHittable,
            "The Crew tab did not start at its first row."
        )
        XCTAssertTrue(
            sheet.element(labelContaining: FixtureData.directorName).exists,
            "The Crew tab never listed \(FixtureData.directorName)."
        )

        app.element(CastListTestTags.shared.CLOSE_BUTTON_TEST_TAG).tap()
        XCTAssertTrue(sheet.waitForNonExistence(timeout: UITestTimeouts.screen), "The sheet stayed open.")
        XCTAssertTrue(
            app.element(ShowDetailsTestTags.shared.CAST_SEE_ALL_BUTTON_TEST_TAG).isHittable,
            "Show details is not back on screen."
        )
    }

    func test_ShowDetails_ScrollsTheCastListControlsAwayAtAnAccessibilityTextSize() {
        let app = XCUIApplication.launchTvManiac(
            scenario: StubScenario.search,
            arguments: ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXXL"]
        )
        let sheet = app.openCastList()

        let field = app.element(CastListTestTags.shared.SEARCH_FIELD_TEST_TAG)
        let close = app.element(CastListTestTags.shared.CLOSE_BUTTON_TEST_TAG)
        field.tap()
        field.typeText(String(FixtureData.castName.prefix(1)))
        XCTAssertTrue(
            close.waitForNonExistence(timeout: UITestTimeouts.shortProbe) || !close.isHittable,
            "The search field did not move to the top while typing."
        )
        field.typeText(String(FixtureData.castName.dropFirst()))

        XCTAssertEqual(field.value as? String, FixtureData.castName)
        XCTAssertTrue(field.isHittable, "The search field left the screen while typing.")
        XCTAssertTrue(app.keyboards.firstMatch.exists, "The search field lost its focus while typing.")

        app.buttons["Clear Text"].tap()
        field.typeText("\n")
        sheet.swipeUp()
        sheet.swipeUp()

        XCTAssertFalse(close.exists && close.isHittable, "The header did not scroll with the rows.")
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

    func test_ShowDetails_OpensThePersonSheetFromACastCard() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.openShowDetailsFromSearch()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)

        app.tapAfterScrolling(app.button(labelContaining: FixtureData.castName))

        let sheet = app.awaitPersonSheet(name: FixtureData.castName)
        sheet.assertText("label CONTAINS %@", FixtureData.castRole)
        sheet.assertText("label CONTAINS %@", FixtureData.castEpisodes)
        sheet.assertText("label BEGINSWITH 'Born' AND label CONTAINS %@", FixtureData.personBirthPlace)
        sheet.assertText("label CONTAINS %@", FixtureData.personBiography)
        app.element(PersonSheetTestTags.shared.CLOSE_BUTTON_TEST_TAG).tap()
        XCTAssertTrue(sheet.waitForNonExistence(timeout: UITestTimeouts.screen), "The person sheet stayed open.")
    }

    func test_ShowDetails_OpensThePersonSheetFromTheCastRowAndTheCrewRow() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.openShowDetailsFromSearch()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)

        app.tapAfterScrolling(app.element(ShowDetailsTestTags.shared.CAST_LIST_STYLE_BUTTON_TEST_TAG))
        app.tapAfterScrolling(app.button(labelContaining: FixtureData.castName))

        let sheet = app.awaitPersonSheet(name: FixtureData.castName)
        app.element(PersonSheetTestTags.shared.CLOSE_BUTTON_TEST_TAG).tap()
        XCTAssertTrue(sheet.waitForNonExistence(timeout: UITestTimeouts.screen), "The person sheet stayed open.")

        app.tapAfterScrolling(app.element(ShowDetailsTestTags.shared.CREW_TAB_CHIP_TEST_TAG))
        app.tapAfterScrolling(app.button(labelContaining: FixtureData.directorName))

        app.awaitPersonSheet(name: FixtureData.directorName)
    }

    func test_ShowDetails_ReplacesTheCastListWithThePersonSheet() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        let castList = app.openCastList()
        let field = app.element(CastListTestTags.shared.SEARCH_FIELD_TEST_TAG)
        field.tap()
        field.typeText(FixtureData.castName)

        let row = castList.buttons.matching(NSPredicate(format: "label CONTAINS %@", FixtureData.castName)).firstMatch
        XCTAssertTrue(row.waitForExistence(timeout: UITestTimeouts.screen), "The cast list row is not a button.")
        row.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.5)).tap()

        let sheet = app.awaitPersonSheet(name: FixtureData.castName)
        XCTAssertTrue(castList.waitForNonExistence(timeout: UITestTimeouts.screen), "The cast list stayed open.")
        XCTAssertTrue(
            app.keyboards.firstMatch.waitForNonExistence(timeout: UITestTimeouts.screen),
            "The keyboard stayed open."
        )
        XCTAssertFalse(sheet.waitForNonExistence(timeout: 3), "The person sheet closed by itself.")

        app.element(PersonSheetTestTags.shared.CLOSE_BUTTON_TEST_TAG).tap()
        XCTAssertTrue(sheet.waitForNonExistence(timeout: UITestTimeouts.screen), "The person sheet stayed open.")
        XCTAssertTrue(
            app.element(ShowDetailsTestTags.shared.CAST_SEE_ALL_BUTTON_TEST_TAG).waitUntilHittable(timeout: UITestTimeouts.screen),
            "Show details is not back on screen."
        )
    }

    func test_ShowDetails_OpensAnOtherShowFromThePersonSheet() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.openShowDetailsFromSearch()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        app.tapAfterScrolling(app.button(labelContaining: FixtureData.castName))
        let sheet = app.awaitPersonSheet(name: FixtureData.castName)

        let otherShow = app.element(PersonSheetTestTags.shared.show(showTmdbId: FixtureData.personOtherShowId))
        XCTAssertTrue(otherShow.waitForExistence(timeout: UITestTimeouts.screen), "The sheet listed no other show.")
        XCTAssertEqual(otherShow.label, "Mad Men, Lane Pryce", "The show card is not read as one element.")
        app.tapAfterScrolling(otherShow)

        XCTAssertTrue(sheet.waitForNonExistence(timeout: UITestTimeouts.screen), "The person sheet stayed open.")
        let backButton = app.element(ShowDetailsTestTags.shared.BACK_BUTTON_TEST_TAG)
        XCTAssertTrue(backButton.waitUntilHittable(timeout: UITestTimeouts.screen), "The other show did not open.")
        XCTAssertTrue(
            app.staticTexts[FixtureData.personOtherShowTitle].waitForExistence(timeout: UITestTimeouts.screen),
            "The show that opened is not \(FixtureData.personOtherShowTitle)."
        )
        backButton.tap()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        XCTAssertFalse(
            app.element(SearchTestTags.shared.SCREEN_TEST_TAG).waitForExistence(timeout: UITestTimeouts.shortProbe),
            "The other show did not open on top of the first one."
        )
    }

    func test_ShowDetails_OpensThePersonSheetFromACrewRowOfTheCastList() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        let castList = app.openCastList()
        app.element(CastListTestTags.shared.CREW_TAB_CHIP_TEST_TAG).tap()

        app.tapAfterScrolling(
            castList.buttons.matching(NSPredicate(format: "label CONTAINS %@", FixtureData.directorName)).firstMatch
        )

        app.awaitPersonSheet(name: FixtureData.directorName)
    }

    func test_SeasonDetails_OpensThePersonSheetFromACastCard() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.search)
        app.openShowDetailsFromSearch()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1)).tap()
        XCTAssertTrue(
            app.element(SeasonDetailsTestTags.shared.RATE_BUTTON_TEST_TAG).waitForExistence(timeout: UITestTimeouts.screen),
            "Season details never opened."
        )

        app.tapAfterScrolling(app.button(labelContaining: FixtureData.castName))

        app.awaitPersonSheet(name: FixtureData.castName)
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

        let refreshButton = app.element(ShowDetailsTestTags.shared.REFRESH_BUTTON_TEST_TAG)
        XCTAssertTrue(
            refreshButton.wait(for: \.isEnabled, toEqual: true, timeout: UITestTimeouts.refresh),
            "The refresh button never became ready after the first load."
        )
        XCTAssertEqual(refreshButton.label, "Refresh")
        refreshButton.tap()
        let loadError = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH %@", "Couldn't load")).firstMatch
        XCTAssertFalse(
            loadError.waitForExistence(timeout: UITestTimeouts.refresh),
            "Show details shows an error for a season that has not aired."
        )
        XCTAssertTrue(
            refreshButton.wait(for: \.isEnabled, toEqual: true, timeout: UITestTimeouts.refresh),
            "The refresh button never became ready again after the refresh."
        )
        XCTAssertEqual(refreshButton.label, "Refresh")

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

private extension XCUIApplication {
    func button(labelContaining text: String) -> XCUIElement {
        buttons.matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }

    func tapAfterScrolling(
        _ element: XCUIElement,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        _ = element.waitForExistence(timeout: UITestTimeouts.shortProbe)
        for _ in 0 ..< 10 where !(element.exists && element.isHittable) {
            swipeUp()
        }
        XCTAssertTrue(element.exists && element.isHittable, "\(element) never came on screen.", file: file, line: line)
        element.tap()
    }

    @discardableResult
    func awaitPersonSheet(
        name expectedName: String,
        file: StaticString = #filePath,
        line: UInt = #line
    ) -> XCUIElement {
        let sheet = awaitScreen(PersonSheetTestTags.shared.SHEET_TEST_TAG, file: file, line: line)
        let name = element(PersonSheetTestTags.shared.NAME_TEST_TAG)
        XCTAssertTrue(
            name.waitForExistence(timeout: UITestTimeouts.screen),
            "The person sheet never showed a name.",
            file: file,
            line: line
        )
        XCTAssertEqual(name.label, expectedName, file: file, line: line)
        return sheet
    }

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
    func assertText(
        _ format: String,
        _ value: String,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let text = staticTexts.matching(NSPredicate(format: format, value)).firstMatch
        XCTAssertTrue(
            text.waitForExistence(timeout: UITestTimeouts.screen),
            "No text matched \(format) with \(value).",
            file: file,
            line: line
        )
    }

    func element(labelContaining text: String) -> XCUIElement {
        descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }
}
