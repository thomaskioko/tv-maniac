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
                .waitToAppear(timeout: UITestTimeouts.screen),
            "Show details never listed season 1. The app is not reading the saved responses."
        )

        let backButton = app.element(ShowDetailsTestTags.shared.BACK_BUTTON_TEST_TAG)
        XCTAssertTrue(
            backButton.waitToAppear(timeout: UITestTimeouts.screen),
            "Show details never showed its back button."
        )
        backButton.tap()

        app.awaitScreen(SearchTestTags.shared.SCREEN_TEST_TAG)
    }

    func test_ShowDetails_ShowsTheStreamFreeAndAdOffersBelowTheHeaderButtons() {
        let app = XCUIApplication.launchShowDetails(arguments: ["-AppleLocale", "en_US"])
        let row = app.element(ShowDetailsTestTags.shared.WATCH_PROVIDERS_SECTION_TEST_TAG)
        XCTAssertTrue(
            row.waitToAppear(timeout: UITestTimeouts.screen),
            "Show details has no row of watch providers."
        )

        let card = row.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@", "Pluto TV, Free or With Ads"))
            .firstMatch
        XCTAssertTrue(card.waitToAppear(timeout: UITestTimeouts.screen), "No card says that Pluto TV is free or has ads.")
        let streamCard = row.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@", "fuboTV, Stream"))
            .firstMatch
        XCTAssertTrue(streamCard.waitToAppear(timeout: UITestTimeouts.screen), "No card says that fuboTV streams the show.")
        XCTAssertFalse(
            app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", "Apple TV Store")).firstMatch.exists,
            "A service that only rents or sells the show has a card."
        )

        XCTAssertGreaterThan(card.frame.minY, app.buttons["Add To List"].firstMatch.frame.maxY)
        XCTAssertLessThan(card.frame.maxY, app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1)).frame.minY)
    }

    func test_ShowDetails_TintsThePageWithTheColorOfItsImage() {
        let app = XCUIApplication.launchShowDetails()

        app.awaitLeftEdgePixel(closeTo: [0xE6E6E6, 0x1A1A1A], message: "the gray tint of the stub image")
    }

    func test_ShowDetails_ReadsTheTitleOfTheSavedShowAsAHeading() throws {
        let app = XCUIApplication.launchShowDetails()

        let title = app.staticTexts[FixtureData.breakingBadTitle].firstMatch
        XCTAssertTrue(
            title.waitToAppear(timeout: UITestTimeouts.screen),
            "Show details never read the title of the show."
        )
        let snapshot = try XCTUnwrap(title.snapshot() as? NSObject)
        let traits = try XCTUnwrap(snapshot.value(forKey: "traits") as? UInt64)
        XCTAssertNotEqual(traits & UIAccessibilityTraits.header.rawValue, 0, "The title is not a heading. Its traits are \(traits).")
    }

    func test_ShowDetails_OpensTheEpisodeScreenFromAContinueTrackingCard() {
        let app = XCUIApplication.launchTvManiac(scenario: StubScenario.authenticatedTrakt)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        app.tapAfterScrolling(app.element(DiscoverTestTags.shared.showCard(
            rowKey: DiscoverRow.trending.key,
            traktId: FixtureData.breakingBadId
        )))
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)

        let card = app.button(labelContaining: FixtureData.secondEpisodeTitle)
        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The cards never stopped scrolling.")
        app.tapAfterScrolling(card)

        app.assertEpisodeScreen(title: FixtureData.secondEpisodeTitle)

        app.element(EpisodeDetailsTestTags.shared.BACK_BUTTON_TEST_TAG).tap()

        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        XCTAssertTrue(
            app.element(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG).waitToDisappear(timeout: UITestTimeouts.screen),
            "One tap on the card opened the episode screen twice."
        )
    }

    func test_ShowDetails_MarksTheEpisodeFromTheCheckButtonOfAContinueTrackingCard() {
        let app = XCUIApplication.launchTvManiac(
            scenario: StubScenario.authenticatedTrakt,
            environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"]
        )
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        app.tapAfterScrolling(app.element(DiscoverTestTags.shared.showCard(
            rowKey: DiscoverRow.trending.key,
            traktId: FixtureData.breakingBadId
        )))
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        app.tapAfterScrolling(app.element(ShowDetailsTestTags.shared.CONTINUE_TRACKING_CARD_STYLE_BUTTON_TEST_TAG))

        let row = app.element(ShowDetailsTestTags.shared.CONTINUE_TRACKING_SECTION_TEST_TAG)
            .descendants(matching: .any)
            .matching(identifier: ShowDetailsTestTags.shared.CONTINUE_TRACKING_LIST_TEST_TAG)
            .firstMatch
        let checkButton = row.descendants(matching: .any)
            .matching(identifier: ShowDetailsTestTags.shared.continueTrackingCard(
                episodeId: FixtureData.breakingBadSecondEpisodeId
            ))
            .descendants(matching: .button)
            .matching(identifier: ShowDetailsTestTags.shared.continueTrackingMarkWatchedButton(
                episodeId: FixtureData.breakingBadSecondEpisodeId
            ))
            .firstMatch
        XCTAssertTrue(checkButton.waitToStopMoving(timeout: UITestTimeouts.screen), "The cards never stopped scrolling.")
        app.tapAfterScrolling(checkButton)

        let nextCard = app.continueTrackingCard(FixtureData.breakingBadThirdEpisodeId)
        XCTAssertTrue(
            nextCard.waitToReachTheMargin(timeout: UITestTimeouts.screen),
            "The row did not move to the next episode. Its card is at \(nextCard.frame.minX)."
        )
        XCTAssertTrue(checkButton.isSelected, "The check button did not mark the episode.")
        XCTAssertFalse(
            app.element(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG).waitToAppear(timeout: UITestTimeouts.refresh),
            "A tap on the check button opened the episode screen."
        )
    }

    func test_ShowDetails_StopsWithACardAtTheMarginGivenTheContinueTrackingRowIsDragged() {
        let app = XCUIApplication.launchTvManiac(
            scenario: StubScenario.authenticatedTrakt,
            environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"]
        )
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        app.tapAfterScrolling(app.element(DiscoverTestTags.shared.showCard(
            rowKey: DiscoverRow.trending.key,
            traktId: FixtureData.breakingBadId
        )))
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)

        let card = app.continueTrackingCard(FixtureData.breakingBadSecondEpisodeId)
        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The cards never stopped scrolling.")
        app.swipeUp()
        app.scrollUntilHittable(card)
        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The screen never stopped scrolling.")

        let start = card.coordinate(withNormalizedOffset: CGVector(dx: 0.8, dy: 0.2))
        start.press(
            forDuration: 0.05,
            thenDragTo: start.withOffset(CGVector(dx: -220, dy: 0)),
            withVelocity: .slow,
            thenHoldForDuration: 0.3
        )

        let nextCard = app.continueTrackingCard(FixtureData.breakingBadThirdEpisodeId)
        XCTAssertTrue(
            nextCard.waitToReachTheMargin(timeout: UITestTimeouts.screen),
            "The row did not stop with a card at the margin. The next card is at \(nextCard.frame.minX)."
        )
    }

    func test_ShowDetails_ShowsTheWatchedBadgeOnAMarkedCard() {
        let app = XCUIApplication.launchShowDetailsWithATrackedShow(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        let card = app.continueTrackingCard(FixtureData.breakingBadSecondEpisodeId)
        let checkButton = card.buttons.matching(identifier: ShowDetailsTestTags.shared.continueTrackingMarkWatchedButton(
            episodeId: FixtureData.breakingBadSecondEpisodeId
        )).firstMatch
        XCTAssertTrue(checkButton.waitToStopMoving(timeout: UITestTimeouts.screen), "The cards never stopped scrolling.")
        let watched = card.buttons.matching(NSPredicate(format: "label BEGINSWITH %@", "Watched")).firstMatch
        XCTAssertFalse(watched.exists, "The card had the Watched badge before the mark.")

        app.tapAfterScrolling(checkButton)

        XCTAssertTrue(watched.pollForExistence(timeout: UITestTimeouts.screen), "The marked card has no Watched badge.")
        let nextCard = app.continueTrackingCard(FixtureData.breakingBadThirdEpisodeId)
        XCTAssertTrue(
            nextCard.waitToReachTheMargin(timeout: UITestTimeouts.screen),
            "The row did not move to the next episode. Its card is at \(nextCard.frame.minX)."
        )
    }

    func test_ShowDetails_ShowsTheCardsOfEachStyleFromTheIconOfTheTitleRow() {
        let app = XCUIApplication.launchShowDetailsWithATrackedShow()
        let episodeId = FixtureData.breakingBadSecondEpisodeId
        let styleButton = app.element(ShowDetailsTestTags.shared.CONTINUE_TRACKING_CARD_STYLE_BUTTON_TEST_TAG)
        let card = app.continueTrackingCard(episodeId)
        let checkButton = app.element(ShowDetailsTestTags.shared.continueTrackingMarkWatchedButton(episodeId: episodeId))
        let menuButton = app.element(ShowDetailsTestTags.shared.continueTrackingMenuButton(episodeId: episodeId))

        app.scrollUntilHittable(styleButton)
        XCTAssertTrue(menuButton.waitToAppear(timeout: UITestTimeouts.screen), "The detailed card has no menu button.")
        XCTAssertTrue(checkButton.exists, "The detailed card has no check button.")
        XCTAssertGreaterThan(card.frame.height, 339)
        XCTAssertLessThan(card.frame.height, 380)

        styleButton.tap()

        XCTAssertTrue(menuButton.waitToDisappear(timeout: UITestTimeouts.screen), "The compact card has a menu button.")
        XCTAssertTrue(checkButton.exists, "The compact card has no check button.")
        XCTAssertEqual(checkButton.label, "Mark watched")
        XCTAssertEqual(
            app.element(ShowDetailsTestTags.shared.continueTrackingMarkWatchedButton(episodeId: FixtureData.breakingBadFirstEpisodeId)).label,
            "Mark unwatched"
        )
        XCTAssertEqual(card.frame.height, 120, accuracy: 1)

        styleButton.tap()

        XCTAssertTrue(checkButton.waitToDisappear(timeout: UITestTimeouts.screen), "The poster card has a check button.")
        XCTAssertFalse(menuButton.exists, "The poster card has a menu button.")
        XCTAssertEqual(card.frame.height, 160, accuracy: 1)

        styleButton.tap()

        XCTAssertTrue(menuButton.waitToAppear(timeout: UITestTimeouts.screen), "The detailed card did not come back.")
        XCTAssertGreaterThan(card.frame.height, 339)
    }

    func test_ShowDetails_OpensTheSameMenuFromTheMenuButtonAndFromHoldingTheCard() {
        let app = XCUIApplication.launchShowDetailsWithATrackedShow()
        let episodeId = FixtureData.breakingBadSecondEpisodeId
        let menuButton = app.element(ShowDetailsTestTags.shared.continueTrackingMenuButton(episodeId: episodeId))
        let markWatched = app.element(EpisodeActionsTestTags.shared.menuItem(item: "MarkWatched"))
        let items = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH %@", "episode_actions_menu_item_"))

        app.tapAfterScrolling(menuButton)
        XCTAssertTrue(markWatched.waitToAppear(timeout: UITestTimeouts.screen), "The menu button opened no menu.")
        let fromButton = items.allElementsBoundByIndex.map(\.identifier)
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.08)).tap()
        XCTAssertTrue(markWatched.waitToDisappear(timeout: UITestTimeouts.screen), "The menu stayed open.")

        app.continueTrackingCard(episodeId).press(forDuration: 1.2)

        XCTAssertTrue(markWatched.waitToAppear(timeout: UITestTimeouts.screen), "Holding the card opened no menu.")
        XCTAssertEqual(items.allElementsBoundByIndex.map(\.identifier), fromButton)
        XCTAssertGreaterThan(fromButton.count, 1)
    }

    func test_ShowDetails_MarksTheEpisodeFromTheMenuOfAHeldPosterCard() {
        let app = XCUIApplication.launchShowDetailsWithATrackedShow(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        let styleButton = app.element(ShowDetailsTestTags.shared.CONTINUE_TRACKING_CARD_STYLE_BUTTON_TEST_TAG)
        app.tapAfterScrolling(styleButton)
        styleButton.tap()
        let card = app.continueTrackingCard(FixtureData.breakingBadSecondEpisodeId)
        app.scrollUntilHittable(card)
        XCTAssertTrue(card.waitToStopMoving(timeout: UITestTimeouts.screen), "The cards never stopped scrolling.")

        card.press(forDuration: 1.2)
        let markWatched = app.element(EpisodeActionsTestTags.shared.menuItem(item: "MarkWatched"))
        XCTAssertTrue(markWatched.waitToAppear(timeout: UITestTimeouts.screen), "Holding the poster card opened no menu.")
        markWatched.tap()

        let nextCard = app.continueTrackingCard(FixtureData.breakingBadThirdEpisodeId)
        XCTAssertTrue(
            nextCard.waitToReachTheMargin(timeout: UITestTimeouts.screen),
            "The row did not move to the next episode. Its card is at \(nextCard.frame.minX)."
        )
    }

    func test_ShowDetails_OpensTheDateSheetWhenTheCheckButtonOfACardIsHeld() {
        let app = XCUIApplication.launchShowDetailsWithATrackedShow()
        let checkButton = app.element(ShowDetailsTestTags.shared.continueTrackingMarkWatchedButton(
            episodeId: FixtureData.breakingBadSecondEpisodeId
        ))
        app.scrollUntilHittable(checkButton)

        checkButton.press(forDuration: 1.2)

        XCTAssertTrue(
            app.element(WatchDateSelectionTestTags.shared.JUST_NOW).waitToAppear(timeout: UITestTimeouts.screen),
            "Holding the check button opened no date sheet."
        )
    }

    func test_ShowDetails_ShowsTheDirectorOnTheCrewTab() {
        let app = XCUIApplication.launchShowDetails()

        let crewChip = app.element(ShowDetailsTestTags.shared.CREW_TAB_CHIP_TEST_TAG)
        XCTAssertTrue(
            crewChip.waitToAppear(timeout: UITestTimeouts.screen),
            "Show details never showed the Crew chip."
        )
        app.tapAfterScrolling(crewChip)

        let director = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", FixtureData.directorName))
            .firstMatch
        XCTAssertTrue(
            director.waitToAppear(timeout: UITestTimeouts.screen),
            "The Crew tab never listed \(FixtureData.directorName)."
        )
    }

    func test_ShowDetails_SearchesTheCastListFromSeeAll() {
        let app = XCUIApplication.launchShowDetails()
        let sheet = app.openCastList()
        let actor = sheet.element(labelContaining: FixtureData.castName)
        let otherActor = sheet.element(labelContaining: FixtureData.otherCastName)
        XCTAssertTrue(
            actor.waitToAppear(timeout: UITestTimeouts.screen),
            "The cast list never listed \(FixtureData.castName)."
        )
        XCTAssertTrue(otherActor.exists, "The cast list never listed \(FixtureData.otherCastName).")

        let field = app.element(CastListTestTags.shared.SEARCH_FIELD_TEST_TAG)
        field.tap()
        field.typeText(FixtureData.castName)

        XCTAssertTrue(
            otherActor.waitToDisappear(timeout: UITestTimeouts.screen),
            "Searching for \(FixtureData.castName) kept \(FixtureData.otherCastName)."
        )
        XCTAssertTrue(actor.exists, "Searching for \(FixtureData.castName) removed the row.")
        XCTAssertEqual(field.value as? String, FixtureData.castName)

        app.buttons["Clear Text"].tap()
        XCTAssertTrue(
            otherActor.waitToAppear(timeout: UITestTimeouts.screen),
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
            firstCrewRow.waitToAppear(timeout: UITestTimeouts.screen) && firstCrewRow.isHittable,
            "The Crew tab did not start at its first row."
        )
        XCTAssertTrue(
            sheet.element(labelContaining: FixtureData.directorName).exists,
            "The Crew tab never listed \(FixtureData.directorName)."
        )

        app.element(CastListTestTags.shared.CLOSE_BUTTON_TEST_TAG).tap()
        XCTAssertTrue(sheet.waitToDisappear(timeout: UITestTimeouts.screen), "The sheet stayed open.")
        XCTAssertTrue(
            app.element(ShowDetailsTestTags.shared.CAST_SEE_ALL_BUTTON_TEST_TAG).isHittable,
            "Show details is not back on screen."
        )
    }

    func test_ShowDetails_ScrollsTheCastListControlsAwayAtAnAccessibilityTextSize() {
        let app = XCUIApplication.launchShowDetails(
            arguments: ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXXL"]
        )
        let sheet = app.openCastList()

        let field = app.element(CastListTestTags.shared.SEARCH_FIELD_TEST_TAG)
        let close = app.element(CastListTestTags.shared.CLOSE_BUTTON_TEST_TAG)
        field.tap()
        field.typeText(String(FixtureData.castName.prefix(1)))
        XCTAssertTrue(
            close.waitToDisappear(timeout: UITestTimeouts.shortProbe) || !close.isHittable,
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
        let app = XCUIApplication.launchShowDetails()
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
        let app = XCUIApplication.launchShowDetails()

        app.tapAfterScrolling(app.button(labelContaining: FixtureData.castName))

        let sheet = app.awaitPersonSheet(name: FixtureData.castName)
        sheet.assertText("label CONTAINS %@", FixtureData.castRole)
        sheet.assertText("label CONTAINS %@", FixtureData.castEpisodes)
        sheet.assertText("label BEGINSWITH 'Born' AND label CONTAINS %@", FixtureData.personBirthPlace)
        sheet.assertText("label CONTAINS %@", FixtureData.personBiography)
        app.element(PersonSheetTestTags.shared.CLOSE_BUTTON_TEST_TAG).tap()
        XCTAssertTrue(sheet.waitToDisappear(timeout: UITestTimeouts.screen), "The person sheet stayed open.")
    }

    func test_ShowDetails_OpensThePersonSheetFromTheCastRowAndTheCrewRow() {
        let app = XCUIApplication.launchShowDetails()

        app.tapAfterScrolling(app.element(ShowDetailsTestTags.shared.CAST_LIST_STYLE_BUTTON_TEST_TAG))
        app.tapAfterScrolling(app.button(labelContaining: FixtureData.castName))

        let sheet = app.awaitPersonSheet(name: FixtureData.castName)
        app.element(PersonSheetTestTags.shared.CLOSE_BUTTON_TEST_TAG).tap()
        XCTAssertTrue(sheet.waitToDisappear(timeout: UITestTimeouts.screen), "The person sheet stayed open.")

        app.tapAfterScrolling(app.element(ShowDetailsTestTags.shared.CREW_TAB_CHIP_TEST_TAG))
        app.tapAfterScrolling(app.button(labelContaining: FixtureData.directorName))

        app.awaitPersonSheet(name: FixtureData.directorName)
    }

    func test_ShowDetails_ReplacesTheCastListWithThePersonSheet() {
        let app = XCUIApplication.launchShowDetails(environment: ["TVMANIAC_DISABLE_ANIMATIONS": "0"])
        let castList = app.openCastList()
        let field = app.element(CastListTestTags.shared.SEARCH_FIELD_TEST_TAG)
        field.tap()
        field.typeText(FixtureData.castName)

        let row = castList.buttons.matching(NSPredicate(format: "label CONTAINS %@", FixtureData.castName)).firstMatch
        XCTAssertTrue(row.waitToAppear(timeout: UITestTimeouts.screen), "The cast list row is not a button.")
        row.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.5)).tap()

        let sheet = app.awaitPersonSheet(name: FixtureData.castName)
        XCTAssertTrue(castList.waitToDisappear(timeout: UITestTimeouts.screen), "The cast list stayed open.")
        XCTAssertTrue(
            app.keyboards.firstMatch.waitToDisappear(timeout: UITestTimeouts.screen),
            "The keyboard stayed open."
        )
        XCTAssertFalse(sheet.waitForNonExistence(timeout: 3), "The person sheet closed by itself.")

        app.element(PersonSheetTestTags.shared.CLOSE_BUTTON_TEST_TAG).tap()
        XCTAssertTrue(sheet.waitToDisappear(timeout: UITestTimeouts.screen), "The person sheet stayed open.")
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
        XCTAssertTrue(otherShow.waitToAppear(timeout: UITestTimeouts.screen), "The sheet listed no other show.")
        XCTAssertEqual(otherShow.label, "Mad Men, Lane Pryce", "The show card is not read as one element.")
        app.tapAfterScrolling(otherShow)

        XCTAssertTrue(sheet.waitToDisappear(timeout: UITestTimeouts.screen), "The person sheet stayed open.")
        XCTAssertTrue(
            app.staticTexts[FixtureData.personOtherShowTitle].waitToAppear(timeout: UITestTimeouts.screen),
            "The show that opened is not \(FixtureData.personOtherShowTitle)."
        )
        let backButton = app.element(ShowDetailsTestTags.shared.BACK_BUTTON_TEST_TAG)
        XCTAssertTrue(backButton.waitUntilHittable(timeout: UITestTimeouts.screen), "The back button of the other show never became ready.")
        backButton.tap()
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        XCTAssertFalse(
            app.element(SearchTestTags.shared.SCREEN_TEST_TAG).waitForExistence(timeout: UITestTimeouts.shortProbe),
            "The other show did not open on top of the first one."
        )
    }

    func test_ShowDetails_OpensThePersonSheetFromACrewRowOfTheCastList() {
        let app = XCUIApplication.launchShowDetails()
        let castList = app.openCastList()
        app.element(CastListTestTags.shared.CREW_TAB_CHIP_TEST_TAG).tap()

        app.tapAfterScrolling(
            castList.buttons.matching(NSPredicate(format: "label CONTAINS %@", FixtureData.directorName)).firstMatch
        )

        app.awaitPersonSheet(name: FixtureData.directorName)
    }

    func test_SeasonDetails_OpensThePersonSheetFromACastCard() {
        let app = XCUIApplication.launchShowDetails()
        app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1)).tap()
        XCTAssertTrue(
            app.element(SeasonDetailsTestTags.shared.RATE_BUTTON_TEST_TAG).waitToAppear(timeout: UITestTimeouts.screen),
            "Season details never opened."
        )

        app.tapAfterScrolling(app.button(labelContaining: FixtureData.castName))

        app.awaitPersonSheet(name: FixtureData.castName)
    }

    func test_SeasonDetails_ShowsTheUnairedMessage() {
        let app = XCUIApplication.launchShowDetails(scenario: StubScenario.unairedSeason)
        app.buttons["Track"].firstMatch.tap()
        XCTAssertTrue(
            app.buttons["Stop Tracking"].firstMatch.waitToAppear(timeout: UITestTimeouts.screen),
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
            seasonChip.waitToAppear(timeout: UITestTimeouts.screen),
            "Show details never listed season 2."
        )
        seasonChip.tap()

        let unairedMessage = app.element(SeasonDetailsTestTags.shared.UNAIRED_MESSAGE_TEST_TAG)
        XCTAssertTrue(
            unairedMessage.waitToAppear(timeout: UITestTimeouts.screen),
            "Season details never said that the season has not aired."
        )
        XCTAssertFalse(
            app.buttons["Retry"].waitForExistence(timeout: UITestTimeouts.refresh),
            "Season details shows an error for a season that has not aired."
        )
        XCTAssertTrue(unairedMessage.exists, "The message went away after the season loaded.")
    }

    func test_SeasonDetails_TintsThePageWithTheColorOfItsImage() {
        let app = XCUIApplication.launchShowDetails()
        app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1)).tap()
        XCTAssertTrue(
            app.element(SeasonDetailsTestTags.shared.RATE_BUTTON_TEST_TAG).waitToAppear(timeout: UITestTimeouts.screen),
            "Season details never opened."
        )

        app.awaitLeftEdgePixel(closeTo: [0xE6E6E6, 0x1A1A1A], message: "the gray tint of the stub image")
    }

    func test_SeasonDetails_KeepsTheColorOfTheThemeInTheImageGallery() {
        let app = XCUIApplication.launchShowDetails()
        app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1)).tap()
        XCTAssertTrue(
            app.element(SeasonDetailsTestTags.shared.RATE_BUTTON_TEST_TAG).waitToAppear(timeout: UITestTimeouts.screen),
            "Season details never opened."
        )
        app.awaitLeftEdgePixel(closeTo: [0xE6E6E6, 0x1A1A1A], message: "the gray tint of the stub image")

        app.staticTexts.matching(NSPredicate(format: "label ENDSWITH 'Images'")).firstMatch.tap()
        XCTAssertTrue(
            app.buttons["Dismiss"].waitToAppear(timeout: UITestTimeouts.screen),
            "The image gallery never showed its close button."
        )

        app.awaitLeftEdgePixel(closeTo: [0xF8FDFF, 0x373737], message: "the background of the theme")
    }

    func test_SeasonDetails_ClosesTheImageGallery() {
        let app = XCUIApplication.launchShowDetails()
        app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1)).tap()
        let rateButton = app.element(SeasonDetailsTestTags.shared.RATE_BUTTON_TEST_TAG)
        XCTAssertTrue(
            rateButton.waitToAppear(timeout: UITestTimeouts.screen),
            "Season details never opened."
        )

        app.staticTexts.matching(NSPredicate(format: "label ENDSWITH 'Images'")).firstMatch.tap()
        let closeButton = app.buttons["Dismiss"]
        XCTAssertTrue(
            closeButton.waitToAppear(timeout: UITestTimeouts.screen),
            "The image gallery never showed its close button."
        )
        closeButton.tap()

        XCTAssertTrue(
            closeButton.waitToDisappear(timeout: UITestTimeouts.screen),
            "The image gallery stayed open."
        )
        XCTAssertTrue(rateButton.isHittable, "Season details is not back on screen.")
    }
}

private extension XCUIElement {
    func waitToReachTheMargin(timeout: TimeInterval) -> Bool {
        let atMargin = XCTNSPredicateExpectation(
            predicate: NSPredicate { [self] _, _ in exists && abs(frame.minX - 16) < 1 },
            object: nil
        )
        return XCTWaiter().wait(for: [atMargin], timeout: timeout) == .completed
    }
}

private extension XCUIApplication {
    func awaitLeftEdgePixel(closeTo colors: [UInt32], message: String, file: StaticString = #filePath, line: UInt = #line) {
        let channels = colors.map { color in [16, 8, 0].map { Int((color >> $0) & 0xFF) } }
        var pixel: [Int] = []

        let isPainted = NSPredicate { _, _ in
            pixel = self.leftEdgePixel(atHeight: 0.9)
            return channels.contains { color in pixel.count == color.count && zip(pixel, color).allSatisfy { abs($0 - $1) <= 3 } }
        }
        let result = XCTWaiter().wait(
            for: [XCTNSPredicateExpectation(predicate: isPainted, object: nil)],
            timeout: UITestTimeouts.screen
        )

        XCTAssertEqual(result, .completed, "The page is \(pixel), not \(message).", file: file, line: line)
    }

    func leftEdgePixel(atHeight fraction: CGFloat) -> [Int] {
        guard let image = screenshot().image.cgImage,
              let space = CGColorSpace(name: CGColorSpace.sRGB),
              let pixel = image.cropping(to: CGRect(x: 4, y: CGFloat(image.height) * fraction, width: 1, height: 1))
        else { return [] }
        var data = [UInt8](repeating: 0, count: 4)
        let context = CGContext(
            data: &data,
            width: 1,
            height: 1,
            bitsPerComponent: 8,
            bytesPerRow: 4,
            space: space,
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        )
        context?.draw(pixel, in: CGRect(x: 0, y: 0, width: 1, height: 1))
        return data.prefix(3).map(Int.init)
    }

    static func launchShowDetailsWithATrackedShow(environment: [String: String] = [:]) -> XCUIApplication {
        let app = launchTvManiac(scenario: StubScenario.authenticatedTrakt, environment: environment)
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)
        app.tapAfterScrolling(app.element(DiscoverTestTags.shared.showCard(
            rowKey: DiscoverRow.trending.key,
            traktId: FixtureData.breakingBadId
        )))
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        return app
    }

    func continueTrackingCard(_ episodeId: Int64) -> XCUIElement {
        element(ShowDetailsTestTags.shared.continueTrackingCard(episodeId: episodeId))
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
            name.waitToAppear(timeout: UITestTimeouts.screen),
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
        let seeAll = element(ShowDetailsTestTags.shared.CAST_SEE_ALL_BUTTON_TEST_TAG)
        XCTAssertTrue(
            seeAll.waitToAppear(timeout: UITestTimeouts.screen),
            "Show details never showed the See all button.",
            file: file,
            line: line
        )
        tapAfterScrolling(seeAll, file: file, line: line)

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
            text.waitToAppear(timeout: UITestTimeouts.screen),
            "No text matched \(format) with \(value).",
            file: file,
            line: line
        )
    }

    func element(labelContaining text: String) -> XCUIElement {
        descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }
}
