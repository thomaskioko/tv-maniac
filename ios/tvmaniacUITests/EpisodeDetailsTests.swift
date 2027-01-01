import TvManiacTestTags
import XCTest

final class EpisodeDetailsTests: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() {
        super.setUp()
        continueAfterFailure = false
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
        super.tearDown()
    }

    func test_shouldMoveOneEpisodeGivenASwipeAcrossTheWholeImageRow() {
        openLinkedPilot()

        dragImageRow(from: 0.98, to: 0.02, velocity: .slow)
        assertTitle(FixtureData.secondEpisodeTitle)
        assertTitleStays(FixtureData.secondEpisodeTitle)

        dragImageRow(from: 0.98, to: 0.02, velocity: .fast)
        assertTitle(FixtureData.thirdEpisodeTitle)
        assertTitleStays(FixtureData.thirdEpisodeTitle)

        dragImageRow(from: 0.1, to: 0.98, velocity: .fast)
        assertTitle(FixtureData.secondEpisodeTitle)
        assertTitleStays(FixtureData.secondEpisodeTitle)

        for velocity in [XCUIGestureVelocity(2000), XCUIGestureVelocity(5000)] {
            dragImageRow(from: 0.995, to: 0.005, velocity: velocity)
            assertTitle(FixtureData.thirdEpisodeTitle)
            assertTitleStays(FixtureData.thirdEpisodeTitle)

            dragImageRow(from: 0.1, to: 0.995, velocity: velocity)
            assertTitle(FixtureData.secondEpisodeTitle)
            assertTitleStays(FixtureData.secondEpisodeTitle)
        }
    }

    func test_shouldGoBackAndKeepTheEpisodeGivenASwipeFromTheLeftEdge() {
        openLinkedPilot()
        dragImageRow(from: 0.8, to: 0.2, velocity: .default)
        assertTitle(FixtureData.secondEpisodeTitle)

        dragFromLeftEdge(to: 0.45)
        assertTitleStays(FixtureData.secondEpisodeTitle)

        dragFromLeftEdge(to: 0.95)

        assertScreenIsGone()
    }

    func test_shouldGoBackGivenASwipeFromTheLeftEdgeOnTheFirstImage() {
        openLinkedPilot()

        dragFromLeftEdge(to: 0.95)

        assertScreenIsGone()
    }

    func test_shouldKeepTheEpisodeAndSwipeOnGivenARotation() {
        openLinkedPilot()
        for title in [FixtureData.secondEpisodeTitle, FixtureData.thirdEpisodeTitle, FixtureData.fourthEpisodeTitle] {
            dragImageRow(from: 0.8, to: 0.2, velocity: .default)
            assertTitle(title)
        }

        XCUIDevice.shared.orientation = .landscapeLeft
        assertTitleStays(FixtureData.fourthEpisodeTitle)
        attachScreenshot(named: "landscape")

        dragImageRow(from: 0.8, to: 0.2, velocity: .default)
        assertTitle(FixtureData.fifthEpisodeTitle)
        assertTitleStays(FixtureData.fifthEpisodeTitle)
        attachScreenshot(named: "landscape after a swipe")

        XCUIDevice.shared.orientation = .portrait
        assertTitleStays(FixtureData.fifthEpisodeTitle)
        attachScreenshot(named: "portrait again")

        dragImageRow(from: 0.8, to: 0.2, velocity: .default)
        assertTitle(FixtureData.sixthEpisodeTitle)
    }

    func test_shouldListTheWatchAndRemoveItGivenTheEpisodeIsMarked() {
        openLinkedPilot()
        markPilot()

        let no = chooseRemoveFromHistory().buttons[EpisodeDetailsTestTags.shared.REMOVE_WATCH_DISMISS_BUTTON_TEST_TAG].firstMatch
        XCTAssertEqual(no.label, "No")
        no.tap()

        XCTAssertTrue(app.alerts.firstMatch.waitForNonExistence(timeout: UITestTimeouts.screen), "No left the confirmation open.")
        XCTAssertFalse(
            watches.firstMatch.waitForNonExistence(timeout: UITestTimeouts.refresh),
            "No removed the watch from Watch history."
        )

        let yes = chooseRemoveFromHistory().buttons[EpisodeDetailsTestTags.shared.REMOVE_WATCH_CONFIRM_BUTTON_TEST_TAG].firstMatch
        XCTAssertEqual(yes.label, "Yes")
        yes.tap()

        XCTAssertTrue(watches.firstMatch.waitForNonExistence(timeout: UITestTimeouts.screen), "The watch stayed in Watch history.")
    }

    func test_shouldOfferChangeDateOnlyGivenOneWatch() {
        openLinkedPilot()
        markPilot()

        openFirstWatchMenu()
        XCTAssertTrue(changeDateItem.waitForExistence(timeout: UITestTimeouts.screen), "One watch offered no Change date.")
        XCTAssertEqual(changeDateItem.label, "Change date")
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.28)).tap()

        app.buttons["Watch again"].tap()
        let second = XCTNSPredicateExpectation(predicate: NSPredicate(format: "count == 2"), object: watches)
        XCTAssertEqual(XCTWaiter().wait(for: [second], timeout: UITestTimeouts.screen), .completed, "Watch again added no watch.")

        openFirstWatchMenu()
        XCTAssertTrue(removeWatchItem.waitForExistence(timeout: UITestTimeouts.screen), "The menu did not open.")
        XCTAssertEqual(removeWatchItem.label, "Remove from history")
        XCTAssertFalse(changeDateItem.exists, "Two watches offered Change date.")
    }

    func test_shouldOpenTheDateSheetAndNotMarkGivenTheCheckButtonIsHeld() {
        openLinkedPilot()

        app.element(EpisodeDetailsTestTags.shared.CHECK_BUTTON_TEST_TAG).press(forDuration: 1.2)

        let justNow = app.element(WatchDateSelectionTestTags.shared.JUST_NOW)
        XCTAssertTrue(justNow.waitForExistence(timeout: UITestTimeouts.screen), "Holding the check button opened no date sheet.")
        app.element(WatchDateSelectionTestTags.shared.CLOSE).tap()
        XCTAssertTrue(justNow.waitForNonExistence(timeout: UITestTimeouts.screen), "The date sheet did not close.")
        XCTAssertFalse(watches.firstMatch.waitForExistence(timeout: UITestTimeouts.refresh), "The hold marked the episode.")
    }

    func test_shouldOpenThePersonSheetGivenACastCardIsTapped() {
        openLinkedPilot()
        let card = app.element(EpisodeDetailsTestTags.shared.castCard(personId: FixtureData.pilotGuestStarId))

        for _ in 0 ..< 5 where !(card.exists && card.isHittable) {
            app.swipeUp()
        }
        XCTAssertTrue(card.label.contains(FixtureData.pilotGuestStarName), "The card shows \(card.label).")
        card.tap()

        app.awaitScreen(PersonSheetTestTags.shared.SHEET_TEST_TAG)
    }

    func test_shouldShowAnEpisodeOfAnotherSeasonGivenItIsChosenInThePicker() {
        openLinkedPilot()
        openPicker()

        app.element(EpisodeDetailsTestTags.shared.PICKER_SEASON_BUTTON_TEST_TAG).tap()
        app.element(EpisodeDetailsTestTags.shared.pickerSeason(seasonNumber: 2)).tap()
        cell(FixtureData.breakingBadSecondSeasonEpisodeId).tap()

        assertPickerIsGone()
        assertTitle(FixtureData.secondSeasonEpisodeTitle)
        assertTitleStays(FixtureData.secondSeasonEpisodeTitle)
    }

    func test_shouldOpenThePickerAgainGivenItWasClosedOrSwipedAway() {
        openLinkedPilot()

        openPicker()
        app.element(EpisodeDetailsTestTags.shared.PICKER_CLOSE_BUTTON_TEST_TAG).tap()
        assertPickerIsGone()

        openPicker()
        let header = app.staticTexts["Go to episode"]
        header.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).press(
            forDuration: 0.05,
            thenDragTo: app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.98)),
            withVelocity: .fast,
            thenHoldForDuration: 0
        )
        assertPickerIsGone()

        openPicker()
        assertTitle(FixtureData.pilotTitle)
    }

    func test_shouldStartTheGridAtTheCurrentEpisodeGivenItIsTheLastOne() {
        openLinkedPilot()
        openPicker()
        let last = cell(FixtureData.breakingBadFirstSeasonLastEpisodeId)
        XCTAssertTrue(app.element(EpisodeDetailsTestTags.shared.PICKER_GRID_TEST_TAG).exists, "The grid has no tag.")
        last.tap()
        assertTitle(FixtureData.seventhEpisodeTitle)

        openPicker()
        app.buttons["Images"].tap()
        assertHittable(last, "The images grid did not start at the current episode.")
        attachScreenshot(named: "picker images")

        app.element(EpisodeDetailsTestTags.shared.PICKER_CLOSE_BUTTON_TEST_TAG).tap()
        assertPickerIsGone()
        openPicker()
        assertHittable(last, "The grid opened away from the current episode.")
        XCTAssertFalse(cell(73640).isHittable, "The grid did not scroll, so it proves nothing.")
        assertTitle(FixtureData.seventhEpisodeTitle)
    }

    private func openPicker() {
        app.element(EpisodeDetailsTestTags.shared.PILL_TEST_TAG).tap()
        XCTAssertTrue(
            app.element(EpisodeDetailsTestTags.shared.PICKER_SEASON_BUTTON_TEST_TAG).waitForExistence(timeout: UITestTimeouts.screen),
            "Go to episode never opened."
        )
    }

    private func cell(_ episodeId: Int64) -> XCUIElement {
        app.element(EpisodeDetailsTestTags.shared.pickerEpisode(episodeId: episodeId))
    }

    private func assertHittable(_ element: XCUIElement, _ message: String, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertTrue(element.waitUntilHittable(timeout: UITestTimeouts.screen), message, file: file, line: line)
    }

    private func assertPickerIsGone(file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertTrue(
            app.element(EpisodeDetailsTestTags.shared.PICKER_SEASON_BUTTON_TEST_TAG)
                .waitForNonExistence(timeout: UITestTimeouts.screen),
            "Go to episode stayed open.",
            file: file,
            line: line
        )
    }

    private var watches: XCUIElementQuery {
        app.buttons.matching(
            NSPredicate(format: "identifier BEGINSWITH %@", EpisodeDetailsTestTags.shared.watchMenuButton(watchId: ""))
        )
    }

    private var changeDateItem: XCUIElement {
        app.buttons[EpisodeDetailsTestTags.shared.CHANGE_DATE_MENU_ITEM_TEST_TAG]
    }

    private var removeWatchItem: XCUIElement {
        app.buttons[EpisodeDetailsTestTags.shared.REMOVE_WATCH_MENU_ITEM_TEST_TAG]
    }

    private func markPilot() {
        XCTAssertFalse(watches.firstMatch.exists, "The episode had a watch before it was marked.")

        app.element(EpisodeDetailsTestTags.shared.CHECK_BUTTON_TEST_TAG).tap()

        XCTAssertTrue(watches.firstMatch.waitForExistence(timeout: UITestTimeouts.screen), "Watch history listed no watch.")
    }

    private func openFirstWatchMenu() {
        for _ in 0 ..< 5 where !watches.firstMatch.isHittable {
            app.swipeUp()
        }
        watches.firstMatch.tap()
    }

    private func chooseRemoveFromHistory() -> XCUIElement {
        openFirstWatchMenu()
        removeWatchItem.tap()
        let alert = app.alerts.firstMatch
        XCTAssertTrue(alert.waitForExistence(timeout: UITestTimeouts.screen), "Removing a watch asked for no confirmation.")
        return alert
    }

    private func openLinkedPilot() {
        app = XCUIApplication.launchTvManiac()
        app.awaitScreen(DiscoverTestTags.shared.SCREEN_TEST_TAG)

        open("tvmaniac://show/\(FixtureData.breakingBadId)")
        app.awaitScreen(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        let seasonChip = app.element(ShowDetailsTestTags.shared.seasonChip(seasonNumber: 1))
        XCTAssertTrue(seasonChip.waitForExistence(timeout: UITestTimeouts.screen), "Show details never listed season 1.")
        for _ in 0 ..< 5 where !seasonChip.isHittable {
            app.swipeUp()
        }
        seasonChip.tap()
        XCTAssertTrue(
            app.element(SeasonDetailsTestTags.shared.RATE_BUTTON_TEST_TAG).waitForExistence(timeout: UITestTimeouts.screen),
            "Season 1 never opened."
        )
        XCTAssertTrue(
            app.text(containing: FixtureData.pilotTitle).waitForExistence(timeout: UITestTimeouts.screen),
            "Season 1 never listed the pilot."
        )

        open("tvmaniac://episode/\(FixtureData.breakingBadId)/1/1")
        app.awaitScreen(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG)
        assertTitle(FixtureData.pilotTitle)
    }

    private func open(_ link: String) {
        XCUIDevice.shared.system.open(URL(string: link)!)
        let confirm = XCUIApplication(bundleIdentifier: "com.apple.springboard").alerts.buttons["Open"]
        if confirm.waitForExistence(timeout: UITestTimeouts.shortProbe) {
            confirm.tap()
        }
    }

    private var title: XCUIElement {
        app.element(EpisodeDetailsTestTags.shared.TITLE_TEST_TAG)
    }

    private var imageRow: XCUIElement {
        app.element(EpisodeDetailsTestTags.shared.IMAGE_PAGER_TEST_TAG)
    }

    private func assertTitle(_ text: String, file: StaticString = #filePath, line: UInt = #line) {
        let match = XCTNSPredicateExpectation(predicate: NSPredicate(format: "label == %@", text), object: title)
        XCTAssertEqual(
            XCTWaiter().wait(for: [match], timeout: UITestTimeouts.screen),
            .completed,
            "The title never became \(text). It is \(title.exists ? title.label : "not there").",
            file: file,
            line: line
        )
    }

    private func assertTitleStays(_ text: String, file: StaticString = #filePath, line: UInt = #line) {
        let change = XCTNSPredicateExpectation(predicate: NSPredicate(format: "label != %@", text), object: title)
        change.isInverted = true
        XCTAssertEqual(
            XCTWaiter().wait(for: [change], timeout: UITestTimeouts.refresh),
            .completed,
            "The title did not stay \(text).",
            file: file,
            line: line
        )
    }

    private func assertScreenIsGone(file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertTrue(
            app.element(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG).waitForNonExistence(timeout: UITestTimeouts.screen),
            "The swipe did not leave the episode screen.",
            file: file,
            line: line
        )
    }

    private func dragImageRow(from start: CGFloat, to end: CGFloat, velocity: XCUIGestureVelocity) {
        imageRow.coordinate(withNormalizedOffset: CGVector(dx: start, dy: 0.5)).press(
            forDuration: 0.05,
            thenDragTo: imageRow.coordinate(withNormalizedOffset: CGVector(dx: end, dy: 0.5)),
            withVelocity: velocity,
            thenHoldForDuration: 0
        )
    }

    private func dragFromLeftEdge(to end: CGFloat) {
        let row = imageRow.frame
        let origin = app.coordinate(withNormalizedOffset: .zero)
        origin.withOffset(CGVector(dx: 1, dy: row.midY)).press(
            forDuration: 0.05,
            thenDragTo: origin.withOffset(CGVector(dx: app.frame.width * end, dy: row.midY)),
            withVelocity: .slow,
            thenHoldForDuration: 0.3
        )
    }

    private func attachScreenshot(named name: String) {
        let attachment = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
