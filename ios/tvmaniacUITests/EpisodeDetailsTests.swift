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
        dragImageRow(from: 0.8, to: 0.2, velocity: .default)
        assertTitle(FixtureData.secondEpisodeTitle)

        XCUIDevice.shared.orientation = .landscapeLeft
        assertTitleStays(FixtureData.secondEpisodeTitle)
        attachScreenshot(named: "landscape")

        dragImageRow(from: 0.8, to: 0.2, velocity: .default)
        assertTitle(FixtureData.thirdEpisodeTitle)

        XCUIDevice.shared.orientation = .portrait
        assertTitleStays(FixtureData.thirdEpisodeTitle)
        attachScreenshot(named: "portrait again")
    }

    func test_shouldListTheWatchAndRemoveItGivenTheEpisodeIsMarked() {
        openLinkedPilot()
        let watches = app.buttons.matching(
            NSPredicate(format: "identifier BEGINSWITH %@", EpisodeDetailsTestTags.shared.watchMenuButton(watchId: ""))
        )
        XCTAssertFalse(watches.firstMatch.exists, "The episode had a watch before it was marked.")

        app.element(EpisodeDetailsTestTags.shared.CHECK_BUTTON_TEST_TAG).tap()

        XCTAssertTrue(watches.firstMatch.waitForExistence(timeout: UITestTimeouts.screen), "Watch history listed no watch.")
        for _ in 0 ..< 5 where !watches.firstMatch.isHittable {
            app.swipeUp()
        }
        watches.firstMatch.tap()
        app.buttons["Remove from history"].tap()
        let confirm = app.alerts.buttons["Yes"]
        XCTAssertTrue(confirm.waitForExistence(timeout: UITestTimeouts.screen), "Removing a watch asked for no confirmation.")
        confirm.tap()

        XCTAssertTrue(watches.firstMatch.waitForNonExistence(timeout: UITestTimeouts.screen), "The watch stayed in Watch history.")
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
